package dev.wyseman.harnessportals.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Upstream ArmRenderer.Frame.of anchors the neck at a fixed 1.5 m (crouch
 * 1.175 m) above the feet, assuming a 1.8 m player. For scaled wearers
 * (NeoOrigins small/large origins, #158) the arms therefore float above or
 * sink into the body. Pull the neck anchor toward the feet by the wearer's
 * render scale so the whole arm frame tracks the actual body height.
 * Frame is a package-private record in the upstream client package; reached
 * purely reflectively to avoid remap/access issues.
 */
@Mixin(targets = "com.kompot.adventurersharness.client.ArmRenderer$Frame", remap = false)
public abstract class ArmFrameScaleMixin {

    @Inject(method = "of", at = @At("RETURN"), remap = false)
    private static void harnessPortals$scaleNeck(Player player, float partialTick, CallbackInfoReturnable<Object> cir) {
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
}
