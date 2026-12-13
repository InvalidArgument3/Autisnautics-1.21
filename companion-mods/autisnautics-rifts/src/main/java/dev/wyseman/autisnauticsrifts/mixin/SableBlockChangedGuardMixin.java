package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Guards against Sable's {@code UnsupportedOperationException: Cannot change blocks in nonexistent plot holder}
 * thrown from {@code ServerChunkCache.blockChanged} when Create contraptions (e.g. furnace minecart deployers)
 * trigger {@link ServerLevel#sendBlockUpdated} outside an active plot holder (#156), which previously caused
 * Neruina to suspend the ticking contraption entity.
 */
@Mixin(ServerLevel.class)
public class SableBlockChangedGuardMixin {
    @Redirect(
        method = "sendBlockUpdated",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache;blockChanged(Lnet/minecraft/core/BlockPos;)V"
        ),
        require = 0
    )
    private void autisnautics$guardSableBlockChanged(ServerChunkCache chunkCache, BlockPos pos) {
        try {
            chunkCache.blockChanged(pos);
        } catch (UnsupportedOperationException e) {
            String msg = e.getMessage();
            if (msg == null || !msg.contains("nonexistent plot holder")) {
                throw e;
            }
        }
    }
}
