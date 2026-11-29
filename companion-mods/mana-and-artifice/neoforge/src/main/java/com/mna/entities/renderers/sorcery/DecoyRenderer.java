package com.mna.entities.renderers.sorcery;

import com.mna.entities.sorcery.EntityDecoy;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public class DecoyRenderer extends LivingEntityRenderer<EntityDecoy, PlayerModel<EntityDecoy>> {
    private static final ResourceLocation DEFAULT = ResourceLocation.parse("");
    private PlayerModel<EntityDecoy> slim = null;
    private PlayerModel<EntityDecoy> normal = null;

    public DecoyRenderer(Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.normal = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    public void render(EntityDecoy pEntity, float pEntityYaw, float pPartialTicks, PoseStack pPoseStack, MultiBufferSource pBuffer, int pPackedLight) {
        Player owner = pEntity.getPlayer();
        this.model = this.normal;
        if (owner instanceof AbstractClientPlayer acp) {
            if (acp.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM) {
                this.model = this.slim;
            }
        }

        super.render(pEntity, pEntityYaw, pPartialTicks, pPoseStack, pBuffer, pPackedLight);
    }

    public ResourceLocation getTextureLocation(EntityDecoy entity) {
        return entity.getPlayer() != null && entity.getPlayer() instanceof AbstractClientPlayer player ? player.getSkin().texture() : DEFAULT;
    }

    protected boolean shouldShowName(EntityDecoy entity) {
        return true;
    }

    protected void renderNameTag(EntityDecoy entityIn, Component displayNameIn, PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn, float partialTick) {
        if (entityIn.getPlayer() != null) {
            super.renderNameTag(entityIn, entityIn.getPlayer().getDisplayName(), matrixStackIn, bufferIn, packedLightIn, partialTick);
        }
    }
}
