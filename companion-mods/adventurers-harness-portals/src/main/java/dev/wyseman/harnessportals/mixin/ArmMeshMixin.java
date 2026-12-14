package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.client.ArmMesh;
import dev.wyseman.harnessportals.client.ArmScaleState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Uniformly scales every box emitted during ArmRenderer.drawHead around
 * ArmScaleState.headOrigin so claw housing, lens, prongs, tips, and grip pads
 * match the wearer's entity scale without needing individual constant patches.
 */
@Mixin(value = ArmMesh.class, remap = false)
public abstract class ArmMeshMixin {

    private static final String BOX_FULL =
            "box(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;DDDLcom/kompot/adventurersharness/client/ArmMesh$Uv;Lcom/kompot/adventurersharness/client/ArmMesh$Uv;Lcom/kompot/adventurersharness/client/ArmMesh$Uv;IIF)V";

    @ModifyVariable(method = BOX_FULL, at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private Vec3 harnessPortals$scaleHeadBoxCenter(Vec3 center) {
        Vec3 origin = ArmScaleState.headOrigin;
        if (origin == null || !ArmScaleState.isScaled() || center == null) {
            return center;
        }
        return origin.add(center.subtract(origin).scale(ArmScaleState.activeScale));
    }

    @ModifyVariable(method = BOX_FULL, at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private double harnessPortals$scaleHeadBoxHalfU(double hu) {
        return ArmScaleState.headOrigin == null ? hu : ArmScaleState.scale(hu);
    }

    @ModifyVariable(method = BOX_FULL, at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false)
    private double harnessPortals$scaleHeadBoxHalfV(double hv) {
        return ArmScaleState.headOrigin == null ? hv : ArmScaleState.scale(hv);
    }

    @ModifyVariable(method = BOX_FULL, at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false)
    private double harnessPortals$scaleHeadBoxHalfW(double hw) {
        return ArmScaleState.headOrigin == null ? hw : ArmScaleState.scale(hw);
    }
}
