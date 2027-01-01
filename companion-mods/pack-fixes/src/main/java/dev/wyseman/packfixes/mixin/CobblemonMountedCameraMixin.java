package dev.wyseman.packfixes.mixin;

import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes inverted camera yaw/pitch on flying Cobblemon mounts (#419).
 *
 * Cobblemon's MountedCameraRenderer.setCameraRotations writes raw YXZ Euler angles
 * (euler.y * RAD_TO_DEG, euler.x * RAD_TO_DEG) into Camera.yRot and Camera.xRot,
 * whereas vanilla Camera.setRotation uses angleY = PI - yRot and angleX = -xRot.
 * This leaves Camera.getYRot() inverted and offset by 180 degrees while flying,
 * causing Xaero's Minimap (which reads mainCamera.getYRot()) to rotate backwards.
 */
@Pseudo
@Mixin(targets = "com.cobblemon.mod.common.client.render.camera.MountedCameraRenderer", remap = false)
abstract class CobblemonMountedCameraMixin {
    @Inject(method = "setCameraRotations", at = @At("TAIL"))
    private void packfixes$fixCameraEulerAngles(
        Quaternionf rot,
        Camera camera,
        @Coerce Object cameraDuck,
        CallbackInfo ci
    ) {
        CameraRotationAccessor accessor = (CameraRotationAccessor) camera;
        accessor.packfixes$setXRot(-camera.getXRot());
        accessor.packfixes$setYRot(Mth.wrapDegrees(180.0f - camera.getYRot()));
    }
}
