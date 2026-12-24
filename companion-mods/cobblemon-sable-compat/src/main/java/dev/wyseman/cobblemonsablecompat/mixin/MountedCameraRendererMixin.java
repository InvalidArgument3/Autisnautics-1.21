package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.client.render.camera.MountedCameraRenderer;
import com.cobblemon.mod.common.duck.CameraDuck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes Xaero's Minimap (and anything else reading Camera.getYRot()) being 180 degrees flipped
 * and yaw-inverted while riding a mounted Cobblemon (issue #446).
 *
 * Cobblemon's MountedCameraRenderer.setCameraRotations computes Euler angles in YXZ order from
 * the camera quaternion and calls duck.cobblemon$setYRot(euler.y * RAD_TO_DEG), omitting the
 * 180 - angle conversion used by vanilla Camera.setRotation and Cobblemon's own entity.setYRot.
 */
@Mixin(value = MountedCameraRenderer.class, remap = false)
public abstract class MountedCameraRendererMixin {

    @Redirect(
        method = "setCameraRotations",
        at = @At(
            value = "INVOKE",
            target = "Lcom/cobblemon/mod/common/duck/CameraDuck;cobblemon$setYRot(F)V"
        )
    )
    private void cobblemonSable$fixCameraYRot(CameraDuck duck, float wrongYawDeg) {
        duck.cobblemon$setYRot(180.0f - wrongYawDeg);
    }
}
