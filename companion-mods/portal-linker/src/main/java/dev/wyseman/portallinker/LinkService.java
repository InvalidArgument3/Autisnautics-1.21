package dev.wyseman.portallinker;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.api.PortalAPI;
import qouteall.imm_ptl.core.compat.ship_portals.IPShipPortals;
import qouteall.imm_ptl.core.portal.PortalExtension;
import qouteall.imm_ptl.core.portal.PortalManipulation;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.imm_ptl.core.portal.nether_portal.BlockPortalShape;
import qouteall.q_misc_util.my_util.DQuaternion;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;
import qouteall.imm_ptl.core.portal.nether_portal.NetherPortalGeneration;

public final class LinkService {
    public record Attempt(boolean success, String key, Object[] args, @Nullable UUID linkId) {
        public static Attempt fail(String key, Object... args) {
            return new Attempt(false, key, args, null);
        }

        public static Attempt ok(String key, @Nullable UUID linkId, Object... args) {
            return new Attempt(true, key, args, linkId);
        }
    }

    private LinkService() {}

    public static Attempt use(@Nullable ServerPlayer player, ServerLevel level, BlockPos clicked, ItemStack stack) {
        Links links = Links.get(level.getServer());
        UUID token = LinkerItems.token(stack);
        if (token == null) {
            return store(player, level, clicked, stack, links);
        }
        FrameEnd.Selection selection = links.selection(token);
        if (selection == null) {
            LinkerItems.clear(stack);
            return Attempt.fail("portal_linker.gone");
        }
        return link(player, level, clicked, stack, links, selection);
    }

    public static Attempt clear(ServerLevel level, ItemStack stack) {
        UUID token = LinkerItems.token(stack);
        if (token == null) {
            return Attempt.fail("portal_linker.none_stored");
        }
        Links.get(level.getServer()).removeSelection(token);
        LinkerItems.clear(stack);
        return Attempt.ok("portal_linker.cleared", null);
    }

    private static Attempt store(@Nullable ServerPlayer player, ServerLevel level, BlockPos clicked, ItemStack stack, Links links) {
        int max = Config.maxInterior();
        FrameFinder.Result found = scan(level, clicked, max);
        Attempt problem = scanProblem(found, max);
        if (problem != null) {
            return problem;
        }
        FrameEnd end = FrameEnd.fromShape(level, found.only());
        problem = validate(level.getServer(), end);
        if (problem != null) {
            return problem;
        }
        int claim = ClaimGuard.shipAccess(player, level, end);
        if (claim != ClaimGuard.OK) return Attempt.fail(claim == ClaimGuard.DENY ? "portal_linker.claim" : "portal_linker.claim_error");
        if (links.occupied(end)) {
            return Attempt.fail("portal_linker.already");
        }
        UUID token = UUID.randomUUID();
        links.putSelection(new FrameEnd.Selection(token, end));
        LinkerItems.write(stack, token, end.u, end.v, end.dimension.location().toString());
        return Attempt.ok("portal_linker.stored", null, end.u, end.v);
    }

    private static Attempt link(@Nullable ServerPlayer player, ServerLevel level, BlockPos clicked, ItemStack stack, Links links, FrameEnd.Selection selection) {
        int max = Config.maxInterior();
        FrameFinder.Result found = scan(level, clicked, max);
        Attempt problem = scanProblem(found, max);
        if (problem != null) {
            return problem;
        }
        FrameEnd second = FrameEnd.fromShape(level, found.only());
        FrameEnd first = selection.end;
        if (first.samePlace(second)) {
            return Attempt.fail("portal_linker.same");
        }
        if (!first.sameOpening(second)) {
            return Attempt.fail("portal_linker.mismatch");
        }
        if (first.overlaps(second)) {
            return Attempt.fail("portal_linker.overlap");
        }
        problem = validate(level.getServer(), first);
        if (problem != null) {
            if (!"portal_linker.gone".equals(problem.key)) return problem;
            links.removeSelection(selection.token);
            LinkerItems.clear(stack);
            return problem;
        }
        problem = validate(level.getServer(), second);
        if (problem != null) {
            return problem;
        }
        if (links.occupied(first) || links.occupied(second)) {
            return Attempt.fail("portal_linker.already");
        }
        ServerLevel fromLevel = level.getServer().getLevel(first.dimension);
        int claim = ClaimGuard.checkFrames(player, fromLevel, first, level, second);
        if (claim == ClaimGuard.DENY) {
            return Attempt.fail("portal_linker.claim");
        }
        if (claim == ClaimGuard.ERROR) {
            return Attempt.fail("portal_linker.claim_error");
        }
        if (player != null && Config.catalystEnabled() && !payCatalyst(player, stack, false)) {
            return Attempt.fail("portal_linker.catalyst", Config.catalystCount(), Config.catalystId().toString());
        }

        UUID id = UUID.randomUUID();
        LinkOrientation orientation = LinkerItems.orientation(stack);
        List<GeneralBreakablePortal> portals;
        ShipMounts mounts = null;
        try {
            portals = build(level.getServer(), id, first, second, orientation);
            if (first.carrier != null || second.carrier != null) {
                mounts = new ShipMounts(portals, first, second);
                mounts.place(portals, portals);
            }
            NetherPortalGeneration.fillInPlaceHolderBlocks(fromLevel, first.shape());
            NetherPortalGeneration.fillInPlaceHolderBlocks(level, second.shape());
        } catch (RuntimeException e) {
            PortalLinker.LOG.error("Portal link failed before the entities existed", e);
            clearInterior(level.getServer(), first);
            clearInterior(level.getServer(), second);
            return Attempt.fail("portal_linker.no_frame", max);
        }
        Links.Link link = new Links.Link(id, first, second, references(portals), true, orientation);
        links.begin(link);
        try {
            spawn(id, portals, mounts);
        } catch (RuntimeException e) {
            PortalLinker.LOG.error("Portal link failed while spawning {}", id, e);
            links.abort(level.getServer(), id);
            return Attempt.fail("portal_linker.no_frame", max);
        }
        links.commit(id);
        link.orientSynced = true;
        links.removeSelection(selection.token);
        LinkerItems.clear(stack);
        if (player != null && Config.catalystEnabled()) {
            payCatalyst(player, stack, true);
        }
        PortalLinker.LOG.info("Linked portals {} ({}x{}, {}) {} -> {}", id, first.u, first.v, orientation, first.dimension.location(), second.dimension.location());
        return Attempt.ok("portal_linker.linked", id, first.u, first.v, orientation.label());
    }

    private static List<Links.PortalRef> references(List<GeneralBreakablePortal> portals) {
        return portals.stream().map(p -> new Links.PortalRef(p.getUUID(), p.level().dimension(),
                p.blockPosition().asLong())).toList();
    }

    private static void spawn(UUID id, List<GeneralBreakablePortal> portals, @Nullable ShipMounts mounts) {
        for (var portal : portals) {
            portal.getPersistentData().putUUID(Links.ENTITY_LINK, id);
            PortalAPI.spawnServerEntity(portal);
            if (!portal.isAddedToLevel()) throw new IllegalStateException("Portal spawn rejected");
        }
        if (mounts != null) mounts.attach();
        portals.forEach(GeneralBreakablePortal::reloadAndSyncToClient);
    }

    static List<Links.PortalRef> restoreFaces(MinecraftServer server, Links.Link link, boolean reverse,
            @Nullable UnilateralPortalState lastFar) {
        var portals = build(server, link.id, link.from, link.to, link.orientation);
        var mounts = new ShipMounts(portals, link.from, link.to, reverse, lastFar);
        mounts.place(portals, portals);
        try {
            spawn(link.id, portals, mounts);
            return references(portals);
        } catch (RuntimeException e) {
            for (var portal : portals) if (portal.isAddedToLevel()) portal.discard();
            throw e;
        }
    }

    /** Cycles the exit mode of the link that owns this block. Server-side; the caller already checked the player is sneaking. */
    public static Attempt retune(@Nullable ServerPlayer player, ServerLevel level, BlockPos clicked, int steps) {
        Links links = Links.get(level.getServer());
        Links.Link link = links.linkAt(level, clicked);
        if (link == null) {
            return Attempt.fail("portal_linker.none_stored");
        }
        var from = level.getServer().getLevel(link.from.dimension);
        var to = level.getServer().getLevel(link.to.dimension);
        if (from == null || to == null) return Attempt.fail("portal_linker.dimension");
        if (!ShipGuard.matches(from, link.from.anchor, link.from.carrier)
                || !ShipGuard.matches(to, link.to.anchor, link.to.carrier)) return Attempt.fail("portal_linker.ship");
        int claim = ClaimGuard.checkFrames(player, from, link.from, to, link.to);
        if (claim != ClaimGuard.OK) return Attempt.fail(claim == ClaimGuard.DENY ? "portal_linker.claim" : "portal_linker.claim_error");
        link.orientation = link.orientation.cycle(steps);
        link.orientSynced = false;
        links.setDirty();
        if (LinkRotation.sync(level.getServer(), link)) {
            link.orientSynced = true;
        }
        PortalLinker.LOG.info("Portal link {} exit is now {}", link.id, link.orientation);
        return Attempt.ok("portal_linker.orient.updated", link.id, link.orientation.label());
    }

    static List<GeneralBreakablePortal> build(MinecraftServer server, UUID id, FrameEnd from, FrameEnd to, LinkOrientation orientation) {
        ServerLevel fromLevel = server.getLevel(from.dimension);
        ServerLevel toLevel = server.getLevel(to.dimension);
        BlockPortalShape fromShape = from.shape();
        BlockPortalShape toShape = to.shape();

        GeneralBreakablePortal fromFace = GeneralBreakablePortal.ENTITY_TYPE.create(fromLevel);
        GeneralBreakablePortal toFace = GeneralBreakablePortal.ENTITY_TYPE.create(toLevel);
        if (fromFace == null || toFace == null) {
            throw new IllegalStateException("Immersive Portals did not create a breakable portal");
        }
        fromShape.initPortalPosAxisShape(fromFace, Direction.AxisDirection.POSITIVE);
        toShape.initPortalPosAxisShape(toFace, Direction.AxisDirection.POSITIVE);
        PortalFrames.align(fromFace, fromShape);
        PortalFrames.align(toFace, toShape);
        fromFace.setDestDim(toLevel.dimension());
        fromFace.setDestination(toShape.innerAreaBox.getCenterVec());
        toFace.setDestDim(fromLevel.dimension());
        toFace.setDestination(fromShape.innerAreaBox.getCenterVec());
        DQuaternion rotation = LinkRotation.between(fromFace, toFace, orientation);
        fromFace.setRotation(rotation);
        toFace.setRotation(rotation.getConjugated());
        fromFace.updateCache();
        toFace.updateCache();

        GeneralBreakablePortal fromBack = PortalManipulation.createFlippedPortal(fromFace, GeneralBreakablePortal.ENTITY_TYPE);
        GeneralBreakablePortal toBack = PortalManipulation.createFlippedPortal(toFace, GeneralBreakablePortal.ENTITY_TYPE);
        fromFace.blockPortalShape = fromShape;
        fromBack.blockPortalShape = fromShape;
        toFace.blockPortalShape = toShape;
        toBack.blockPortalShape = toShape;
        fromFace.reversePortalId = toFace.getUUID();
        toFace.reversePortalId = fromFace.getUUID();
        fromBack.reversePortalId = toBack.getUUID();
        toBack.reversePortalId = fromBack.getUUID();
        String tag = id.toString();
        List<GeneralBreakablePortal> portals = List.of(fromFace, fromBack, toFace, toBack);
        for (GeneralBreakablePortal portal : portals) {
            portal.portalTag = tag;
            portal.updateCache();
        }
        PortalExtension.initializeClusterBind(fromFace, fromBack, toFace, toBack);
        return portals;
    }

    private static void clearInterior(MinecraftServer server, FrameEnd end) {
        ServerLevel level = server.getLevel(end.dimension);
        if (level == null) {
            return;
        }
        for (BlockPos pos : end.interior) {
            if (level.getBlockState(pos).getBlock() == qouteall.imm_ptl.core.portal.PortalPlaceholderBlock.instance) {
                level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static Attempt validate(MinecraftServer server, FrameEnd end) {
        ServerLevel level = server.getLevel(end.dimension);
        if (level == null) {
            return Attempt.fail("portal_linker.dimension");
        }
        List<BlockPos> all = blocks(end);
        if (end.carrier != null && !IPShipPortals.isEnabled()) return Attempt.fail("portal_linker.ship_disabled");
        for (BlockPos pos : all) {
            if (!ShipGuard.matches(level, pos, end.carrier)) return Attempt.fail("portal_linker.ship");
        }
        for (BlockPos pos : ShipGuard.worldBlocks(level, end, all)) {
            if (!level.getWorldBorder().isWithinBounds(pos)) {
                return Attempt.fail("portal_linker.border");
            }
        }
        for (BlockPos pos : end.frame) {
            level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            boolean corner = FrameFinder.isCornerPosition(end.frame, pos);
            if (!FrameFinder.holds(level.getBlockState(pos), corner, false)) {
                return Attempt.fail("portal_linker.gone");
            }
        }
        for (BlockPos pos : end.interior) {
            level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                return Attempt.fail("portal_linker.gone");
            }
        }
        return null;
    }

    static List<BlockPos> blocks(FrameEnd end) {
        List<BlockPos> all = new ArrayList<>(end.frame.size() + end.interior.size());
        all.addAll(end.frame);
        all.addAll(end.interior);
        return all;
    }

    private static FrameFinder.Result scan(ServerLevel level, BlockPos clicked, int max) {
        java.util.function.Predicate<BlockPos> edge = pos -> FrameFinder.isEdge(level.getBlockState(pos));
        java.util.function.Predicate<BlockPos> corner = pos -> FrameFinder.isCorner(level.getBlockState(pos));
        java.util.function.Predicate<BlockPos> open = pos -> level.getBlockState(pos).isAir();
        if (!Config.distinctCorners()) {
            return FrameFinder.find(clicked, pos -> edge.test(pos) || corner.test(pos), open, max);
        }
        return FrameFinder.find(clicked, edge, corner, open, max);
    }

    private static Attempt scanProblem(FrameFinder.Result found, int max) {
        return switch (found.status()) {
            case FOUND -> null;
            case TOO_SMALL -> Attempt.fail("portal_linker.too_small");
            case TOO_BIG -> Attempt.fail("portal_linker.too_big", max);
            case AMBIGUOUS -> Attempt.fail("portal_linker.ambiguous");
            case NONE -> Attempt.fail("portal_linker.no_frame", max);
        };
    }

    private static boolean payCatalyst(ServerPlayer player, ItemStack hand, boolean consume) {
        ResourceLocation id = Config.catalystId();
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) {
            return false;
        }
        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
        int need = Config.catalystCount();
        if (count(player, item, hand) < need) {
            return false;
        }
        if (!consume) {
            return true;
        }
        int left = need;
        left = shrink(player.getInventory().items, item, hand, left);
        shrink(player.getInventory().offhand, item, hand, left);
        return true;
    }

    private static int count(ServerPlayer player, Item item, ItemStack hand) {
        return count(player.getInventory().items, item, hand) + count(player.getInventory().offhand, item, hand);
    }

    private static int count(List<ItemStack> stacks, Item item, ItemStack hand) {
        int n = 0;
        for (ItemStack stack : stacks) {
            if (stack != hand && stack.is(item)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static int shrink(List<ItemStack> stacks, Item item, ItemStack hand, int left) {
        for (ItemStack stack : stacks) {
            if (left <= 0) {
                return 0;
            }
            if (stack == hand || !stack.is(item)) {
                continue;
            }
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        return left;
    }
}
