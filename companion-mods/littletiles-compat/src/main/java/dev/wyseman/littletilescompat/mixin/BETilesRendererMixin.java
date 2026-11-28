package dev.wyseman.littletilescompat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import team.creative.creativecore.client.render.box.QuadGeneratorContext;
import team.creative.creativecore.common.util.math.base.Facing;
import team.creative.creativecore.common.util.type.list.Tuple;
import team.creative.creativecore.common.util.type.map.ChunkLayerMapList;
import team.creative.littletiles.client.render.block.BETilesRenderer;
import team.creative.littletiles.client.render.cache.build.RenderingBlockContext;
import team.creative.littletiles.client.render.tile.LittleRenderBox;
import team.creative.littletiles.common.block.entity.BETiles;

import java.util.List;

@Mixin(BETilesRenderer.class)
public abstract class BETilesRendererMixin {

    @Unique
    private static final RandomSource littletilescompat$RANDOM = RandomSource.create(42L);

    @Unique
    private static final ThreadLocal<QuadGeneratorContext> littletilescompat$QUAD_CTX =
        ThreadLocal.withInitial(QuadGeneratorContext::new);

    @Inject(
        method = "render(Lteam/creative/littletiles/common/block/entity/BETiles;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("TAIL")
    )
    private void littletilescompat$renderStaticTilesInContraption(
        BETiles be, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource,
        int packedLight, int packedOverlay, CallbackInfo ci
    ) {
        Level level = be.getLevel();
        if (!(level instanceof VirtualRenderWorld)) {
            return;
        }
        Int2ObjectMap<ChunkLayerMapList<LittleRenderBox>> boxMap =
            be.render.getRenderingBoxes(new RenderingBlockContext(be, true, 0L, null));
        if (boxMap == null || boxMap.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
        PoseStack.Pose pose = poseStack.last();
        BlockPos pos = be.getBlockPos();

        for (ChunkLayerMapList<LittleRenderBox> layerMap : boxMap.values()) {
            if (layerMap == null || layerMap.isEmpty()) {
                continue;
            }
            for (Tuple<RenderType, List<LittleRenderBox>> entry : layerMap.tuples()) {
                List<LittleRenderBox> boxes = entry.value;
                if (boxes == null || boxes.isEmpty()) {
                    continue;
                }
                RenderType renderType = entry.key;
                VertexConsumer consumer = bufferSource.getBuffer(renderType);

                for (LittleRenderBox box : boxes) {
                    if (box.state == null) {
                        continue;
                    }
                    BakedModel model = dispatcher.getBlockModel(box.state);
                    int boxColor = box.color;
                    float boxR = boxColor == -1 ? 1.0F : ((boxColor >> 16) & 0xFF) / 255.0F;
                    float boxG = boxColor == -1 ? 1.0F : ((boxColor >> 8) & 0xFF) / 255.0F;
                    float boxB = boxColor == -1 ? 1.0F : (boxColor & 0xFF) / 255.0F;
                    float boxA = boxColor == -1 ? 1.0F : ((boxColor >> 24) & 0xFF) / 255.0F;

                    for (Facing facing : Facing.VALUES) {
                        Object cached = box.getQuad(facing);
                        List<BakedQuad> quads;
                        if (cached instanceof List<?> list) {
                            @SuppressWarnings("unchecked")
                            List<BakedQuad> casted = (List<BakedQuad>) list;
                            quads = casted;
                        } else if (cached instanceof BakedQuad single) {
                            quads = List.of(single);
                        } else {
                            quads = box.getBakedQuad(
                                littletilescompat$QUAD_CTX.get(), level, pos, BlockPos.ZERO, box.state, model,
                                ModelData.EMPTY, facing, renderType, littletilescompat$RANDOM,
                                false, boxColor
                            );
                            if (quads != null) {
                                box.setQuad(facing, quads);
                            }
                        }
                        if (quads == null || quads.isEmpty()) {
                            continue;
                        }
                        for (BakedQuad quad : quads) {
                            float r = boxR;
                            float g = boxG;
                            float b = boxB;
                            if (quad.isTinted()) {
                                int tint = mc.getBlockColors().getColor(box.state, level, pos, quad.getTintIndex());
                                r *= ((tint >> 16) & 0xFF) / 255.0F;
                                g *= ((tint >> 8) & 0xFF) / 255.0F;
                                b *= (tint & 0xFF) / 255.0F;
                            }
                            consumer.putBulkData(pose, quad, r, g, b, boxA, packedLight, packedOverlay, true);
                        }
                    }
                }
            }
        }
    }
}
