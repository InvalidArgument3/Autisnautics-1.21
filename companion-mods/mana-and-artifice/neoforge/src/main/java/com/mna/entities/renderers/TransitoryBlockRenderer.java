package com.mna.entities.renderers;

import com.mna.entities.utility.StationaryBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.model.data.ModelData;

@OnlyIn(Dist.CLIENT)
public class TransitoryBlockRenderer extends EntityRenderer<StationaryBlock> {
    public TransitoryBlockRenderer(Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    public void render(StationaryBlock entityIn, float entityYaw, float partialTicks, PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn) {
        BlockState blockstate = entityIn.getBlockState();
        if (blockstate.getRenderShape() == RenderShape.MODEL) {
            Level world = entityIn.level();
            if (blockstate != world.getBlockState(entityIn.blockPosition()) && blockstate.getRenderShape() != RenderShape.INVISIBLE) {
                matrixStackIn.pushPose();
                BlockPos blockpos = BlockPos.containing(entityIn.getX(), entityIn.getBoundingBox().maxY, entityIn.getZ());
                matrixStackIn.translate(-0.5, 0.0, -0.5);
                BlockRenderDispatcher blockrendererdispatcher = Minecraft.getInstance().getBlockRenderer();
                RenderType type = RenderType.translucent();
                blockrendererdispatcher.getModelRenderer()
                    .tesselateBlock(
                        world,
                        blockrendererdispatcher.getBlockModel(blockstate),
                        blockstate,
                        blockpos,
                        matrixStackIn,
                        bufferIn.getBuffer(type),
                        false,
                        RandomSource.create(),
                        blockstate.getSeed(entityIn.getStartPos()),
                        OverlayTexture.NO_OVERLAY,
                        ModelData.EMPTY,
                        type
                    );
                matrixStackIn.popPose();
                super.render(entityIn, entityYaw, partialTicks, matrixStackIn, bufferIn, packedLightIn);
            }
        }
    }

    public ResourceLocation getTextureLocation(StationaryBlock pEntity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
