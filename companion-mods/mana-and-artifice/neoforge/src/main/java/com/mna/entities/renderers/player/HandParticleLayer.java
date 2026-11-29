package com.mna.entities.renderers.player;

import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.spells.adjusters.SpellAdjustingContext;
import com.mna.api.spells.adjusters.SpellCastStage;
import com.mna.items.sorcery.Bangle;
import com.mna.items.sorcery.ItemSpell;
import com.mna.items.sorcery.MagicStaff;
import com.mna.items.sorcery.SpellBook;
import com.mna.spells.SpellAdjusters;
import com.mna.spells.crafting.SpellRecipe;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class HandParticleLayer<T extends LivingEntity, M extends EntityModel<T> & ArmedModel> extends RenderLayer<T, M> {
    public HandParticleLayer(RenderLayerParent<T, M> rendererIn) {
        super(rendererIn);
    }

    public void render(
        PoseStack matrixStackIn,
        MultiBufferSource bufferIn,
        int packedLightIn,
        T entitylivingbaseIn,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        if (!entitylivingbaseIn.isInvisible()) {
            boolean playerIsRightHanded = entitylivingbaseIn.getMainArm() == HumanoidArm.RIGHT;
            boolean itemIsInUse = entitylivingbaseIn.getUseItemRemainingTicks() > 0;
            InteractionHand activeHand = entitylivingbaseIn.getUsedItemHand();
            ItemStack rightHandItem = playerIsRightHanded ? entitylivingbaseIn.getOffhandItem() : entitylivingbaseIn.getMainHandItem();
            ItemStack leftHandItem = playerIsRightHanded ? entitylivingbaseIn.getMainHandItem() : entitylivingbaseIn.getOffhandItem();
            if (!rightHandItem.isEmpty() || !leftHandItem.isEmpty()) {
                matrixStackIn.pushPose();
                if (this.getParentModel().young) {
                    matrixStackIn.translate(0.0F, 0.75F, 0.0F);
                    matrixStackIn.scale(0.5F, 0.5F, 0.5F);
                }

                if (!itemIsInUse
                    || playerIsRightHanded && activeHand == InteractionHand.OFF_HAND
                    || !playerIsRightHanded && activeHand == InteractionHand.MAIN_HAND) {
                    this.renderHandParticle(
                        entitylivingbaseIn, leftHandItem, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, HumanoidArm.RIGHT, matrixStackIn, bufferIn, packedLightIn
                    );
                }

                if (!itemIsInUse
                    || !playerIsRightHanded && activeHand == InteractionHand.OFF_HAND
                    || playerIsRightHanded && activeHand == InteractionHand.MAIN_HAND) {
                    this.renderHandParticle(
                        entitylivingbaseIn, rightHandItem, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, HumanoidArm.LEFT, matrixStackIn, bufferIn, packedLightIn
                    );
                }

                matrixStackIn.popPose();
            }
        }
    }

    private void renderHandParticle(
        LivingEntity living,
        ItemStack stack,
        ItemDisplayContext ItemDisplayContext,
        HumanoidArm side,
        PoseStack matrixStack,
        MultiBufferSource buffer,
        int packedLight
    ) {
        if (!Minecraft.getInstance().isPaused()) {
            if (!stack.isEmpty() && stack.getItem() instanceof ItemSpell) {
                PoseStack identity = new PoseStack();
                identity.setIdentity();
                identity.mulPose(Axis.YP.rotationDegrees(-living.yBodyRot));
                identity.mulPose(Axis.XP.rotationDegrees(180.0F));
                identity.translate(0.0, -1.35, 0.0);
                ((ArmedModel)this.getParentModel()).translateToHand(side, identity);
                identity.mulPose(Axis.XP.rotationDegrees(-90.0F));
                identity.mulPose(Axis.YP.rotationDegrees(180.0F));
                boolean leftHand = side == HumanoidArm.LEFT;
                identity.translate((leftHand ? -1 : 1) / 16.0F, 0.125F, -0.625F);
                CompoundTag nbt = ((ItemSpell)stack.getItem()).getSpellCompound(stack, living instanceof Player ? (Player)living : null);
                SpellRecipe recipe = SpellRecipe.fromNBT(nbt);
                if (stack.getItem() instanceof MagicStaff && !(stack.getItem() instanceof Bangle)) {
                    identity.translate(0.0, 1.5, 0.0);
                } else if (stack.getItem() instanceof SpellBook && ((SpellBook)stack.getItem()).renderBookModel) {
                    identity.translate(0.0, 0.5, -0.55);
                }

                SpellAdjustingContext adjustingContext = new SpellAdjustingContext(
                    stack, recipe, living, leftHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, false, SpellCastStage.CASTING
                );
                if (living instanceof Player && SpellAdjusters.checkHellfireStaff(adjustingContext)) {
                    SpellAdjusters.modifyHellfireStaff(adjustingContext);
                }

                Affinity[] affs = recipe.getAffinity().keySet().toArray(new Affinity[0]);
                this.spawnParticleFromMatrix(affs[(int)(Math.random() * affs.length)], recipe, identity, living, ItemDisplayContext);
            }
        }
    }

    private void spawnParticleFromMatrix(
        Affinity affinity, SpellRecipe recipe, PoseStack matrixStackIn, LivingEntity entitylivingbaseIn, ItemDisplayContext type
    ) {
        Vec3 playerPos = entitylivingbaseIn.position();
        Matrix4f curMatrix = matrixStackIn.last().pose();
        Vec3 particlePos = playerPos.add(new Vec3(curMatrix.m30(), curMatrix.m31(), curMatrix.m32()));
        switch (affinity) {
            case ARCANE: {
                Vec3 origin = new Vec3(particlePos.x, particlePos.y, particlePos.z);
                Vec3 offset = new Vec3(
                        entitylivingbaseIn.level().random.nextGaussian(),
                        entitylivingbaseIn.level().random.nextGaussian(),
                        entitylivingbaseIn.level().random.nextGaussian()
                    )
                    .normalize()
                    .scale(0.3F);
                origin = origin.add(offset);
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.ARCANE_LERP.get()), entitylivingbaseIn),
                        origin.x,
                        origin.y,
                        origin.z,
                        particlePos.x,
                        particlePos.y,
                        particlePos.z
                    );
                break;
            }
            case EARTH:
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.DUST.get()), entitylivingbaseIn),
                        particlePos.x,
                        particlePos.y,
                        particlePos.z,
                        -0.005F + Math.random() * 0.01F,
                        0.03F,
                        -0.005F + Math.random() * 0.01F
                    );
                break;
            case ENDER: {
                Vec3 origin = new Vec3(particlePos.x, particlePos.y, particlePos.z);
                Vec3 offset = new Vec3(
                        entitylivingbaseIn.level().random.nextGaussian(),
                        entitylivingbaseIn.level().random.nextGaussian(),
                        entitylivingbaseIn.level().random.nextGaussian()
                    )
                    .normalize()
                    .scale(0.3F);
                origin = origin.add(offset);
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.ENDER.get()), entitylivingbaseIn),
                        origin.x,
                        origin.y,
                        origin.z,
                        particlePos.x,
                        particlePos.y,
                        particlePos.z
                    );
                break;
            }
            case FIRE:
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.FLAME.get()), entitylivingbaseIn),
                        particlePos.x,
                        particlePos.y,
                        particlePos.z,
                        0.0,
                        0.0,
                        0.0
                    );
                break;
            case HELLFIRE:
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.HELLFIRE.get()), entitylivingbaseIn),
                        particlePos.x,
                        particlePos.y,
                        particlePos.z,
                        0.0,
                        0.0,
                        0.0
                    );
                break;
            case LIGHTNING:
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.LIGHTNING_BOLT.get()), entitylivingbaseIn),
                        particlePos.x,
                        particlePos.y,
                        particlePos.z,
                        particlePos.x - 0.4F + Math.random() * 0.8F,
                        particlePos.y - 0.4F + Math.random() * 0.8F,
                        particlePos.z - 0.4F + Math.random() * 0.8F
                    );
                break;
            case WATER:
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.WATER.get()), entitylivingbaseIn),
                        particlePos.x,
                        particlePos.y,
                        particlePos.z,
                        -0.05 * Math.random() * 0.1,
                        Math.random() * 0.05,
                        -0.05 * Math.random() * 0.1
                    );
                break;
            case BLOOD:
                if (Math.random() < 0.1F) {
                    Vec3 offsetx = new Vec3(entitylivingbaseIn.level().getRandom().nextGaussian(), 1.0, entitylivingbaseIn.level().getRandom().nextGaussian())
                        .normalize()
                        .scale(0.075F);
                    particlePos = particlePos.add(offsetx);
                    entitylivingbaseIn.level()
                        .addParticle(
                            recipe.colorParticle(
                                new MAParticleType(ParticleInit.DROPLET.get()).setColor(91, 15, 14).setGravity(0.01F).setPhysics(true), entitylivingbaseIn
                            ),
                            particlePos.x,
                            particlePos.y,
                            particlePos.z,
                            0.0,
                            0.0,
                            0.0
                        );
                }
                break;
            case ICE:
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.FROST.get()), entitylivingbaseIn),
                        particlePos.x,
                        particlePos.y,
                        particlePos.z,
                        0.0,
                        0.0,
                        0.0
                    );
                break;
            case WIND:
                entitylivingbaseIn.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.AIR_ORBIT.get()).setScale(0.05F).setColor(10, 10, 10), entitylivingbaseIn),
                        particlePos.x,
                        particlePos.y,
                        particlePos.z,
                        0.3F,
                        0.01F,
                        0.05F
                    );
            case UNKNOWN:
        }
    }
}
