package net.autisnautics.shipclaims;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI;
import xaero.pac.common.server.IServerData;
import xaero.pac.common.server.ServerData;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.claims.player.ServerPlayerClaimInfo;
import xaero.pac.common.server.player.config.PlayerConfig;
import xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI;
import xaero.pac.common.server.player.config.api.v2.IPlayerConfigOptionSpecAPI;
import xaero.pac.common.server.player.config.api.v2.PlayerConfigOptions;

public final class FleetSavedData extends SavedData implements SubLevelObserver {
    private static final int VIRTUAL_CLAIM_BONUS = 1_000_000;

    public ServerLevel level;
    public ServerSubLevelContainer container;
    public final Map<UUID, ShipRecord> ships = new HashMap<>();
    public final Map<Long, ShipRecord> index = new HashMap<>();
    public boolean pending;

    public FleetSavedData() {}

    public FleetSavedData(CompoundTag tag, HolderLookup.Provider provider) {
        for (String key : tag.getAllKeys()) {
            try {
                UUID id = UUID.fromString(key);
                ships.put(id, ShipRecord.load(tag.getCompound(key)));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ships.forEach((id, a) -> tag.put(id.toString(), a.save()));
        return tag;
    }

    public static boolean canClaimAnotherShip(int currentClaimedCount, int maxShipsPerPlayer, boolean isOp, boolean opsBypass) {
        if (maxShipsPerPlayer <= 0) return true;
        if (isOp && opsBypass) return true;
        return currentClaimedCount < maxShipsPerPlayer;
    }

    public static boolean canForceloadAnotherShip(int currentForceloadedCount, int maxForceloadedPerPlayer, boolean isOp, boolean opsBypass) {
        if (maxForceloadedPerPlayer <= 0) return true;
        if (isOp && opsBypass) return true;
        return currentForceloadedCount < maxForceloadedPerPlayer;
    }

    public void release(ShipRecord a, long key) {
        OpenPACServerAPI api = ShipClaims.api;
        if (api != null && level != null) {
            var cm = api.getServerClaimsManager();
            ResourceLocation d = level.dimension().location();
            ChunkPos c = new ChunkPos(key);
            IPlayerChunkClaimAPI old = cm.get(d, c);
            UUID virtualOwner = ShipRecord.virtualClaimOwnerId(a.owner);
            if (old != null && (virtualOwner.equals(old.getPlayerId()) || a.owner.equals(old.getPlayerId()))) {
                cm.unclaim(d, c.x, c.z);
            }
        }
        a.chunks.remove(key);
        index.remove(key, a);
        setDirty();
    }

    public void clear(ShipRecord a) {
        for (long k : List.copyOf(a.chunks)) {
            release(a, k);
        }
    }

    public void unclaimShip(ServerSubLevel s, ShipRecord a) {
        if (a == null) return;
        if (a.simulate && s != null && container != null) {
            container.removeForceLoadTicket(s, ShipClaims.TICKET, true);
        }
        clear(a);
        a.load = false;
        a.simulate = false;
        a.claimed = false;
        a.lastError = null;
        setDirty();
    }

    public void remove(ServerSubLevel s, boolean permanent) {
        if (s == null) return;
        ShipRecord a = ships.get(s.getUniqueId());
        if (a == null) return;
        clear(a);
        if (permanent) {
            if (a.simulate && container != null) {
                container.removeForceLoadTicket(s, ShipClaims.TICKET, true);
            }
            ships.remove(s.getUniqueId());
            setDirty();
        }
    }

    @Override
    public void onSubLevelRemoved(SubLevel s, SubLevelRemovalReason reason) {
        remove((ServerSubLevel) s, reason == SubLevelRemovalReason.REMOVED);
    }

    @Override
    public void onSubLevelAdded(SubLevel s) {
        // Sable allocates before populating the plot; defer sync until post-tick.
        pending = true;
    }

    public void refresh() {
        pending = false;
        if (level == null || container == null || ShipClaims.api == null) return;
        for (UUID id : List.copyOf(ships.keySet())) {
            ShipRecord a = ships.get(id);
            if (a == null) continue;
            ServerSubLevel s = (ServerSubLevel) container.getSubLevel(id);
            if (s == null) {
                if (!a.chunks.isEmpty()) clear(a);
                continue;
            }
            if (!level.getBlockState(a.pos(s)).is(ShipClaims.BLOCK.get())) {
                remove(s, true);
                continue;
            }
            if (a.claimed) {
                String error = sync(s, a);
                var player = level.getServer().getPlayerList().getPlayer(a.owner);
                if (player != null && error != null && !error.equals(a.lastError)) {
                    player.sendSystemMessage(Component.literal("Ship Claims [" + a.displayName(id) + "]: " + error));
                }
                a.lastError = player == null ? null : error;
            }
        }
    }

    public Set<Long> collectWantedChunks(ServerSubLevel s, ShipRecord a) {
        ChunkPos origin = new ChunkPos(a.pos(s));
        Set<Long> wanted = new HashSet<>();
        wanted.add(origin.toLong());
        for (var h : s.getPlot().getLoadedChunks()) {
            ChunkPos c = h.getChunk().getPos();
            if (s.getPlot().contains(c)) {
                wanted.add(c.toLong());
            }
        }
        return wanted;
    }

    public String sync(ServerSubLevel s, ShipRecord a) {
        OpenPACServerAPI api = ShipClaims.api;
        if (api == null || level == null || s == null || a == null) return "Ship Claims backend not ready.";
        var cm = api.getServerClaimsManager();
        ResourceLocation d = level.dimension().location();
        if (!cm.isClaimable(d)) {
            return "OPAC claiming is disabled in " + d + ".";
        }

        UUID virtualOwner = ShipRecord.virtualClaimOwnerId(a.owner);
        ensureVirtualClaimConfig(api, level.getServer(), a.owner, virtualOwner);

        Set<Long> wanted = collectWantedChunks(s, a);
        int maxChunks = ShipClaimConfig.MAX_CHUNKS_PER_SHIP.get();
        if (maxChunks > 0 && wanted.size() > maxChunks) {
            return "Ship spans " + wanted.size() + " plot chunks (server cap: " + maxChunks + ").";
        }

        // Release plot chunks that are no longer part of this ship or were externally altered
        for (long k : List.copyOf(a.chunks)) {
            if (!wanted.contains(k)) {
                release(a, k);
                continue;
            }
            IPlayerChunkClaimAPI old = cm.get(d, new ChunkPos(k));
            if (old == null) {
                index.remove(k, a);
                a.chunks.remove(k);
                setDirty();
            } else if (a.owner.equals(old.getPlayerId())) {
                // Migrate legacy v0.1.1 player-owned plot claim to virtual ship claim owner, freeing player's land quota.
                ChunkPos c = new ChunkPos(k);
                cm.unclaim(d, c.x, c.z);
                index.remove(k, a);
                a.chunks.remove(k);
                setDirty();
            } else if (!virtualOwner.equals(old.getPlayerId())) {
                index.remove(k, a);
                a.chunks.remove(k);
                setDirty();
            } else {
                index.put(k, a);
            }
        }

        boolean wantForceload = a.load && ShipClaimConfig.ALLOW_PLOT_CHUNK_FORCE_LOAD.get();
        String error = null;

        for (long k : wanted) {
            ChunkPos c = new ChunkPos(k);
            IPlayerChunkClaimAPI existing = cm.get(d, c);

            // Migrate any legacy v0.1.1 claim owned directly by a.owner inside this Sable plot
            if (existing != null && a.owner.equals(existing.getPlayerId())) {
                cm.unclaim(d, c.x, c.z);
                existing = null;
            }

            if (existing != null && !virtualOwner.equals(existing.getPlayerId())) {
                error = "Plot chunk " + c + " is already claimed by another owner.";
                continue;
            }

            boolean needsClaim = existing == null || existing.isForceloadable() != wantForceload;
            if (needsClaim) {
                cm.claim(d, virtualOwner, -1, c.x, c.z, wantForceload);
                IPlayerChunkClaimAPI now = cm.get(d, c);
                if (now == null || !virtualOwner.equals(now.getPlayerId())) {
                    error = "OPAC claims are disabled on this server.";
                    continue;
                }
            }

            if (a.chunks.add(k)) {
                setDirty();
            }
            index.put(k, a);
        }

        boolean effectiveLoad = wantForceload && error == null;
        if (a.load != effectiveLoad) {
            a.load = effectiveLoad;
            setDirty();
            // Ensure chunks reflect disabled forceload flag if error occurred
            if (!effectiveLoad) {
                for (long k : a.chunks) {
                    ChunkPos c = new ChunkPos(k);
                    IPlayerChunkClaimAPI cur = cm.get(d, c);
                    if (cur != null && virtualOwner.equals(cur.getPlayerId()) && cur.isForceloadable()) {
                        cm.claim(d, virtualOwner, -1, c.x, c.z, false);
                    }
                }
            }
        }

        boolean wantPhysics = effectiveLoad && ShipClaimConfig.ALLOW_PHYSICS_FORCE_LOAD.get() && a.simulate;
        if (wantPhysics) {
            boolean hasTicket = container.collectForceLoadTickets()
                    .getOrDefault(s, Set.of())
                    .stream()
                    .anyMatch(t -> t.type() == ShipClaims.TICKET);
            if (!hasTicket) {
                container.addForceLoadTicket(s, ShipClaims.TICKET, true);
            }
        } else if (a.simulate) {
            container.removeForceLoadTicket(s, ShipClaims.TICKET, true);
            a.simulate = false;
            setDirty();
        }

        touchVirtualOwnerActivity(level.getServer(), api, virtualOwner);
        return error;
    }

    private static void ensureVirtualClaimConfig(OpenPACServerAPI api, MinecraftServer server, UUID realOwner, UUID virtualOwner) {
        try {
            IPlayerConfigAPI cfg = api.getPlayerConfigManager().getLoadedConfig(virtualOwner);
            if (cfg == null) return;
            setOptionIfDifferent(cfg, PlayerConfigOptions.PROTECT_CLAIMED_CHUNKS, Boolean.TRUE);
            setOptionIfDifferent(cfg, PlayerConfigOptions.BONUS_CHUNK_CLAIMS, VIRTUAL_CLAIM_BONUS);
            setOptionIfDifferent(cfg, PlayerConfigOptions.BONUS_CHUNK_FORCELOADS, VIRTUAL_CLAIM_BONUS);
            setOptionIfDifferent(cfg, PlayerConfigOptions.FORCELOAD, Boolean.TRUE);
            setOptionIfDifferent(cfg, PlayerConfigOptions.OFFLINE_FORCELOAD, Boolean.TRUE);

            String ownerName = PartyAccessBridge.resolveUsername(server, realOwner);
            String claimLabel = ownerName + "'s Ship";
            if (claimLabel.length() > 100) claimLabel = claimLabel.substring(0, 100);
            setOptionIfDifferent(cfg, PlayerConfigOptions.CLAIMS_NAME, claimLabel);
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> void setOptionIfDifferent(IPlayerConfigAPI cfg, IPlayerConfigOptionSpecAPI<T> option, T value) {
        T current = cfg.getRaw(option);
        if (Objects.equals(current, value)) return;
        if (cfg instanceof PlayerConfig raw) {
            raw.forceSet(option, value);
        } else {
            cfg.tryToSet(option, value);
        }
    }

    private static void touchVirtualOwnerActivity(MinecraftServer server, OpenPACServerAPI api, UUID virtualOwner) {
        if (server == null || api == null) return;
        try {
            IServerData<?, ?> data = ServerData.from(server);
            if (data == null || data.getServerInfo() == null) return;
            var info = api.getServerClaimsManager().getPlayerInfo(virtualOwner);
            if (info instanceof ServerPlayerClaimInfo spci) {
                spci.registerActivity(data.getServerInfo());
            }
        } catch (Throwable ignored) {
        }
    }
}
