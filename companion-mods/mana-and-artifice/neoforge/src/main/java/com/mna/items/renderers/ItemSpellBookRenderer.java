package com.mna.items.renderers;

import com.mna.items.renderers.books.ItemBookRenderer;
import com.mna.tools.render.WorldRenderUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class ItemSpellBookRenderer extends ItemBookRenderer {
    private boolean renderBookInFirstPerson = true;

    public ItemSpellBookRenderer(
        BlockEntityRenderDispatcher berd, EntityModelSet ems, ResourceLocation openModel, ResourceLocation closedModel, boolean renderBookInFirstPerson
    ) {
        super(berd, ems, openModel, closedModel);
        this.renderBookInFirstPerson = renderBookInFirstPerson;
    }

    @Override
    public void renderByItem(
        ItemStack stack, ItemDisplayContext itemDisplayContext, PoseStack matrixStack, MultiBufferSource buffer, int combinedLight, int combinedOverlay
    ) {
        if (itemDisplayContext != ItemDisplayContext.THIRD_PERSON_LEFT_HAND && itemDisplayContext != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            if (itemDisplayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
                if (!this.renderBookInFirstPerson) {
                    this.renderArm(matrixStack, buffer, combinedLight, HumanoidArm.RIGHT);
                }

                WorldRenderUtils.spawnFirstPersonParticlesForStack(stack, HumanoidArm.RIGHT);
                if (!this.renderBookInFirstPerson) {
                    return;
                }
            } else if (itemDisplayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
                if (!this.renderBookInFirstPerson) {
                    this.renderArm(matrixStack, buffer, combinedLight, HumanoidArm.LEFT);
                }

                WorldRenderUtils.spawnFirstPersonParticlesForStack(stack, HumanoidArm.LEFT);
                if (!this.renderBookInFirstPerson) {
                    return;
                }
            }
        } else if (!this.renderBookInFirstPerson) {
            return;
        }

        super.renderByItem(stack, itemDisplayContext, matrixStack, buffer, combinedLight, combinedOverlay);
    }

    private void renderArm(PoseStack matrixStackIn, MultiBufferSource bufferIn, int combinedLightIn, HumanoidArm side) {
        Minecraft mc = Minecraft.getInstance();
        RenderSystem.setShaderTexture(0, mc.player.getSkin().texture());
        PlayerRenderer playerrenderer = (PlayerRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);
        matrixStackIn.pushPose();
        if (side == HumanoidArm.RIGHT) {
            matrixStackIn.translate(0.75, -0.25, 0.0);
            matrixStackIn.mulPose(Axis.YP.rotationDegrees(95.0F));
            matrixStackIn.mulPose(Axis.ZP.rotationDegrees(-30.0F));
            playerrenderer.renderRightHand(matrixStackIn, bufferIn, combinedLightIn, mc.player);
        } else {
            matrixStackIn.translate(0.25, -0.25, 0.0);
            matrixStackIn.mulPose(Axis.YP.rotationDegrees(260.0F));
            matrixStackIn.mulPose(Axis.ZP.rotationDegrees(30.0F));
            playerrenderer.renderLeftHand(matrixStackIn, bufferIn, combinedLightIn, mc.player);
        }

        matrixStackIn.popPose();
    }
}
