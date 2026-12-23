package dev.wyseman.voxyviewguard.mixin;

import java.lang.reflect.Field;
import java.util.Collection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In Voxy 0.2.17, ChunkBoundRenderer.reset() clears chunk2idx but leaves
 * addQueue and remQueue populated. After a dimension change or Sable ship
 * reload, draining stale remQueue entries triggers 'Chunk not in map' warnings.
 *
 * Clearing addQueue and remQueue on reset() keeps all three collections in sync.
 */
@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.rendering.ChunkBoundRenderer", remap = false)
public abstract class ChunkBoundRendererMixin {
    @Unique
    private static Field voxyviewguard$addQueueField;
    @Unique
    private static Field voxyviewguard$remQueueField;
    @Unique
    private static boolean voxyviewguard$fieldsResolved;

    @Inject(method = "reset", at = @At("TAIL"))
    private void voxyviewguard$clearQueuesOnReset(CallbackInfo ci) {
        if (!voxyviewguard$fieldsResolved) {
            voxyviewguard$fieldsResolved = true;
            try {
                voxyviewguard$addQueueField = this.getClass().getDeclaredField("addQueue");
                voxyviewguard$addQueueField.setAccessible(true);
                voxyviewguard$remQueueField = this.getClass().getDeclaredField("remQueue");
                voxyviewguard$remQueueField.setAccessible(true);
            } catch (ReflectiveOperationException ignored) {
                voxyviewguard$addQueueField = null;
                voxyviewguard$remQueueField = null;
            }
        }
        voxyviewguard$clearQueue(voxyviewguard$addQueueField);
        voxyviewguard$clearQueue(voxyviewguard$remQueueField);
    }

    @Unique
    private void voxyviewguard$clearQueue(Field field) {
        if (field == null) {
            return;
        }
        try {
            Object queue = field.get(this);
            if (queue instanceof Collection<?> collection) {
                collection.clear();
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
