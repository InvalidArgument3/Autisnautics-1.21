package dev.wyseman.harnessportals.mixin;

import dev.wyseman.harnessportals.client.ArmScaleState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Scales ArmRenderer.Frame between canonical 1.0x body-local coordinates and
 * world-space coordinates for scaled wearers (e.g. NeoOrigins Angel/Miniature,
 * Bite-Sized, Dwarfism, Gigantism):
 * - Frame.of: pulls the fallback neck anchor toward feet by player.getScale()
 *   so first-person / uncaptured BodyPose frames track actual body height.
 * - Frame.at (and therefore Frame.toWorld): scales local (x, y, z) offsets from
 *   neck by activeScale so mounts (including Z = 0.24), folded poses, ready
 *   poses, and body-clearance offsets sit flush on the scaled character.
 * - Frame.toLocal: divides world-space deltas by activeScale (exact inverse of
 *   toWorld) so Body.BOXES, Body.extra, and remembered local poses all operate
 *   consistently in canonical 1.0x body space.
 */
@Mixin(targets = "com.kompot.adventurersharness.client.ArmRenderer$Frame", remap = false)
public abstract class ArmFrameScaleMixin {

    @Inject(method = "of", at = @At("RETURN"), cancellable = true, remap = false)
    private static void harnessPortals$scaleNeck(Player player, float partialTick, CallbackInfoReturnable<Object> cir) {
        if (player == null) {
            return;
        }
        float scale = player.getScale();
        if (scale == 1.0F) {
            return;
        }
        Object frame = cir.getReturnValue();
        if (frame == null) {
            return;
        }
        try {
            java.lang.reflect.Method neckM = frame.getClass().getMethod("neck");
            java.lang.reflect.Method rightM = frame.getClass().getMethod("right");
            java.lang.reflect.Method downM = frame.getClass().getMethod("down");
            java.lang.reflect.Method backM = frame.getClass().getMethod("back");
            java.lang.reflect.Method forwardM = frame.getClass().getMethod("forward");
            Vec3 neck = (Vec3) neckM.invoke(frame);
            Vec3 feet = player.getPosition(partialTick);
            Vec3 scaledNeck = feet.add(neck.subtract(feet).scale(scale));
            java.lang.reflect.Constructor<?> ctor = frame.getClass().getDeclaredConstructor(
                    Vec3.class, Vec3.class, Vec3.class, Vec3.class, Vec3.class);
            ctor.setAccessible(true);
            cir.setReturnValue(ctor.newInstance(scaledNeck,
                    rightM.invoke(frame), downM.invoke(frame), backM.invoke(frame), forwardM.invoke(frame)));
        } catch (Throwable ignored) {
            // Keep the upstream frame rather than breaking arm rendering.
        }
    }

    @ModifyVariable(method = "at", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private double harnessPortals$scaleAtX(double x) {
        return ArmScaleState.scale(x);
    }

    @ModifyVariable(method = "at", at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false)
    private double harnessPortals$scaleAtY(double y) {
        return ArmScaleState.scale(y);
    }

    @ModifyVariable(method = "at", at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false)
    private double harnessPortals$scaleAtZ(double z) {
        return ArmScaleState.scale(z);
    }

    @Inject(method = "toLocal", at = @At("RETURN"), cancellable = true, remap = false)
    private void harnessPortals$unscaleToLocal(Vec3 world, CallbackInfoReturnable<Vec3> cir) {
        if (!ArmScaleState.isScaled()) {
            return;
        }
        Vec3 local = cir.getReturnValue();
        if (local != null) {
            cir.setReturnValue(local.scale(1.0D / ArmScaleState.activeScale));
        }
    }
}
