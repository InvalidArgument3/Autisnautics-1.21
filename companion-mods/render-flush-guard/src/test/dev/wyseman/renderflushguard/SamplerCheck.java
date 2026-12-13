package dev.wyseman.renderflushguard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Compares the mixin handler with the shipped vanilla implementation. */
public final class SamplerCheck {
    public static void main(String[] args) throws Exception {
        Class<?> mixin = Class.forName("dev.wyseman.renderflushguard.mixin.CubicSamplerMixin");
        Field kernel = mixin.getDeclaredField("GAUSSIAN_SAMPLE_KERNEL");
        kernel.setAccessible(true);
        kernel.set(null, new double[] {0, 1, 4, 6, 4, 1, 0});
        Method sample = mixin.getDeclaredMethod("renderflushguard$sample", Vec3.class,
            CubicSampler.Vec3Fetcher.class, CallbackInfoReturnable.class);
        sample.setAccessible(true);
        Random random = new Random(726193);
        CubicSampler.Vec3Fetcher fetch = (x, y, z) -> new Vec3(
            Math.sin(x * .3 + y * .7), Math.cos(y * .1 + z * .6), Math.sin(z * .9 + x * .2));
        for (int i = 0; i < 10_000; i++) {
            Vec3 position = new Vec3(random.nextDouble() * 2000 - 1000,
                random.nextDouble() * 2000 - 1000, random.nextDouble() * 2000 - 1000);
            Vec3 expected = CubicSampler.gaussianSampleVec3(position, fetch);
            CallbackInfoReturnable<Vec3> callback = new CallbackInfoReturnable<>("test", true);
            sample.invoke(null, position, fetch, callback);
            Vec3 actual = callback.getReturnValue();
            if (Double.doubleToLongBits(expected.x) != Double.doubleToLongBits(actual.x)
                || Double.doubleToLongBits(expected.y) != Double.doubleToLongBits(actual.y)
                || Double.doubleToLongBits(expected.z) != Double.doubleToLongBits(actual.z)) {
                throw new AssertionError("Mismatch at " + position + ": " + expected + " != " + actual);
            }
        }
        System.out.println("10,000 exact sampler comparisons passed");
    }
}
