package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.client.render.camera.MountedCameraRenderer;
import com.cobblemon.mod.common.duck.CameraDuck;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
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

    // Let vanilla use the passenger's interpolated eyes and look direction. The
    // driver keeps Cobblemon's flight rotation and model-specific offsets.
    private static boolean cobblemonSable$isPassenger(Entity rider) {
        return rider != null && rider.getVehicle() instanceof PokemonEntity mount
            && mount.getPassengers().size() > 1 && mount.getFirstPassenger() != rider;
    }

    @Inject(method="getCameraPosition", at=@At("HEAD"), cancellable=true, require=1)
    private void cobblemonSable$passengerEyes(Camera camera, Entity rider, Entity vehicle,
            boolean reverse, double eyeHeight, double previous, CallbackInfoReturnable<Vec3> result) {
        if (cobblemonSable$isPassenger(rider)) result.setReturnValue(null);
    }

    @Inject(method="setRotation", at=@At("HEAD"), cancellable=true, require=1)
    private void cobblemonSable$passengerLook(Camera camera, CallbackInfoReturnable<Boolean> result) {
        if (cobblemonSable$isPassenger(camera.getEntity())) result.setReturnValue(false);
    }
}
