package com.mna.items.renderers;

import com.mna.api.items.IPositionalItem;
import com.mna.api.tools.RLoc;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.resources.model.ModelResourceLocation;

public class MarkingRuneRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation markingRuneItemModel = RLoc.create("item/special/rune_marking_item");
    private BakedModel resolvedModel;

    public MarkingRuneRenderer(BlockEntityRenderDispatcher pBlockEntityRenderDispatcher, EntityModelSet pEntityModelSet) {
        super(pBlockEntityRenderDispatcher, pEntityModelSet);
    }

    public void renderByItem(
        ItemStack pStack, ItemDisplayContext pDisplayContext, PoseStack pPoseStack, MultiBufferSource pBuffer, int pPackedLight, int pPackedOverlay
    ) {
        if (this.resolvedModel == null) {
            this.resolvedModel = Minecraft.getInstance().getModelManager().getModel(new ModelResourceLocation(markingRuneItemModel, "standalone"));
        }

        pPoseStack.translate(0.5F, 0.5F, 0.5F);
        Minecraft.getInstance().getItemRenderer().render(pStack, pDisplayContext, false, pPoseStack, pBuffer, pPackedLight, pPackedOverlay, this.resolvedModel);
        if (pDisplayContext == ItemDisplayContext.GUI && pStack.getItem() instanceof IPositionalItem<?> posItem) {
            Block block = posItem.getMarkedBlock(pStack);
            if (block != null) {
                ItemStack blockStack = new ItemStack(block);
                pPoseStack.scale(0.6F, 0.6F, 0.6F);
                pPoseStack.translate(0.3, -0.3, 2.0);
                Minecraft.getInstance()
                    .getItemRenderer()
                    .renderStatic(blockStack, pDisplayContext, pPackedLight, pPackedOverlay, pPoseStack, pBuffer, Minecraft.getInstance().level, pPackedOverlay);
            }
        }
    }
}
