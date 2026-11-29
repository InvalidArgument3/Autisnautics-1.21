package com.mna.entities.renderers.ritual;

import com.mna.ManaAndArtifice;
import com.mna.api.rituals.RitualBlockPos;
import com.mna.entities.rituals.Ritual;
import com.mna.recipes.manaweaving.ManaweavingPattern;
import com.mna.tools.render.MARenderTypes;
import com.mna.tools.render.WorldRenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.ItemHelper;

public class RitualRenderer extends EntityRenderer<Ritual> {
    private final Minecraft mc;
    private final ItemRenderer itemRenderer;
    private static final float FX_Y_OFFSET = 1.2F;
    private int reagentSlotCount = 1;

    public RitualRenderer(Context context) {
        super(context);
        this.mc = Minecraft.getInstance();
        this.itemRenderer = this.mc.getItemRenderer();
    }

    public ResourceLocation getTextureLocation(Ritual entity) {
        return null;
    }

    public void render(Ritual entityIn, float entityYaw, float partialTicks, PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn) {
        boolean guiding_placement = entityIn.getState() == Ritual.RitualState.GUIDING_REAGENT_PLACEMENT;
        NonNullList<RitualBlockPos> rbp = guiding_placement ? entityIn.getRitualData((byte)1) : entityIn.getRitualData((byte)2);
        ArrayList<BlockPos> validPositions = entityIn.getValidReagentLocations();
        float speed = entityIn.getSpeed();
        int radiant_advance_rate = (int)Math.ceil(10.0F * speed);
        int beam_advance_rate = (int)Math.ceil(3.0F * speed);
        int maxPositions = entityIn.getState() == Ritual.RitualState.GUIDING_REAGENT_PLACEMENT ? 256 : entityIn.getAge() / radiant_advance_rate;
        int beamAge = entityIn.getAge() - radiant_advance_rate * rbp.size();
        int beamMaximum = 0;
        int iteratorMaximum = Math.min(maxPositions, rbp.size());
        int lastBeamStartIndex = -1;
        if (iteratorMaximum == rbp.size()) {
            beamMaximum = beamAge / beam_advance_rate;
        }

        this.reagentSlotCount = 1;

        for (int i = 0; i < iteratorMaximum; i++) {
            if (lastBeamStartIndex == -1) {
                lastBeamStartIndex = i;
            }

            BlockPos curPos = rbp.get(i).getBlockPos();
            BlockPos nextPos = null;
            if (!guiding_placement) {
                if (i == iteratorMaximum - 1) {
                    if (entityIn.getCurrentRitual().getConnectBeam()) {
                        nextPos = rbp.get(lastBeamStartIndex).getBlockPos();
                    }
                } else {
                    int curIndex = rbp.get(i).getDisplayIndex();
                    int nextIndex = rbp.get(i + 1).getDisplayIndex();
                    if (nextIndex == curIndex + 1) {
                        nextPos = rbp.get(i + 1).getBlockPos();
                    } else {
                        if (entityIn.getCurrentRitual().getConnectBeam()) {
                            nextPos = rbp.get(lastBeamStartIndex).getBlockPos();
                        }

                        lastBeamStartIndex = i + 1;
                    }
                }
            }

            double xPosCur = curPos.getX() - entityIn.getX() + 0.5;
            double zPosCur = curPos.getZ() - entityIn.getZ() + 0.5;
            if (entityIn.getState() == Ritual.RitualState.GUIDING_REAGENT_PLACEMENT) {
                int index = i;
                this.renderReagentPlacementGuide(
                    entityIn,
                    rbp.get(i),
                    matrixStackIn,
                    xPosCur,
                    zPosCur,
                    bufferIn,
                    packedLightIn,
                    partialTicks,
                    validPositions.stream().anyMatch(p -> p.equals(rbp.get(index).getBlockPos()))
                );
            } else {
                matrixStackIn.pushPose();
                matrixStackIn.translate(xPosCur, 1.2F, zPosCur);
                int alpha = 128;
                if (i == iteratorMaximum - 1 && iteratorMaximum != rbp.size()) {
                    float ageTicks = entityIn.getAge() % radiant_advance_rate + partialTicks;
                    float pct = ageTicks / radiant_advance_rate;
                    alpha = (int)(128.0F * pct);
                }

                WorldRenderUtils.renderRadiant(
                    entityIn,
                    matrixStackIn,
                    bufferIn,
                    colorsFromLong(entityIn.getCurrentRitual().getInnerColor()),
                    colorsFromLong(entityIn.getCurrentRitual().getOuterColor()),
                    alpha,
                    0.005F
                );
                if (nextPos != null) {
                    double xPosNext = nextPos.getX() - entityIn.getX() + 0.5;
                    double zPosNext = nextPos.getZ() - entityIn.getZ() + 0.5;
                    if (i < beamMaximum - 1) {
                        WorldRenderUtils.renderBeam(
                            entityIn.level(),
                            partialTicks,
                            matrixStackIn,
                            bufferIn,
                            packedLightIn,
                            new Vec3(xPosCur, 1.2F, zPosCur),
                            new Vec3(xPosNext, 1.2F, zPosNext),
                            1.0F,
                            colorsFromLong(entityIn.getCurrentRitual().getBeamColor()),
                            MARenderTypes.RITUAL_BEAM_RENDER_TYPE
                        );
                    } else if (i == beamMaximum - 1 && (beamMaximum < rbp.size() || !entityIn.getCurrentRitual().getConnectBeam())) {
                        float beamPct = (beamAge % beam_advance_rate + partialTicks) / beam_advance_rate;
                        WorldRenderUtils.renderBeam(
                            entityIn.level(),
                            partialTicks,
                            matrixStackIn,
                            bufferIn,
                            packedLightIn,
                            new Vec3(xPosCur, 1.2F, zPosCur),
                            new Vec3(xPosNext, 1.2F, zPosNext),
                            beamPct,
                            colorsFromLong(entityIn.getCurrentRitual().getBeamColor()),
                            MARenderTypes.RITUAL_BEAM_RENDER_TYPE
                        );
                    }
                }

                matrixStackIn.popPose();
            }
        }

        if (entityIn.getState() == Ritual.RitualState.COLLECTING_PATTERNS) {
            this.renderPatternGuide(entityIn, matrixStackIn, bufferIn);
        }

        this.renderCollectedReagents(entityIn, matrixStackIn, partialTicks, packedLightIn, bufferIn);
        super.render(entityIn, entityYaw, partialTicks, matrixStackIn, bufferIn, packedLightIn);
    }

    private void renderCollectedReagents(Ritual entityIn, PoseStack matrixStackIn, float partialTicks, int packedLightIn, MultiBufferSource bufferIn) {
        NonNullList<Pair<BlockPos, ItemStack>> collectedReagents = entityIn.getCollectedReagentsByLocation();
        BlockPos pos = entityIn.blockPosition();
        float scale = 0.5F;
        float collapse = 1.0F;
        if (entityIn.getState() == Ritual.RitualState.COLLAPSING) {
            collapse = 1.0F - entityIn.getStageTicks() / 20.0F;
        } else if (entityIn.getState().ordinal() > Ritual.RitualState.COLLAPSING.ordinal()) {
            return;
        }

        long ticks = ManaAndArtifice.instance.proxy.getGameTicks();
        float up = entityIn.getState() == Ritual.RitualState.COLLECTING_REAGENTS ? Math.min((entityIn.getStageTicks() + partialTicks) / 20.0F, 1.0F) : 1.0F;
        float rotation = 0.0F;
        if (entityIn.getState() == Ritual.RitualState.COLLECTING_REAGENTS && entityIn.getStageTicks() <= 20) {
            rotation = 0.0F;
        } else {
            rotation = (float)((ticks - entityIn.worldTimeAtReagentCollectStart - 20L) % 360L) + partialTicks;
        }

        matrixStackIn.pushPose();
        matrixStackIn.translate(0.0F, up, 0.0F);
        matrixStackIn.mulPose(Axis.YP.rotationDegrees(rotation));
        matrixStackIn.scale(collapse, collapse, collapse);

        for (Pair<BlockPos, ItemStack> e : collectedReagents) {
            matrixStackIn.pushPose();
            matrixStackIn.translate(
                ((BlockPos)e.getFirst()).getX() - pos.getX(),
                ((BlockPos)e.getFirst()).getY() - pos.getY(),
                ((BlockPos)e.getFirst()).getZ() - pos.getZ()
            );
            matrixStackIn.scale(scale, scale, scale);
            matrixStackIn.mulPose(Axis.YP.rotationDegrees(rotation));
            if (((ItemStack)e.getSecond()).getItem() instanceof BlockItem) {
                matrixStackIn.mulPose(Axis.XP.rotationDegrees(rotation));
                matrixStackIn.mulPose(Axis.ZP.rotationDegrees(rotation));
            }

            this.itemRenderer
                .renderStatic(
                    (ItemStack)e.getSecond(), ItemDisplayContext.FIXED, packedLightIn, OverlayTexture.NO_OVERLAY, matrixStackIn, bufferIn, this.mc.level, 0
                );
            matrixStackIn.popPose();
        }

        matrixStackIn.popPose();
    }

    private void renderReagentPlacementGuide(
        Ritual entityIn,
        RitualBlockPos posData,
        PoseStack matrixStackIn,
        double xPosCur,
        double zPosCur,
        MultiBufferSource bufferIn,
        int packedLightIn,
        float partialTicks,
        boolean present
    ) {
        matrixStackIn.pushPose();
        matrixStackIn.translate(xPosCur, -0.5, zPosCur);
        if (posData.isPresent() && !posData.getReagent().isDynamic()) {
            if (entityIn.getCurrentRitual().getDisplayIndexes()) {
                if (posData.getReagent().isOptional()) {
                    this.renderNameTag(entityIn, Component.literal(this.reagentSlotCount++ + ""), matrixStackIn, bufferIn, packedLightIn, partialTicks);
                } else {
                    this.renderNameTag(entityIn, Component.literal(this.reagentSlotCount++ + "").withStyle(ChatFormatting.GOLD), matrixStackIn, bufferIn, packedLightIn, partialTicks);
                }
            }

            Item renderItem = BuiltInRegistries.ITEM.get(posData.getReagent().getResourceLocation());
            if (renderItem == Items.AIR) {
                var optTag = BuiltInRegistries.ITEM.getTag(net.minecraft.tags.ItemTags.create(posData.getReagent().getResourceLocation()));
                if (optTag.isPresent()) {
                    var rnd = optTag.get().getRandomElement(RandomSource.create(432L));
                    if (rnd.isPresent()) {
                        renderItem = rnd.get().value();
                    }
                }
            }

            if (renderItem != null) {
                matrixStackIn.translate(0.0F, 1.2F, 0.0F);
                matrixStackIn.scale(0.3F, 0.3F, 0.3F);
                matrixStackIn.mulPose(Axis.YP.rotationDegrees(entityIn.getStageTicks() + partialTicks));
                if (!present) {
                    this.itemRenderer
                        .renderStatic(
                            new ItemStack(renderItem),
                            ItemDisplayContext.FIXED,
                            packedLightIn,
                            OverlayTexture.NO_OVERLAY,
                            matrixStackIn,
                            bufferIn,
                            this.mc.level,
                            0
                        );
                }
            }
        }

        matrixStackIn.popPose();
    }

    private void renderPatternGuide(Ritual entityIn, PoseStack matrixStackIn, MultiBufferSource bufferIn) {
        Quaternionf cameraRotation = this.entityRenderDispatcher.cameraOrientation();
        Quaternionf patternRotation = new Quaternionf(cameraRotation.x(), cameraRotation.y(), cameraRotation.z(), cameraRotation.w());
        ManaweavingPattern pattern = entityIn.getRequestedPattern();
        if (pattern != null) {
            WorldRenderUtils.renderManaweavePattern(pattern, patternRotation, matrixStackIn, bufferIn, false);
        }
    }

    private static int[] colorsFromLong(long packedColor) {
        return new int[]{(int)(packedColor >> 16 & 255L), (int)(packedColor >> 8 & 255L), (int)(packedColor & 255L)};
    }
}
