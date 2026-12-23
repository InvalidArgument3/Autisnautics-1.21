package net.autisnautics.shipclaims;

import dev.ryanhcode.sable.sublevel.SubLevel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import xaero.pac.common.server.api.OpenPACServerAPI;

public final class ShipRecord {
    public static final int MODE_PRIVATE = 0;
    public static final int MODE_ALLIES = 1;
    public static final int MODE_PUBLIC = 2;
    public static final int MAX_NAME_LENGTH = 32;
    public static final int MAX_TRUSTED_PLAYERS = 32;

    public static final String[] MODE_LABELS = {"Private", "Team & Allies", "Public"};

    public final UUID owner;
    public final BlockPos offset;
    public String name = "";
    public int mode = MODE_PRIVATE;
    public boolean claimed;
    public boolean load;
    public boolean simulate;
    public final Set<Long> chunks = new HashSet<>();
    public final Set<UUID> trusted = new LinkedHashSet<>();
    public transient String lastError;

    public ShipRecord(UUID owner, BlockPos offset) {
        this.owner = owner;
        this.offset = offset.immutable();
    }

    public static UUID virtualClaimOwnerId(UUID owner) {
        return UUID.nameUUIDFromBytes(("shipclaims:v1:owner:" + owner).getBytes(StandardCharsets.UTF_8));
    }

    public static String sanitizeName(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\u00A7') {
                i++;
                continue;
            }
            if (c >= 32 && c != 127) {
                sb.append(c);
            }
        }
        String trimmed = sb.toString().trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            trimmed = trimmed.substring(0, MAX_NAME_LENGTH).trim();
        }
        return trimmed;
    }

    public static int clampMode(int mode) {
        if (mode < MODE_PRIVATE || mode > MODE_PUBLIC) return MODE_PRIVATE;
        return mode;
    }

    public String displayName(UUID shipId) {
        if (name != null && !name.isBlank()) return name;
        String shortId = shipId == null ? "00000000" : shipId.toString().substring(0, 8);
        return "Ship " + shortId;
    }

    public BlockPos pos(SubLevel s) {
        return s.getPlot().getCenterBlock().offset(offset);
    }

    public boolean admin(Player p) {
        return owner.equals(p.getUUID()) || p.hasPermissions(2);
    }

    public boolean allowed(ServerPlayer player, MinecraftServer server, OpenPACServerAPI api) {
        if (admin(player)) return true;
        return allowedByUuid(player.getUUID(), server, api);
    }

    public boolean allowedByUuid(UUID actorUuid, MinecraftServer server, OpenPACServerAPI api) {
        if (actorUuid == null) return false;
        if (owner.equals(actorUuid)) return true;
        if (mode == MODE_PUBLIC) return true;
        if (trusted.contains(actorUuid)) return true;
        if (server != null) {
            ServerPlayer online = server.getPlayerList().getPlayer(actorUuid);
            if (online != null && online.hasPermissions(2)) return true;
        }
        if (mode == MODE_PRIVATE) return false;
        return PartyAccessBridge.isTeammateOrAlly(server, api, owner, actorUuid);
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("owner", owner);
        t.putLong("offset", offset.asLong());
        t.putInt("mode", clampMode(mode));
        t.putBoolean("claimed", claimed);
        t.putBoolean("load", load);
        t.putBoolean("physics", simulate);
        t.putLongArray("chunks", chunks.stream().mapToLong(Long::longValue).toArray());
        if (name != null && !name.isEmpty()) {
            t.putString("name", name);
        }
        if (!trusted.isEmpty()) {
            ListTag list = new ListTag();
            for (UUID id : trusted) {
                list.add(StringTag.valueOf(id.toString()));
            }
            t.put("trusted", list);
        }
        return t;
    }

    public static ShipRecord load(CompoundTag t) {
        ShipRecord a = new ShipRecord(t.getUUID("owner"), BlockPos.of(t.getLong("offset")));
        a.mode = clampMode(t.getInt("mode"));
        a.claimed = t.getBoolean("claimed");
        a.load = t.getBoolean("load");
        a.simulate = t.getBoolean("physics");
        for (long k : t.getLongArray("chunks")) {
            a.chunks.add(k);
        }
        if (t.contains("name", Tag.TAG_STRING)) {
            a.name = sanitizeName(t.getString("name"));
        }
        if (t.contains("trusted", Tag.TAG_LIST)) {
            ListTag list = t.getList("trusted", Tag.TAG_STRING);
            for (int i = 0; i < list.size() && a.trusted.size() < MAX_TRUSTED_PLAYERS; i++) {
                try {
                    UUID id = UUID.fromString(list.getString(i));
                    if (!id.equals(a.owner)) {
                        a.trusted.add(id);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return a;
    }

    public List<UUID> trustedList() {
        return new ArrayList<>(trusted);
    }
}
