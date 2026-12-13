package dev.wyseman.renderflushguard.mixin;

import net.minecraft.util.CubicSampler;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Accumulate sampled colors without allocating two temporary vectors per sample. */
@Mixin(CubicSampler.class)
public abstract class CubicSamplerMixin {
    @Shadow @Final private static double[] GAUSSIAN_SAMPLE_KERNEL;

    @Inject(method = "gaussianSampleVec3", at = @At("HEAD"), cancellable = true, remap = false)
    private static void renderflushguard$sample(Vec3 position, CubicSampler.Vec3Fetcher fetcher,
                                                 CallbackInfoReturnable<Vec3> result) {
        int x = Mth.floor(position.x()), y = Mth.floor(position.y()), z = Mth.floor(position.z());
        double fx = position.x() - x, fy = position.y() - y, fz = position.z() - z;
        double weightSum = 0.0, sumX = 0.0, sumY = 0.0, sumZ = 0.0;
        for (int i = 0; i < 6; i++) {
            double wx = Mth.lerp(fx, GAUSSIAN_SAMPLE_KERNEL[i + 1], GAUSSIAN_SAMPLE_KERNEL[i]);
            for (int j = 0; j < 6; j++) {
                double wy = Mth.lerp(fy, GAUSSIAN_SAMPLE_KERNEL[j + 1], GAUSSIAN_SAMPLE_KERNEL[j]);
                for (int k = 0; k < 6; k++) {
                    double wz = Mth.lerp(fz, GAUSSIAN_SAMPLE_KERNEL[k + 1], GAUSSIAN_SAMPLE_KERNEL[k]);
                    double weight = wx * wy * wz;
                    weightSum += weight;
                    Vec3 sample = fetcher.fetch(x - 2 + i, y - 2 + j, z - 2 + k);
                    sumX += sample.x() * weight;
                    sumY += sample.y() * weight;
                    sumZ += sample.z() * weight;
                }
            }
        }
        double scale = 1.0 / weightSum;
        result.setReturnValue(new Vec3(sumX * scale, sumY * scale, sumZ * scale));
    }
}
