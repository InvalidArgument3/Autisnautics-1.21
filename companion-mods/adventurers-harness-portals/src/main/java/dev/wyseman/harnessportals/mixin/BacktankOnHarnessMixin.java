package dev.wyseman.harnessportals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pulls the Backtank model forward onto the player's back/harness instead of
 * floating 4 pixels behind it (cancels BacktankOnHarness's +0.25F Z offset).
 */
@Mixin(targets = "com.kompot.createharness.client.BacktankOnHarness", remap = false)
public abstract class BacktankOnHarnessMixin {
    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
            shift = At.Shift.AFTER
        )
    )
    private static void harnessportals$attachToBack(
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        int light,
        LivingEntity entity,
        ItemStack harness,
        float partialTick,
        CallbackInfo ci
    ) {
        poseStack.translate(0.0F, -0.0625F, -0.25F);
    }
}
