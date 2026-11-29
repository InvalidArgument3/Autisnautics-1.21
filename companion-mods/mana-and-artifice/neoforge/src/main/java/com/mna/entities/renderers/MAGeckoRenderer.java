package com.mna.entities.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.util.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public abstract class MAGeckoRenderer<T extends LivingEntity & GeoAnimatable> extends GeoEntityRenderer<T> {
    protected boolean invisible;
    protected boolean hasEmissivePass = false;
    protected boolean emissivePass = false;

    protected MAGeckoRenderer(Context context, GeoModel<T> modelProvider) {
        super(context, modelProvider);
    }

    public MAGeckoRenderer<T> enableEmissive() {
        this.hasEmissivePass = true;
        return this;
    }

    public void render(T entity, float entityYaw, float partialTicks, PoseStack stack, MultiBufferSource bufferIn, int packedLightIn) {
        try {
            float curScale = entity.getPersistentData().getFloat("mna_entity_scale");
            float prevScale = entity.getPersistentData().getFloat("mna_entity_scale_prev");
            float scale = curScale + (curScale - prevScale) * partialTicks;
            if (!entity.isAddedToLevel()) {
                scale = 1.0F;
            }

            stack.pushPose();
            stack.scale(scale, scale, scale);
        } catch (Exception e) {
            e.printStackTrace();
        }

        this.invisible = entity.isInvisible();
        super.render(entity, entityYaw, partialTicks, stack, bufferIn, packedLightIn);

        try {
            stack.popPose();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void defaultRender(
        PoseStack poseStack,
        T animatable,
        MultiBufferSource bufferSource,
        RenderType renderType,
        VertexConsumer buffer,
        float yaw,
        float partialTick,
        int packedLight
    ) {
        Color renderColor = this.getRenderColor(animatable, partialTick, packedLight);
        float red = renderColor.getRedFloat();
        float green = renderColor.getGreenFloat();
        float blue = renderColor.getBlueFloat();
        float alpha = renderColor.getAlphaFloat();
        int packedOverlay = this.getPackedOverlay(animatable, 0.0F, partialTick);
        BakedGeoModel model = this.getGeoModel().getBakedModel(this.getGeoModel().getModelResource(animatable));
        int colour = renderColor.argbInt();
        this.renderPass(
            poseStack, animatable, bufferSource, renderType, buffer, yaw, partialTick, packedLight, false, model, colour, packedOverlay
        );
        if (this.hasEmissivePass) {
            this.renderPass(
                poseStack, animatable, bufferSource, renderType, buffer, yaw, partialTick, packedLight, true, model, colour, packedOverlay
            );
        }
    }

    private void renderPass(
        PoseStack poseStack,
        T animatable,
        MultiBufferSource bufferSource,
        RenderType renderType,
        VertexConsumer buffer,
        float yaw,
        float partialTick,
        int packedLight,
        boolean emissive,
        BakedGeoModel model,
        int colour,
        int packedOverlay
    ) {
        this.emissivePass = emissive;
        if (renderType == null) {
            renderType = this.getRenderType(animatable, this.getTextureLocation(animatable), bufferSource, partialTick);
        }

        if (buffer == null) {
            buffer = bufferSource.getBuffer(renderType);
        }

        poseStack.pushPose();
        this.preRender(poseStack, animatable, model, bufferSource, buffer, false, partialTick, packedLight, packedOverlay, colour);
        if (this.firePreRenderEvent(poseStack, model, bufferSource, partialTick, packedLight)) {
            this.preApplyRenderLayers(poseStack, animatable, model, renderType, bufferSource, buffer, packedLight, packedLight, packedOverlay);
            this.actuallyRender(
                poseStack, animatable, model, renderType, bufferSource, buffer, false, partialTick, packedLight, packedOverlay, colour
            );
            this.applyRenderLayers(poseStack, animatable, model, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
            this.postRender(poseStack, animatable, model, bufferSource, buffer, false, partialTick, packedLight, packedOverlay, colour);
            this.firePostRenderEvent(poseStack, model, bufferSource, partialTick, packedLight);
        }

        poseStack.popPose();
        this.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, colour);
    }

    public RenderType getRenderType(T animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        return this.emissivePass ? RenderType.eyes(texture) : RenderType.entityCutout(texture);
    }
}
