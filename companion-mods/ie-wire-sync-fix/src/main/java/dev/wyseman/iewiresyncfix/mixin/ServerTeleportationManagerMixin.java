package dev.wyseman.iewiresyncfix.mixin;

import dev.wyseman.iewiresyncfix.WireReplay;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Chunks seen through a portal are already on the client when the player walks into that dimension, so
 * Immersive Portals does not send them again and {@link PlayerChunkLoadingMixin} never runs for them.
 * Replay the wire sync for those chunks once the player has arrived.
 */
@Mixin(targets = "qouteall.imm_ptl.core.teleportation.ServerTeleportationManager", remap = false)
public class ServerTeleportationManagerMixin {
    @Inject(method = "changePlayerDimension", at = @At("TAIL"), remap = false)
    private void iewiresyncfix$replayLoadedChunks(ServerPlayer player, ServerLevel fromWorld, ServerLevel toWorld,
                                                  Vec3 newEyePos, CallbackInfo ci) {
        var chunks = ImmPtlChunkTrackingAccessor.iewiresyncfix$records().get(toWorld.dimension());
        if (chunks == null) return;
        for (var entry : chunks.long2ObjectEntrySet()) {
            var record = entry.getValue().get(player);
            if (record == null || !record.isLoadedToPlayer) continue;
            long pos = entry.getLongKey();
            LevelChunk chunk = toWorld.getChunkSource().getChunkNow(ChunkPos.getX(pos), ChunkPos.getZ(pos));
            // IE sends on the next server tick, after the client has switched dimension.
            if (chunk != null) WireReplay.send(player, toWorld, chunk);
        }
    }
}
