package dev.wyseman.renderflushguard;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Runs the real shipped More Red {@code ColorHandlers} (on the classpath, not a copy)
 * with a null level, shows it throws unpatched, and checks that the mixin handler
 * and {@link TintGuard} answer what the handler itself would for a wire with no power.
 * No game launch and no OpenGL context are needed.
 */
public final class TintGuardCheck {
    public static void main(String[] args) throws Exception {
        Class<?> handlers = Class.forName("commoble.morered.client.ColorHandlers");
        Method real = handlers.getMethod("getRedAlloyWireBlockTint",
            BlockState.class, BlockAndTintGetter.class, BlockPos.class, int.class);

        // The constants the fallback mirrors must still be More Red's.
        expect(handlers.getField("NO_TINT").getInt(null), TintGuard.NO_TINT, "NO_TINT drifted from More Red");
        expect(handlers.getField("UNLIT").getInt(null), TintGuard.UNLIT, "UNLIT drifted from More Red");

        // 1. Unpatched behaviour of the real handler: NPE "world is null" for any index that reads the level.
        for (int index = 1; index <= TintGuard.MAX_WIRE_TINT_INDEX; index++) {
            Throwable thrown = invokeExpectingThrow(real, index);
            if (!(thrown instanceof NullPointerException) || !String.valueOf(thrown.getMessage()).contains("\"world\" is null")) {
                throw new AssertionError("index " + index + ": expected the world-is-null NPE, got " + thrown);
            }
        }
        // Indices that return before touching the level already agree with the fallback.
        for (int index : new int[] {-5, -1, 0, 19, 20, 1000}) {
            int unpatched = (Integer) real.invoke(null, null, null, null, index);
            expect(unpatched, TintGuard.redAlloyWireTintWithoutLevel(index), "fallback differs from the handler at index " + index);
        }

        // 2. The mixin's injected handler: null level or null pos is answered and cancels the original.
        Class<?> mixin = Class.forName("dev.wyseman.renderflushguard.mixin.RedAlloyWireTintMixin");
        Method hook = mixin.getDeclaredMethod("renderflushguard$nullLevel",
            BlockState.class, BlockAndTintGetter.class, BlockPos.class, int.class, CallbackInfoReturnable.class);
        hook.setAccessible(true);
        BlockAndTintGetter level = (BlockAndTintGetter) Proxy.newProxyInstance(
            TintGuardCheck.class.getClassLoader(), new Class<?>[] {BlockAndTintGetter.class},
            (proxy, method, a) -> { throw new AssertionError("handler must not touch a real level: " + method); });
        BlockPos pos = new BlockPos(1, 2, 3);
        for (int index = -2; index <= 20; index++) {
            CallbackInfoReturnable<Integer> noLevel = new CallbackInfoReturnable<>("getRedAlloyWireBlockTint", true);
            hook.invoke(null, null, null, pos, index, noLevel);
            requireCancelled(noLevel, TintGuard.redAlloyWireTintWithoutLevel(index), "null level, index " + index);
            CallbackInfoReturnable<Integer> noPos = new CallbackInfoReturnable<>("getRedAlloyWireBlockTint", true);
            hook.invoke(null, null, level, null, index, noPos);
            requireCancelled(noPos, TintGuard.redAlloyWireTintWithoutLevel(index), "null pos, index " + index);
            // A real level and position must reach the original method untouched.
            CallbackInfoReturnable<Integer> normal = new CallbackInfoReturnable<>("getRedAlloyWireBlockTint", true);
            hook.invoke(null, null, level, pos, index, normal);
            if (normal.isCancelled()) throw new AssertionError("hook cancelled a call that had a level, index " + index);
        }
        // The fallback is the colour of a wire with zero power for every tint index the wire model uses.
        for (int index = 0; index <= TintGuard.MAX_WIRE_TINT_INDEX; index++) {
            expect(TintGuard.redAlloyWireTintWithoutLevel(index), (int) net.minecraft.util.Mth.lerp(0.0, 86.0, 255.0) << 16,
                "zero-power colour at index " + index);
        }

        // 3. The hologram guard: -1 (no tint), reported once per block.
        TintGuard.resetReported();
        RuntimeException boom = new NullPointerException("world is null");
        expect(TintGuard.recoverFromTintFailure("block.morered.red_alloy_wire", 3, boom), -1, "recover result");
        expect(TintGuard.recoverFromTintFailure("block.morered.red_alloy_wire", 4, boom), -1, "recover result, repeat");
        expect(TintGuard.recoverFromTintFailure("block.other.thing", 0, boom), -1, "recover result, second block");
        expect(TintGuard.reportedCount(), 2, "one report per block id");

        System.out.println("TintGuardCheck passed");
    }

    private static Throwable invokeExpectingThrow(Method real, int index) throws Exception {
        try {
            real.invoke(null, null, null, null, index);
        } catch (InvocationTargetException e) {
            return e.getCause();
        }
        throw new AssertionError("index " + index + ": real handler did not throw with a null level");
    }

    private static void requireCancelled(CallbackInfoReturnable<Integer> cir, int expected, String what) {
        if (!cir.isCancelled() || cir.getReturnValue() != expected) {
            throw new AssertionError(what + ": cancelled=" + cir.isCancelled() + " value=" + cir.getReturnValue()
                + " expected " + expected);
        }
    }

    private static void expect(int actual, int expected, String what) {
        if (actual != expected) throw new AssertionError(what + ": " + actual + " != " + expected);
    }
}
