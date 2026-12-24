package dev.wyseman.portallinker;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.ModList;

/**
 * Soft check against Open Parties and Claims. Missing mod means the link is allowed.
 * A failed lookup refuses the link.
 */
public final class ClaimGuard {
    public static final int OK = 0;
    public static final int DENY = 1;
    public static final int ERROR = 2;

    private static boolean lookedUp;
    private static Method getApi;
    private static Method getProtection;
    private static Method hasAccess;
    private static Method affected;
    private static boolean broken;

    private ClaimGuard() {}

    // ShipClaims indexes virtual claims in plot chunks. Check the UUID as well because
    // a freshly assembled ship can be used before its chunk index has refreshed.
    static int shipAccess(ServerPlayer player, ServerLevel level, FrameEnd end) {
        if (player == null || end.carrier == null || !ModList.get().isLoaded("shipclaims")) return OK;
        try {
            Class<?> claims = Class.forName("net.autisnautics.shipclaims.ShipClaims");
            Object fleet = claims.getMethod("attach", ServerLevel.class).invoke(null, level);
            if (fleet == null) return ERROR;
            Map<?, ?> ships = (Map<?, ?>) fleet.getClass().getField("ships").get(fleet);
            Object record = ships.get(end.carrier);
            if (record == null || !record.getClass().getField("claimed").getBoolean(record)) return OK;
            var api = claims.getField("api");
            var allowed = record.getClass().getMethod("allowed", ServerPlayer.class,
                    net.minecraft.server.MinecraftServer.class, api.getType());
            return Boolean.TRUE.equals(allowed.invoke(record, player, level.getServer(), api.get(null))) ? OK : DENY;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            PortalLinker.LOG.warn("Ship Claims lookup failed, refusing link", e);
            return ERROR;
        }
    }

    static int checkFrames(ServerPlayer player, ServerLevel fromLevel, FrameEnd from, ServerLevel toLevel, FrameEnd to) {
        int first = shipAccess(player, fromLevel, from);
        if (first != OK) return first;
        int second = shipAccess(player, toLevel, to);
        if (second != OK) return second;
        if (player == null || !ModList.get().isLoaded("openpartiesandclaims")) {
            return OK;
        }
        lookup();
        if (broken) {
            return ERROR;
        }
        try {
            Object api = getApi.invoke(null, player.getServer());
            Object protection = getProtection.invoke(api);
            // Check access to both virtual ship claims and occupied land. Cross-chunk
            // effects are between the real locations, never a ship's storage plot and land.
            var a = LinkService.blocks(from);
            var b = LinkService.blocks(to);
            var fromWorld = chunks(ShipGuard.worldBlocks(fromLevel, from, a));
            var toWorld = chunks(ShipGuard.worldBlocks(toLevel, to, b));
            var fromChunks = chunks(a);
            var toChunks = chunks(b);
            fromChunks.addAll(fromWorld);
            toChunks.addAll(toWorld);
            ResourceLocation fromDim = fromLevel.dimension().location();
            ResourceLocation toDim = toLevel.dimension().location();
            for (ChunkPos chunk : fromChunks) {
                if (!allowed(protection, player, fromDim, chunk)) {
                    return DENY;
                }
            }
            for (ChunkPos chunk : toChunks) {
                if (!allowed(protection, player, toDim, chunk)) {
                    return DENY;
                }
            }
            for (ChunkPos origin : fromWorld) {
                for (ChunkPos destination : toWorld) {
                    Object blocked = affected.invoke(protection, toLevel, destination, fromLevel, origin, false, true, true);
                    if (Boolean.TRUE.equals(blocked)) {
                        return DENY;
                    }
                }
            }
            return OK;
        } catch (ReflectiveOperationException e) {
            broken = true;
            PortalLinker.LOG.warn("Open Parties and Claims rejected the lookup; links are refused until restart", e);
            return ERROR;
        }
    }

    private static boolean allowed(Object protection, ServerPlayer player, ResourceLocation dim, ChunkPos chunk) throws ReflectiveOperationException {
        Object result = hasAccess.invoke(protection, player, dim, chunk.x, chunk.z);
        return Boolean.TRUE.equals(result);
    }

    private static Set<ChunkPos> chunks(Iterable<BlockPos> blocks) {
        Set<ChunkPos> chunks = new HashSet<>();
        for (BlockPos pos : blocks) {
            chunks.add(new ChunkPos(pos));
        }
        return chunks;
    }

    private static void lookup() {
        if (lookedUp) {
            return;
        }
        lookedUp = true;
        try {
            Class<?> api = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
            getApi = api.getMethod("get", net.minecraft.server.MinecraftServer.class);
            Class<?> protection = Class.forName("xaero.pac.common.server.claims.protection.api.IChunkProtectionAPI");
            getProtection = api.getMethod("getChunkProtection");
            hasAccess = protection.getMethod("hasChunkAccess", net.minecraft.world.entity.Entity.class, ResourceLocation.class, int.class, int.class);
            affected = protection.getMethod(
                    "onPosAffectedByAnotherPos",
                    ServerLevel.class,
                    ChunkPos.class,
                    ServerLevel.class,
                    ChunkPos.class,
                    boolean.class,
                    boolean.class,
                    boolean.class);
        } catch (ReflectiveOperationException e) {
            broken = true;
            PortalLinker.LOG.warn("Open Parties and Claims is loaded but its claim API did not match", e);
        }
    }
}
