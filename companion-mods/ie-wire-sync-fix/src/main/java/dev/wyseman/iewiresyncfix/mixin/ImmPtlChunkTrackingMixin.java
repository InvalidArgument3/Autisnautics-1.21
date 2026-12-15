package dev.wyseman.iewiresyncfix.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * IE remembers, per player UUID, which chunks it already sent wires for, and
 * drops entries from {@code ChunkWatchEvent.UnWatch}. IP's
 * {@code forceRemovePlayer} (disconnect, respawn) forgets the player's chunks
 * without firing UnWatch, so the stale entries would make IE skip every wire
 * for the same UUID until the JVM exits (relog in one session, respawn).
 */
@Mixin(targets = "qouteall.imm_ptl.core.chunk_loading.ImmPtlChunkTracking", remap = false)
public abstract class ImmPtlChunkTrackingMixin {
    @Inject(method = "forceRemovePlayer", at = @At("HEAD"), remap = false)
    private static void iewiresyncfix$forgetWatched(ServerPlayer oldPlayer, CallbackInfo ci) {
        WireSyncManagerAccessor.iewiresyncfix$watched().removeAll(oldPlayer.getUUID());
    }
}
