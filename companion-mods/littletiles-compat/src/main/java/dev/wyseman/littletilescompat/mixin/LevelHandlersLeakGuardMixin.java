package dev.wyseman.littletilescompat.mixin;

import dev.wyseman.littletilescompat.client.LittleClientLeakGuard;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import team.creative.littletiles.common.level.handler.LevelHandler;
import team.creative.littletiles.common.level.handler.LevelHandlers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mixin(value = LevelHandlers.class, remap = false)
public abstract class LevelHandlersLeakGuardMixin<T extends LevelHandler> {

    @Shadow
    private HashMap<Level, T> handlers;

    @Shadow
    protected abstract void unloadHandler(T handler);

    @Unique
    private long ltc$lastPruneMs = 0L;

    @Inject(method = "get", at = @At("HEAD"))
    private void ltc$pruneStaleClientLevels(Level level, CallbackInfoReturnable<T> cir) {
        if (level == null || !level.isClientSide || this.handlers == null || this.handlers.size() <= 1) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.ltc$lastPruneMs < 5_000L) {
            return;
        }
        this.ltc$lastPruneMs = now;

        Set<Level> active = LittleClientLeakGuard.getActiveClientLevels(level);
        List<Map.Entry<Level, T>> stale = null;
        for (Map.Entry<Level, T> entry : this.handlers.entrySet()) {
            Level key = entry.getKey();
            if (key != null && key.isClientSide && !active.contains(key)) {
                if (stale == null) {
                    stale = new ArrayList<>();
                }
                stale.add(entry);
            }
        }
        if (stale == null) {
            return;
        }
        for (Map.Entry<Level, T> entry : stale) {
            this.handlers.remove(entry.getKey());
            try {
                this.unloadHandler(entry.getValue());
            } catch (Throwable t) {
                LittleClientLeakGuard.LOGGER.warn("[LittleTilesCompat] Error unloading stale client LevelHandler: {}", t.toString());
            }
        }
        LittleClientLeakGuard.LOGGER.info(
                "[LittleTilesCompat] Pruned {} stale client LevelHandler(s) from {} (remaining={})",
                stale.size(),
                this.getClass().getSimpleName(),
                this.handlers.size()
        );
    }
}
