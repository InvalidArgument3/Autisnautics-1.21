package dev.wyseman.portallinker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.portal.PortalPlaceholderBlock;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.imm_ptl.core.portal.nether_portal.BlockPortalShape;
import qouteall.imm_ptl.core.portal.nether_portal.BreakablePortalEntity;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;

/**
 * Active links, linker selections, and breaks whose far chunk was not loaded.
 * Stored on the overworld so a cross-dimension pair survives a restart.
 */
public final class Links extends SavedData {
    public static final String ID = "portal_linker";
    static final String ENTITY_LINK = "portal_linker:link";
    public static final SavedData.Factory<Links> FACTORY = new SavedData.Factory<>(Links::new, Links::load);

    static final int MAX_SELECTIONS = 256;
    private final Map<UUID, FrameEnd.Selection> selections = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, FrameEnd.Selection> eldest) {
            return size() > MAX_SELECTIONS;
        }
    };
    private final Map<UUID, Link> links = new HashMap<>();
    private final Map<DimPos, UUID> occupied = new HashMap<>();

    public Links() {}

    public static Links get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, ID);
    }

    public FrameEnd.Selection selection(UUID token) {
        return selections.get(token);
    }

    public void putSelection(FrameEnd.Selection selection) {
        selections.put(selection.token, selection);
        setDirty();
    }

    public void removeSelection(UUID token) {
        if (selections.remove(token) != null) {
            setDirty();
        }
    }

    public Link linkAt(ServerLevel level, BlockPos pos) {
        UUID id = occupied.get(key(level, pos));
        if (id == null) {
            return null;
        }
        Link link = links.get(id);
        return link == null || link.breaking ? null : link;
    }

    public Link link(UUID id) {
        return links.get(id);
    }

    public boolean occupied(FrameEnd end) {
        for (BlockPos pos : end.frame) {
            if (occupied.containsKey(key(end, pos))) {
                return true;
            }
        }
        for (BlockPos pos : end.interior) {
            if (occupied.containsKey(key(end, pos))) {
                return true;
            }
        }
        return false;
    }

    /** Placeholders exist, entities might not. A restart cleans this up. */
    public void begin(Link link) {
        link.breaking = true;
        links.put(link.id, link);
        setDirty();
    }

    public void commit(UUID id) {
        Link link = links.get(id);
        if (link == null) {
            return;
        }
        link.breaking = false;
        index(link);
        setDirty();
    }

    /** Drop a link that never finished spawning, and any blocks it already placed. */
    public void abort(MinecraftServer server, UUID id) {
        Link link = links.get(id);
        if (link == null) {
            return;
        }
        link.breaking = true;
        unindex(link);
        if (finishLoaded(server, link)) {
            links.remove(id);
        }
        setDirty();
    }

    /** Before 1.3, only the IP portal tag carried the link ID. Other mods may also use that field. */
    public @Nullable Link linkFor(GeneralBreakablePortal face) {
        var data = face.getPersistentData();
        if (data.hasUUID(ENTITY_LINK)) return links.get(data.getUUID(ENTITY_LINK));
        if (face.portalTag == null || face.portalTag.length() != 36) return null;
        try {
            return links.get(UUID.fromString(face.portalTag));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /** The ship UUID survives the transfer, but its dimension and all three plot coordinates can change. */
    public void shipArrived(ServerLevel level, UUID ship, BlockPos shift) {
        MinecraftServer server = level.getServer();
        selections.replaceAll((token, selection) -> {
            if (!ship.equals(selection.end.carrier)) return selection;
            setDirty();
            return new FrameEnd.Selection(token, selection.end.shifted(level, shift));
        });
        for (Link link : List.copyOf(links.values())) {
            boolean from = ship.equals(link.from.carrier);
            boolean to = ship.equals(link.to.carrier);
            if (!from && !to) continue;
            unindex(link);
            if (from) link.from = link.from.shifted(level, shift);
            if (to) link.to = link.to.shifted(level, shift);
            setDirty();
            if (link.breaking) continue;
            index(link);

            // The placeholder blocks travelled in Sable's serialized plot. Breaking a face
            // here could erase them, or erase blocks on a new occupant of the old plot.
            var previous = link.portals;
            link.portals = List.of();
            UnilateralPortalState lastFar = null;
            for (int i = 0; i < previous.size(); i++) {
                var ref = previous.get(i);
                var oldLevel = server.getLevel(ref.dimension());
                if (oldLevel != null && oldLevel.getEntity(ref.id()) instanceof GeneralBreakablePortal face) {
                    if (i == (from ? 0 : 2)) lastFar = face.getOtherSideState();
                    face.discard();
                }
            }
            rebuild(server, link, !from, lastFar);
        }
    }

    /** An active link with no faces is waiting for its other ship. Persist that state across restarts. */
    private void rebuild(MinecraftServer server, Link link, boolean reverse, @Nullable UnilateralPortalState lastFar) {
        var near = reverse ? link.to : link.from;
        var far = reverse ? link.from : link.to;
        var source = server.getLevel(near.dimension);
        var destination = server.getLevel(far.dimension);
        if (source == null || destination == null || !ShipGuard.matches(source, near.anchor, near.carrier)) return;
        if (lastFar == null && !ShipGuard.matches(destination, far.anchor, far.carrier)) return;
        if (loadedFrameBroken(server, link)) return;
        try {
            link.portals = LinkService.restoreFaces(server, link, reverse, lastFar);
            link.orientSynced = true;
            setDirty();
        } catch (RuntimeException e) {
            PortalLinker.LOG.warn("Could not restore link {} after a ship transfer, will retry", link.id, e);
        }
    }

    /** IP changes the shape before Sable sends the block notifications for the move. */
    public void moveFrame(ServerLevel level, UUID portalId, BlockPortalShape shape) {
        for (Link link : links.values()) {
            if (link.breaking) continue;
            for (int i = 0; i < link.portals.size(); i++) {
                if (!link.portals.get(i).id().equals(portalId)) continue;
                FrameEnd old = i < 2 ? link.from : link.to;
                FrameEnd moved = FrameEnd.at(level, shape, old.u, old.v);
                unindex(link);
                if (i < 2) link.from = moved;
                else link.to = moved;
                index(link);
                setDirty();
                return;
            }
        }
    }

    public void onBlockChanged(ServerLevel level, BlockPos pos) {
        UUID id = occupied.get(key(level, pos));
        if (id == null) {
            return;
        }
        Link link = links.get(id);
        if (link == null || link.breaking) {
            return;
        }
        FrameEnd end = link.from.dimension == level.dimension()
                && (link.from.frame.contains(pos) || link.from.interior.contains(pos)) ? link.from : link.to;
        BlockState state = level.getBlockState(pos);
        boolean intact = end.frame.contains(pos)
                ? FrameFinder.holds(state, FrameFinder.isCornerPosition(end.frame, pos), link.legacyFrames)
                : state.getBlock() == PortalPlaceholderBlock.instance;
        if (!intact) dismantle(level.getServer(), id);
    }

    public void dismantle(MinecraftServer server, UUID id) {
        Link link = links.get(id);
        if (link == null || link.breaking) {
            return;
        }
        link.breaking = true;
        unindex(link);
        boolean pending = !finishLoaded(server, link);
        if (!pending) {
            links.remove(id);
        }
        setDirty();
        PortalLinker.LOG.info("Closed portal link {}", id);
    }

    /** The periodic sweep does not force-load chunks or carriers. */
    public void sweep(MinecraftServer server) {
        if (links.isEmpty()) {
            return;
        }
        List<UUID> broken = new ArrayList<>();
        List<UUID> finished = new ArrayList<>();
        for (Link link : links.values()) {
            if (!link.breaking && !link.orientSynced && LinkRotation.sync(server, link)) {
                link.orientSynced = true;
                setDirty();
            }
            if (link.breaking) {
                if (finishLoaded(server, link)) {
                    finished.add(link.id);
                }
            } else if (loadedFrameBroken(server, link)) {
                broken.add(link.id);
            } else if (link.mounted() && link.portals.isEmpty()) {
                rebuild(server, link, link.from.carrier == null, null);
            }
        }
        for (UUID id : finished) {
            links.remove(id);
            setDirty();
        }
        for (UUID id : broken) {
            dismantle(server, id);
        }
    }

    private boolean loadedFrameBroken(MinecraftServer server, Link link) {
        return sideBroken(server, link, link.from) || sideBroken(server, link, link.to);
    }

    private boolean sideBroken(MinecraftServer server, Link link, FrameEnd end) {
        ServerLevel level = server.getLevel(end.dimension);
        if (level == null) {
            return false;
        }
        // An unloaded plot is not an empty frame. Never inspect a new occupant as the old ship.
        if (!ShipGuard.matches(level, end.anchor, end.carrier)) {
            return ShipGuard.carrier(level, end.anchor) != null;
        }
        for (BlockPos pos : end.frame) {
            if (!chunkLoaded(level, pos)) {
                continue;
            }
            if (!FrameFinder.holds(level.getBlockState(pos), FrameFinder.isCornerPosition(end.frame, pos), link.legacyFrames)) {
                return true;
            }
        }
        for (BlockPos pos : end.interior) {
            if (!chunkLoaded(level, pos)) {
                continue;
            }
            if (level.getBlockState(pos).getBlock() != PortalPlaceholderBlock.instance) {
                return true;
            }
        }
        return false;
    }

    /**
     * Removes portals and placeholder blocks that are currently loaded.
     * Returns true when nothing is left to do.
     */
    private boolean finishLoaded(MinecraftServer server, Link link) {
        boolean done = true;
        for (int i = 0; i < link.portals.size(); i++) {
            PortalRef ref = link.portals.get(i);
            FrameEnd end = i < 2 ? link.from : link.to;
            ServerLevel level = server.getLevel(ref.dimension());
            if (level == null) {
                done = false;
                continue;
            }
            // A moving portal entity lives in world space, often nowhere near its spawn chunk.
            Entity entity = level.getEntity(ref.id());
            if (entity instanceof BreakablePortalEntity portal && !portal.isRemoved()) {
                if (ShipGuard.matches(level, end.anchor, end.carrier)) portal.breakPortalNow();
                else portal.discard();
            } else if (end.carrier == null && !chunkLoaded(level, end.anchor)) {
                done = false;
            }
        }
        done = clearLoaded(server, link.from) && done;
        done = clearLoaded(server, link.to) && done;
        return done;
    }

    private boolean clearLoaded(MinecraftServer server, FrameEnd end) {
        ServerLevel level = server.getLevel(end.dimension);
        if (level == null) {
            return false;
        }
        if (!ShipGuard.matches(level, end.anchor, end.carrier)) {
            return ShipGuard.carrier(level, end.anchor) != null;
        }
        boolean done = true;
        for (BlockPos pos : end.interior) {
            if (!chunkLoaded(level, pos)) {
                done = false;
                continue;
            }
            if (!occupied.containsKey(key(end, pos)) && level.getBlockState(pos).getBlock() == PortalPlaceholderBlock.instance) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
        return done;
    }

    private void index(Link link) {
        indexEnd(link.id, link.from);
        indexEnd(link.id, link.to);
    }

    private void indexEnd(UUID id, FrameEnd end) {
        for (BlockPos pos : end.frame) {
            occupied.put(key(end, pos), id);
        }
        for (BlockPos pos : end.interior) {
            occupied.put(key(end, pos), id);
        }
    }

    private void unindex(Link link) {
        occupied.values().removeIf(id -> id.equals(link.id));
    }

    private static boolean chunkLoaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static DimPos key(FrameEnd end, BlockPos pos) {
        return new DimPos(end.dimension, pos.asLong(), end.carrier);
    }

    private static DimPos key(ServerLevel level, BlockPos pos) {
        return new DimPos(level.dimension(), pos.asLong(), ShipGuard.carrier(level, pos));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("version", 4);
        ListTag selectionList = new ListTag();
        for (FrameEnd.Selection selection : selections.values()) {
            selectionList.add(selection.save());
        }
        tag.put("selections", selectionList);
        ListTag linkList = new ListTag();
        for (Link link : links.values()) {
            linkList.add(link.save());
        }
        tag.put("links", linkList);
        return tag;
    }

    public static Links load(CompoundTag tag, HolderLookup.Provider registries) {
        Links data = new Links();
        int version = tag.contains("version", Tag.TAG_INT) ? tag.getInt("version") : 0;
        for (Tag entry : tag.getList("selections", Tag.TAG_COMPOUND)) {
            FrameEnd.Selection selection = FrameEnd.Selection.load((CompoundTag) entry);
            data.selections.put(selection.token, selection);
        }
        for (Tag entry : tag.getList("links", Tag.TAG_COMPOUND)) {
            Link link = Link.load((CompoundTag) entry, version);
            data.links.put(link.id, link);
            if (!link.breaking) {
                data.index(link);
            }
        }
        return data;
    }

    public record PortalRef(UUID id, ResourceKey<Level> dimension, long anchor) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id);
            tag.putString("dim", dimension.location().toString());
            tag.putLong("anchor", anchor);
            return tag;
        }

        static PortalRef load(CompoundTag tag) {
            ResourceKey<Level> dimension = ResourceKey.create(
                    net.minecraft.core.registries.Registries.DIMENSION,
                    ResourceLocation.parse(tag.getString("dim")));
            return new PortalRef(tag.getUUID("id"), dimension, tag.getLong("anchor"));
        }
    }

    public static final class Link {
        public final UUID id;
        public FrameEnd from;
        public FrameEnd to;
        public List<PortalRef> portals;
        public boolean breaking;

        // A transfer keeps the link ID while replacing all four entity IDs, even for a return trip.
        public boolean owns(GeneralBreakablePortal face) {
            if (breaking) return false;
            for (var ref : portals) {
                if (ref.dimension() == face.level().dimension() && ref.id().equals(face.getUUID())) return true;
            }
            return false;
        }

        public boolean mounted() {
            return from.carrier != null || to.carrier != null;
        }

        /** Exit mode. FRONT is the upright default, including links saved before 1.1.0. */
        public LinkOrientation orientation;
        /**
         * True for a link saved before diamond corners (saved-data version under 3).
         * Crying obsidian still holds that frame until a block is broken or replaced.
         * New links are false and require the corner rule.
         */
        public boolean legacyFrames;
        /** Older saves default to false so the sweep repairs legacy rotations. */
        public boolean orientSynced;

        public Link(UUID id, FrameEnd from, FrameEnd to, List<PortalRef> portals, boolean breaking, LinkOrientation orientation) {
            this(id, from, to, portals, breaking, orientation, false);
        }

        public Link(UUID id, FrameEnd from, FrameEnd to, List<PortalRef> portals, boolean breaking, LinkOrientation orientation, boolean legacyFrames) {
            this.id = id;
            this.from = from;
            this.to = to;
            this.portals = List.copyOf(portals);
            this.breaking = breaking;
            this.orientation = orientation == null ? LinkOrientation.FRONT : orientation;
            this.legacyFrames = legacyFrames;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id);
            tag.put("from", from.save());
            tag.put("to", to.save());
            tag.putBoolean("breaking", breaking);
            tag.putString("orientation", orientation.name());
            tag.putBoolean("legacyFrames", legacyFrames);
            tag.putBoolean("orientSynced", orientSynced);
            ListTag list = new ListTag();
            for (PortalRef ref : portals) {
                list.add(ref.save());
            }
            tag.put("portals", list);
            return tag;
        }

        static Link load(CompoundTag tag, int version) {
            List<PortalRef> refs = new ArrayList<>();
            for (Tag entry : tag.getList("portals", Tag.TAG_COMPOUND)) {
                refs.add(PortalRef.load((CompoundTag) entry));
            }
            boolean legacy = tag.contains("legacyFrames", Tag.TAG_BYTE) ? tag.getBoolean("legacyFrames") : version < 3;
            Link link = new Link(tag.getUUID("id"), FrameEnd.load(tag.getCompound("from")), FrameEnd.load(tag.getCompound("to")), refs, tag.getBoolean("breaking"), LinkOrientation.byName(tag.getString("orientation")), legacy);
            // IP persists the mount reference poses. Re-aligning them to world axes on load
            // would flatten the ship rotation and lose the assembly transform.
            link.orientSynced = tag.getBoolean("orientSynced");
            return link;
        }
    }

    // Sable recycles plots. An unloaded or deleted ship must never reserve a different ship's frame.
    private record DimPos(ResourceKey<Level> dim, long pos, UUID carrier) {}

    /** Present so the sweep can be called with an explicit server from tests. */
    public int activeCount() {
        int n = 0;
        for (Link link : links.values()) {
            if (!link.breaking) {
                n++;
            }
        }
        return n;
    }

    public Set<UUID> activeIds() {
        Set<UUID> ids = new HashSet<>();
        for (Link link : links.values()) {
            if (!link.breaking) {
                ids.add(link.id);
            }
        }
        return ids;
    }
}
