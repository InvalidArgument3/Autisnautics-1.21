package dev.wyseman.autisnauticsrifts;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * World-wide SavedData (stored on Overworld) tracking Ender Dragon prestige kills,
 * the 6-hour post-kill respawn countdown, active Infernal boss difficulty tier,
 * and per-boss-room respawn generations.
 *
 * <p>Boss count per room scales with {@link #activePrestigeLevel}:
 * <ul>
 *   <li>Kills 0–4: 1 boss per room</li>
 *   <li>Kills 5–9: 2 bosses per room</li>
 *   <li>Kills 10–14: 3 bosses per room</li>
 *   <li>Kills 15–19: 4 bosses per room</li>
 *   <li>Kills 20+: 5 bosses per room (maximum)</li>
 * </ul>
 */
public class RiftPrestigeSavedData extends SavedData {
    private static final String NAME = "autisnautics_rifts_prestige";
    public static final int MAX_BOSSES_PER_ROOM = 5;

    private int dragonKills = 0;
    private int activePrestigeLevel = 0;
    private long respawnAtEpochMs = 0L;
    private boolean endRespawnPending = false;
    private final Map<String, Integer> roomRespawnLevels = new HashMap<>();

    @Nullable
    public static RiftPrestigeSavedData get(@Nullable MinecraftServer server) {
        if (server == null) return null;
        ServerLevel overworld = server.overworld();
        if (overworld == null) return null;
        return overworld.getDataStorage().computeIfAbsent(
            new Factory<>(RiftPrestigeSavedData::new, RiftPrestigeSavedData::load, null),
            NAME
        );
    }

    public static int bossCountForLevel(int prestigeLevel) {
        if (prestigeLevel <= 0) return 1;
        return Math.min(MAX_BOSSES_PER_ROOM, 1 + (prestigeLevel / 5));
    }

    public static int getMaxBossesPerRoom(@Nullable MinecraftServer server) {
        RiftPrestigeSavedData data = get(server);
        return data == null ? 1 : bossCountForLevel(data.getActivePrestigeLevel());
    }

    private static RiftPrestigeSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        RiftPrestigeSavedData data = new RiftPrestigeSavedData();
        data.dragonKills = Math.max(0, tag.getInt("dragonKills"));
        data.activePrestigeLevel = Math.max(0, tag.getInt("activePrestigeLevel"));
        data.respawnAtEpochMs = Math.max(0L, tag.getLong("respawnAtEpochMs"));
        data.endRespawnPending = tag.getBoolean("endRespawnPending");
        ListTag rooms = tag.getList("roomRespawnLevels", Tag.TAG_COMPOUND);
        for (int i = 0; i < rooms.size(); i++) {
            CompoundTag entry = rooms.getCompound(i);
            String key = entry.getString("key");
            int lvl = entry.getInt("level");
            if (!key.isEmpty()) {
                data.roomRespawnLevels.put(key, lvl);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("dragonKills", dragonKills);
        tag.putInt("activePrestigeLevel", activePrestigeLevel);
        tag.putLong("respawnAtEpochMs", respawnAtEpochMs);
        tag.putBoolean("endRespawnPending", endRespawnPending);
        ListTag rooms = new ListTag();
        for (Map.Entry<String, Integer> e : roomRespawnLevels.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("key", e.getKey());
            entry.putInt("level", e.getValue());
            rooms.add(entry);
        }
        tag.put("roomRespawnLevels", rooms);
        return tag;
    }

    public int getDragonKills() {
        return dragonKills;
    }

    public int getActivePrestigeLevel() {
        return activePrestigeLevel;
    }

    public long getRespawnAtEpochMs() {
        return respawnAtEpochMs;
    }

    public boolean isRespawnPending() {
        return respawnAtEpochMs > 0L;
    }

    public boolean isEndRespawnPending() {
        return endRespawnPending;
    }

    public int incrementDragonKillsAndScheduleRespawn(long delayMs) {
        dragonKills++;
        respawnAtEpochMs = System.currentTimeMillis() + Math.max(1000L, delayMs);
        setDirty();
        return dragonKills;
    }

    public void activateScheduledRespawn() {
        activePrestigeLevel = Math.max(activePrestigeLevel, dragonKills);
        respawnAtEpochMs = 0L;
        endRespawnPending = true;
        setDirty();
    }

    public void setPrestigeLevelImmediate(int level) {
        int clamped = Math.max(0, level);
        dragonKills = clamped;
        activePrestigeLevel = clamped;
        respawnAtEpochMs = 0L;
        endRespawnPending = clamped > 0;
        roomRespawnLevels.clear();
        setDirty();
    }

    public void clearEndRespawnPending() {
        if (endRespawnPending) {
            endRespawnPending = false;
            setDirty();
        }
    }

    public int getRoomRespawnLevel(String roomKey) {
        return roomRespawnLevels.getOrDefault(roomKey, 0);
    }

    public void markRoomRespawned(String roomKey, int level) {
        roomRespawnLevels.put(roomKey, level);
        setDirty();
    }
}
