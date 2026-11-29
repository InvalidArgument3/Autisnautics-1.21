package com.mna.entities.renderers.sorcery;

import com.mna.ManaAndArtifice;
import com.mna.api.tools.RLoc;
import com.mna.entities.summon.Simulacrum;
import com.mna.tools.render.WorldRenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class SimulacrumRenderer extends LivingEntityRenderer<Simulacrum, PlayerModel<Simulacrum>> {
    private static final ResourceLocation DEFAULT = RLoc.create("textures/entity/simulacrum.png");
    private PlayerModel<Simulacrum> slim = null;
    private PlayerModel<Simulacrum> normal = null;
    private int pass = 0;

    public SimulacrumRenderer(Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.normal = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    public void render(Simulacrum pEntity, float pEntityYaw, float pPartialTicks, PoseStack pPoseStack, MultiBufferSource pBuffer, int pPackedLight) {
        Player owner = pEntity.getOwner();
        this.model = this.normal;
        if (owner instanceof AbstractClientPlayer acp) {
            if (acp.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM) {
                this.model = this.slim;
            }
        }

        if (owner instanceof AbstractClientPlayer acp) {
            this.setModelProperties(acp);
        }

        this.pass = 0;
        pPoseStack.pushPose();
        super.render(pEntity, pEntityYaw, pPartialTicks, pPoseStack, pBuffer, pPackedLight);
        pPoseStack.popPose();
        this.pass = 1;
        pPoseStack.pushPose();
        super.render(pEntity, pEntityYaw, pPartialTicks, pPoseStack, pBuffer, pPackedLight);
        pPoseStack.popPose();
        if (owner == ManaAndArtifice.instance.proxy.getClientPlayer()) {
            this.renderManaBar(pEntity, pEntityYaw, pPoseStack, pBuffer);
        }
    }

    private void renderManaBar(Simulacrum pEntity, float pEntityYaw, PoseStack pPoseStack, MultiBufferSource pBuffer) {
        float pct = pEntity.getManaPct();
        int color = Mth.hsvToRgb(pct / 3.0F, 1.0F, 1.0F) | 0xFF000000;
        int r = ARGB32.red(color) / 3 * 2;
        int g = ARGB32.green(color) / 3 * 2;
        int b = ARGB32.blue(color) / 3 * 2;
        pPoseStack.pushPose();
        pPoseStack.mulPose(Axis.YP.rotationDegrees(-pEntityYaw));
        pPoseStack.translate(0.0, 2.5, 0.0);
        pPoseStack.scale(1.5F, 0.05F, 1.0F);
        WorldRenderUtils.renderProgressBar(pPoseStack, pBuffer, pct, new int[]{r, g, b}, 255);
        pPoseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        WorldRenderUtils.renderProgressBar(pPoseStack, pBuffer, 1.0F - pct, new int[]{0, 0, 0}, 255);
        pPoseStack.popPose();
    }

    public ResourceLocation getTextureLocation(Simulacrum entity) {
        if (this.pass == 0) {
            return entity.getOwner() != null && entity.getOwner() instanceof AbstractClientPlayer player ? player.getSkin().texture() : DEFAULT;
        } else {
            return DEFAULT;
        }
    }

    protected boolean shouldShowName(Simulacrum entity) {
        return false;
    }

    protected void renderNameTag(Simulacrum entityIn, Component displayNameIn, PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn, float partialTick) {
    }

    public Vec3 getRenderOffset(Simulacrum pEntity, float pPartialTicks) {
        return pEntity.isCrouching() ? new Vec3(0.0, -0.125, 0.0) : super.getRenderOffset(pEntity, pPartialTicks);
    }

    protected void scale(AbstractClientPlayer pLivingEntity, PoseStack pPoseStack, float pPartialTickTime) {
        pPoseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected void setupRotations(Simulacrum pEntityLiving, PoseStack pPoseStack, float pAgeInTicks, float pRotationYaw, float pPartialTicks, float pScale) {
        if (pEntityLiving.getOwner() instanceof AbstractClientPlayer acp) {
            float f = pEntityLiving.getSwimAmount(pPartialTicks);
            if (pEntityLiving.isFallFlying()) {
                super.setupRotations(pEntityLiving, pPoseStack, pAgeInTicks, pRotationYaw, pPartialTicks, pScale);
                float f1 = pEntityLiving.getFallFlyingTicks() + pPartialTicks;
                float f2 = Mth.clamp(f1 * f1 / 100.0F, 0.0F, 1.0F);
                if (!pEntityLiving.isAutoSpinAttack()) {
                    pPoseStack.mulPose(Axis.XP.rotationDegrees(f2 * (-90.0F - pEntityLiving.getXRot())));
                }

                Vec3 vec3 = pEntityLiving.getViewVector(pPartialTicks);
                Vec3 vec31 = acp.getDeltaMovementLerped(pPartialTicks);
                double d0 = vec31.horizontalDistanceSqr();
                double d1 = vec3.horizontalDistanceSqr();
                if (d0 > 0.0 && d1 > 0.0) {
                    double d2 = (vec31.x * vec3.x + vec31.z * vec3.z) / Math.sqrt(d0 * d1);
                    double d3 = vec31.x * vec3.z - vec31.z * vec3.x;
                    pPoseStack.mulPose(Axis.YP.rotation((float)(Math.signum(d3) * Math.acos(d2))));
                }
            } else if (f > 0.0F) {
                super.setupRotations(pEntityLiving, pPoseStack, pAgeInTicks, pRotationYaw, pPartialTicks, pScale);
                float f3 = !pEntityLiving.isInWater() && !pEntityLiving.isInFluidType((fluidType, height) -> pEntityLiving.canSwimInFluidType(fluidType))
                    ? -90.0F
                    : -90.0F - pEntityLiving.getXRot();
                float f4 = Mth.lerp(f, 0.0F, f3);
                pPoseStack.mulPose(Axis.XP.rotationDegrees(f4));
                if (pEntityLiving.isVisuallySwimming()) {
                    pPoseStack.translate(0.0F, -1.0F, 0.3F);
                }
            } else {
                super.setupRotations(pEntityLiving, pPoseStack, pAgeInTicks, pRotationYaw, pPartialTicks, pScale);
            }
        }
    }

    private void setModelProperties(AbstractClientPlayer pClientPlayer) {
        PlayerModel<Simulacrum> playermodel = (PlayerModel<Simulacrum>)this.getModel();
        if (pClientPlayer.isSpectator()) {
            playermodel.setAllVisible(false);
            playermodel.head.visible = true;
            playermodel.hat.visible = true;
        } else {
            playermodel.setAllVisible(true);
            playermodel.hat.visible = pClientPlayer.isModelPartShown(PlayerModelPart.HAT);
            playermodel.jacket.visible = pClientPlayer.isModelPartShown(PlayerModelPart.JACKET);
            playermodel.leftPants.visible = pClientPlayer.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
            playermodel.rightPants.visible = pClientPlayer.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
            playermodel.leftSleeve.visible = pClientPlayer.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
            playermodel.rightSleeve.visible = pClientPlayer.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
            playermodel.crouching = pClientPlayer.isCrouching();
            ArmPose humanoidmodel$armpose = getArmPose(pClientPlayer, InteractionHand.MAIN_HAND);
            ArmPose humanoidmodel$armpose1 = getArmPose(pClientPlayer, InteractionHand.OFF_HAND);
            if (humanoidmodel$armpose.isTwoHanded()) {
                humanoidmodel$armpose1 = pClientPlayer.getOffhandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
            }

            if (pClientPlayer.getMainArm() == HumanoidArm.RIGHT) {
                playermodel.rightArmPose = humanoidmodel$armpose;
                playermodel.leftArmPose = humanoidmodel$armpose1;
            } else {
                playermodel.rightArmPose = humanoidmodel$armpose1;
                playermodel.leftArmPose = humanoidmodel$armpose;
            }
        }
    }

    private static ArmPose getArmPose(AbstractClientPlayer pPlayer, InteractionHand pHand) {
        ItemStack itemstack = pPlayer.getItemInHand(pHand);
        if (itemstack.isEmpty()) {
            return ArmPose.EMPTY;
        }

        if (pPlayer.getUsedItemHand() == pHand && pPlayer.getUseItemRemainingTicks() > 0) {
            UseAnim useanim = itemstack.getUseAnimation();
            if (useanim == UseAnim.BLOCK) {
                return ArmPose.BLOCK;
            }

            if (useanim == UseAnim.BOW) {
                return ArmPose.BOW_AND_ARROW;
            }

            if (useanim == UseAnim.SPEAR) {
                return ArmPose.THROW_SPEAR;
            }

            if (useanim == UseAnim.CROSSBOW && pHand == pPlayer.getUsedItemHand()) {
                return ArmPose.CROSSBOW_CHARGE;
            }

            if (useanim == UseAnim.SPYGLASS) {
                return ArmPose.SPYGLASS;
            }

            if (useanim == UseAnim.TOOT_HORN) {
                return ArmPose.TOOT_HORN;
            }

            if (useanim == UseAnim.BRUSH) {
                return ArmPose.BRUSH;
            }
        } else if (!pPlayer.swinging && itemstack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(itemstack)) {
            return ArmPose.CROSSBOW_HOLD;
        }

        ArmPose forgeArmPose = IClientItemExtensions.of(itemstack).getArmPose(pPlayer, pHand, itemstack);
        return forgeArmPose != null ? forgeArmPose : ArmPose.ITEM;
    }
}
