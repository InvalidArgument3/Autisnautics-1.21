package dev.wyseman.iewiresyncfix.mixin;

import blusunrize.immersiveengineering.common.wires.WireSyncManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Immersive Portals replaces {@code PlayerChunkSender.markChunkPendingToSend}
 * (where NeoForge fires {@code ChunkWatchEvent.Watch}) with a no-op and sends
 * chunks itself, firing only {@code ChunkWatchEvent.Sent}. Immersive
 * Engineering syncs saved wires to clients from {@code Watch}, so wires loaded
 * from disk never reach the client. Wires placed in-session still work: they
 * go out through the connection-added path, not the chunk-watch path.
 *
 * <p>Replay IE's own Watch handler once IP has sent the chunk. IE's client
 * packet carries no dimension and is applied to the player's current level,
 * so only chunks in the player's own dimension are synced; chunks seen
 * through a portal in another dimension are skipped.
 */
@Mixin(targets = "qouteall.imm_ptl.core.chunk_loading.PlayerChunkLoading", remap = false)
public abstract class PlayerChunkLoadingMixin {
    @Inject(method = "sendChunkPacket", at = @At("TAIL"), remap = false)
    private static void iewiresyncfix$replayWatch(ServerGamePacketListenerImpl listener, ServerLevel level,
                                                  LevelChunk chunk, CallbackInfo ci) {
        ServerPlayer player = listener.getPlayer();
        if (player.level() != level) {
            return;
        }
        WireSyncManager.onChunkWatch(new ChunkWatchEvent.Watch(player, chunk, level));
    }
}
