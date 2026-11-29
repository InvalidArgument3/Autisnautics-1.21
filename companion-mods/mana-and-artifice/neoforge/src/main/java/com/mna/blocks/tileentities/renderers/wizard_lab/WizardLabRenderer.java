package com.mna.blocks.tileentities.renderers.wizard_lab;

import com.mna.blocks.tileentities.models.WizardLabModel;
import com.mna.blocks.tileentities.wizard_lab.WizardLabTile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.util.RenderUtil;

public class WizardLabRenderer<T extends WizardLabTile> extends GeoBlockRenderer<T> {
    public WizardLabRenderer(Context rendererDispatcherIn, WizardLabModel<T> model) {
        super(model);
    }

    public RenderType getRenderType(T animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entitySmoothCutout(texture);
    }

    public void renderRecursively(
        PoseStack stack,
        T animatable,
        GeoBone bone,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int packedLight,
        int packedOverlay,
        int colour
    ) {
        stack.pushPose();
        RenderUtil.translateMatrixToBone(stack, bone);
        RenderUtil.translateToPivotPoint(stack, bone);
        RenderUtil.rotateMatrixAroundBone(stack, bone);
        RenderUtil.scaleMatrixForBone(stack, bone);
        if (!bone.isHidden()) {
            stack.pushPose();
            stack.translate(-0.5, 0.0, -0.5);
            ((WizardLabModel)this.getGeoModel()).renderBoneAdditions(animatable, bone.getName(), stack, bufferSource, renderType, packedLight, packedOverlay);
            stack.popPose();
            bufferSource.getBuffer(renderType);
            RenderUtil.translateAwayFromPivotPoint(stack, bone);
            this.renderCubesOfBone(stack, bone, buffer, packedLight, packedOverlay, colour);
            this.renderChildBones(
                stack, animatable, bone, renderType, bufferSource, buffer, false, partialTick, packedLight, packedOverlay, colour
            );
        } else {
            RenderUtil.translateAwayFromPivotPoint(stack, bone);
        }

        stack.popPose();
    }
}
