package dev.wyseman.iewiresyncfix;

import blusunrize.immersiveengineering.api.ApiUtils;
import blusunrize.immersiveengineering.common.wires.WireSyncManager;
import dev.wyseman.iewiresyncfix.mixin.WireSyncManagerAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;

public final class WireReplay {
    private WireReplay() {
    }

    /**
     * Has IE send the wires of a chunk the player holds. IE skips a chunk position already in its per-player
     * set, and that set ignores dimension. Immersive Portals keeps other dimensions' chunks watched, so a
     * chunk with the same coordinates elsewhere would be skipped. The position is cleared first; the client
     * ignores a connection it already has.
     */
    public static void send(ServerPlayer player, ServerLevel level, LevelChunk chunk) {
        // Queued just ahead of the task IE queues below, so nothing can re-add the position in between.
        ApiUtils.addFutureServerTask(level,
                () -> WireSyncManagerAccessor.iewiresyncfix$watched().remove(player.getUUID(), chunk.getPos()), true);
        WireSyncManager.onChunkWatch(new ChunkWatchEvent.Watch(player, chunk, level));
    }
}
