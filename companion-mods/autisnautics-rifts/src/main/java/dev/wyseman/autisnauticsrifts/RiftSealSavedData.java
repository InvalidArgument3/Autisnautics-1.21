package dev.wyseman.autisnauticsrifts;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-dimension SavedData tracking sealed/unsealed boss-plugged rifts and the
 * bounding boxes of placed Cataclysm plug structures.
 *
 * All lookups support proximity matching (radius ~128 blocks) so slight jitter
 * in RiftLocator.findNearestRift never causes duplicate structures or missed unseals.
 */
public class RiftSealSavedData extends SavedData {
    private static final String NAME = "autisnautics_rifts_seals";
    public static final int DEDUP_RADIUS = 128;

    public record PlugRecord(String key, String boundary, int centerX, int centerZ, BoundingBox box) {}

    private final Set<String> unsealed = new HashSet<>();
    private final Map<String, PlugRecord> placed = new HashMap<>();
    private final Set<String> rebuildPending = new HashSet<>();
    private final Set<String> clearPending = new HashSet<>();

    public static RiftSealSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            new Factory<>(RiftSealSavedData::new, RiftSealSavedData::load, null),
            NAME
        );
    }

    public static String keyOf(String boundary, int centerX, int centerZ) {
        return boundary + "|" + centerX + "|" + centerZ;
    }

    private static RiftSealSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        RiftSealSavedData data = new RiftSealSavedData();
        ListTag unsealedList = tag.getList("unsealed", Tag.TAG_STRING);
        for (int i = 0; i < unsealedList.size(); i++) {
            data.unsealed.add(unsealedList.getString(i));
        }
        ListTag placedList = tag.getList("placed", Tag.TAG_COMPOUND);
        for (int i = 0; i < placedList.size(); i++) {
            CompoundTag c = placedList.getCompound(i);
            String key = c.getString("key");
            String boundary = c.getString("boundary");
            int cx = c.getInt("cx");
            int cz = c.getInt("cz");
            BoundingBox box = new BoundingBox(
                c.getInt("minX"), c.getInt("minY"), c.getInt("minZ"),
                c.getInt("maxX"), c.getInt("maxY"), c.getInt("maxZ")
            );
            data.placed.put(key, new PlugRecord(key, boundary, cx, cz, box));
        }
        ListTag rebuildList = tag.getList("rebuildPending", Tag.TAG_STRING);
        for (int i = 0; i < rebuildList.size(); i++) {
            data.rebuildPending.add(rebuildList.getString(i));
        }
        ListTag clearList = tag.getList("clearPending", Tag.TAG_STRING);
        for (int i = 0; i < clearList.size(); i++) {
            data.clearPending.add(clearList.getString(i));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag unsealedList = new ListTag();
        for (String k : unsealed) {
            unsealedList.add(StringTag.valueOf(k));
        }
        tag.put("unsealed", unsealedList);

        ListTag placedList = new ListTag();
        for (PlugRecord rec : placed.values()) {
            CompoundTag c = new CompoundTag();
            c.putString("key", rec.key());
            c.putString("boundary", rec.boundary());
            c.putInt("cx", rec.centerX());
            c.putInt("cz", rec.centerZ());
            c.putInt("minX", rec.box().minX());
            c.putInt("minY", rec.box().minY());
            c.putInt("minZ", rec.box().minZ());
            c.putInt("maxX", rec.box().maxX());
            c.putInt("maxY", rec.box().maxY());
            c.putInt("maxZ", rec.box().maxZ());
            placedList.add(c);
        }
        tag.put("placed", placedList);

        ListTag rebuildList = new ListTag();
        for (String k : rebuildPending) {
            rebuildList.add(StringTag.valueOf(k));
        }
        tag.put("rebuildPending", rebuildList);

        ListTag clearList = new ListTag();
        for (String k : clearPending) {
            clearList.add(StringTag.valueOf(k));
        }
        tag.put("clearPending", clearList);
        return tag;
    }

    public boolean isUnsealed(String key) {
        return unsealed.contains(key);
    }

    public boolean isNearbyUnsealed(String boundary, int x, int z) {
        if (unsealed.contains(keyOf(boundary, x, z))) {
            return true;
        }
        long rSq = (long) DEDUP_RADIUS * DEDUP_RADIUS;
        String prefix = boundary + "|";
        for (String k : unsealed) {
            if (!k.startsWith(prefix)) continue;
            int sep = k.indexOf('|', prefix.length());
            if (sep < 0) continue;
            try {
                int ux = Integer.parseInt(k.substring(prefix.length(), sep));
                int uz = Integer.parseInt(k.substring(sep + 1));
                long dx = (long) ux - x;
                long dz = (long) uz - z;
                if (dx * dx + dz * dz <= rSq) {
                    return true;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return false;
    }

    public boolean markUnsealed(String key) {
        boolean added = unsealed.add(key);
        boolean clearedRebuild = rebuildPending.remove(key);
        if (added || clearedRebuild) {
            setDirty();
        }
        return added;
    }

    public boolean isPlaced(String key) {
        return placed.containsKey(key);
    }

    @Nullable
    public PlugRecord findNearbyPlaced(String boundary, int x, int z) {
        PlugRecord exact = placed.get(keyOf(boundary, x, z));
        if (exact != null) return exact;
        long rSq = (long) DEDUP_RADIUS * DEDUP_RADIUS;
        for (PlugRecord rec : placed.values()) {
            if (!boundary.equals(rec.boundary())) continue;
            long dx = (long) rec.centerX() - x;
            long dz = (long) rec.centerZ() - z;
            if (dx * dx + dz * dz <= rSq) {
                return rec;
            }
        }
        return null;
    }

    @Nullable
    public PlugRecord getPlaced(String key) {
        return placed.get(key);
    }

    public void recordPlaced(String key, String boundary, int centerX, int centerZ, BoundingBox box) {
        placed.put(key, new PlugRecord(key, boundary, centerX, centerZ, box));
        rebuildPending.remove(key);
        setDirty();
    }

    public void removePlaced(String key) {
        boolean changed = placed.remove(key) != null;
        changed |= rebuildPending.remove(key);
        if (changed) {
            setDirty();
        }
    }

    public boolean isRebuildPending(String key) {
        return rebuildPending.contains(key);
    }

    public void clearRebuildPending(String key) {
        if (rebuildPending.remove(key)) {
            setDirty();
        }
    }

    public Set<String> allRebuildPending() {
        return Set.copyOf(rebuildPending);
    }

    public void markClearPending(String key) {
        if (clearPending.add(key)) {
            setDirty();
        }
    }

    public void clearClearPending(String key) {
        if (clearPending.remove(key)) {
            setDirty();
        }
    }

    public Set<String> allClearPending() {
        return Set.copyOf(clearPending);
    }

    /**
     * Reseals all rifts for the given boundary and queues every previously placed
     * boss plug structure on that boundary for lazy regeneration.
     */
    public int resealAll(String boundary) {
        String prefix = boundary + "|";
        int affected = 0;
        var it = unsealed.iterator();
        while (it.hasNext()) {
            if (it.next().startsWith(prefix)) {
                it.remove();
                affected++;
            }
        }
        int queued = 0;
        for (PlugRecord rec : placed.values()) {
            if (boundary.equals(rec.boundary())) {
                clearPending.remove(rec.key());
                if (rebuildPending.add(rec.key())) {
                    queued++;
                }
            }
        }
        if (affected > 0 || queued > 0) {
            setDirty();
        }
        return Math.max(affected, queued);
    }

    /**
     * Reseals any unsealed rift near (x, z) for the given boundary and marks its
     * placed boss plug (if any) for regeneration.
     */
    public boolean resealNearby(String boundary, int x, int z) {
        boolean changed = false;
        long rSq = (long) DEDUP_RADIUS * DEDUP_RADIUS;
        String prefix = boundary + "|";
        var it = unsealed.iterator();
        while (it.hasNext()) {
            String k = it.next();
            if (!k.startsWith(prefix)) continue;
            int sep = k.indexOf('|', prefix.length());
            if (sep < 0) continue;
            try {
                int ux = Integer.parseInt(k.substring(prefix.length(), sep));
                int uz = Integer.parseInt(k.substring(sep + 1));
                long dx = (long) ux - x;
                long dz = (long) uz - z;
                if (dx * dx + dz * dz <= rSq) {
                    it.remove();
                    changed = true;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        PlugRecord rec = findNearbyPlaced(boundary, x, z);
        if (rec != null) {
            changed |= clearPending.remove(rec.key());
            if (rebuildPending.add(rec.key())) {
                changed = true;
            }
        }
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public Collection<PlugRecord> allPlaced() {
        return placed.values();
    }
}
