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
 * bounding boxes of placed Cataclysm plug structures so defeating the boss can
 * cleanly dissolve both the entire structure and the full rift disc.
 */
public class RiftSealSavedData extends SavedData {
    private static final String NAME = "autisnautics_rifts_seals";

    public record PlugRecord(String key, String boundary, int centerX, int centerZ, BoundingBox box) {}

    private final Set<String> unsealed = new HashSet<>();
    private final Map<String, PlugRecord> placed = new HashMap<>();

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
        return tag;
    }

    public boolean isUnsealed(String key) {
        return unsealed.contains(key);
    }

    public boolean markUnsealed(String key) {
        if (unsealed.add(key)) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean isPlaced(String key) {
        return placed.containsKey(key);
    }

    @Nullable
    public PlugRecord getPlaced(String key) {
        return placed.get(key);
    }

    public void recordPlaced(String key, String boundary, int centerX, int centerZ, BoundingBox box) {
        placed.put(key, new PlugRecord(key, boundary, centerX, centerZ, box));
        setDirty();
    }

    public Collection<PlugRecord> allPlaced() {
        return placed.values();
    }
}
