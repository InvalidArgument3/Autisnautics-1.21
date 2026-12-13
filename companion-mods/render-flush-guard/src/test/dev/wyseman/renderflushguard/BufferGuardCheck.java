package dev.wyseman.renderflushguard;

import java.lang.reflect.Method;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Exercise both hooks without launching the client or opening an OpenGL context. */
public final class BufferGuardCheck {
    public static void main(String[] args) throws Exception {
        Class<?> type = Class.forName("dev.wyseman.renderflushguard.mixin.SegmentedBufferBuilderMixin");
        Object guard = type.getConstructor().newInstance();
        Class<?> source = Class.forName("dev.wyseman.renderflushguard.mixin.FullyBufferedMultiBufferSourceMixin");
        Method limit = source.getDeclaredMethod("renderflushguard$limitIdleTime", CallbackInfoReturnable.class);
        Method mark = type.getDeclaredMethod("renderflushguard$markDrawn",
            RenderType.class, CallbackInfoReturnable.class);
        Method skip = type.getDeclaredMethod("renderflushguard$skipEmptyClear", int.class, CallbackInfo.class);
        limit.setAccessible(true);
        mark.setAccessible(true);
        skip.setAccessible(true);
        CallbackInfoReturnable<Integer> timeout = new CallbackInfoReturnable<>("getTargetClearTime", true);
        limit.invoke(source.getConstructor().newInstance(), timeout);
        if (!timeout.isCancelled() || timeout.getReturnValueI() != 1000) {
            throw new AssertionError("Expected Iris's one-second idle budget");
        }
        for (int draws : new int[] {0, 1, 0, 2, 1, 0}) {
            for (int i = 0; i < draws; i++) mark.invoke(guard, null, null);
            CallbackInfo ci = new CallbackInfo("clearBuffers", true);
            skip.invoke(guard, timeout.getReturnValueI(), ci);
            if (ci.isCancelled() != (draws == 0)) throw new AssertionError("Draw count " + draws);
        }
        System.out.println("BufferGuardCheck passed");
    }
}
