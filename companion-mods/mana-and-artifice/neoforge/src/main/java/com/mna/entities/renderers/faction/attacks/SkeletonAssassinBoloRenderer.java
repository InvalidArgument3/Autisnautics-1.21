package com.mna.entities.renderers.faction.attacks;

import com.mna.entities.models.projectile.EntitySkeletonAssassinBoloModel;
import com.mna.entities.projectile.SkeletonAssassinBolo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SkeletonAssassinBoloRenderer extends GeoEntityRenderer<SkeletonAssassinBolo> {
    public SkeletonAssassinBoloRenderer(Context context) {
        super(context, new EntitySkeletonAssassinBoloModel());
    }

    public void render(SkeletonAssassinBolo entity, float entityYaw, float partialTicks, PoseStack stack, MultiBufferSource bufferIn, int packedLightIn) {
        float ticks = (entity.tickCount + partialTicks) * 50.0F;
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 90.0F));
        stack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));
        if (!entity.isInGround()) {
            stack.mulPose(Axis.YP.rotationDegrees(ticks));
        }

        super.render(entity, entityYaw, partialTicks, stack, bufferIn, packedLightIn);
        stack.popPose();
    }
}
