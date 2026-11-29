package com.mna.gui.item;

import com.mna.ManaAndArtifice;
import com.mna.api.sound.SFX;
import com.mna.gui.GuiTextures;
import com.mna.gui.base.GuiBagBase;
import com.mna.gui.containers.item.ContainerMarkBook;
import com.mna.items.ItemInit;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class GuiMarkBook extends GuiBagBase<ContainerMarkBook> {
    public GuiMarkBook(ContainerMarkBook book, Inventory inv, Component comp) {
        super(inv, book);
        this.imageWidth = 256;
        this.imageHeight = 256;
    }

    @Override
    public void render(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(pGuiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics pGuiGraphics, int mouseX, int mouseY) {
        float textScaleFactor = 0.5F;
        pGuiGraphics.pose().pushPose();
        pGuiGraphics.pose().scale(textScaleFactor, textScaleFactor, textScaleFactor);

        for (int i = 0; i < 8; i++) {
            if (((ContainerMarkBook)this.menu).getSlot(i).hasItem()) {
                ItemStack stack = ((ContainerMarkBook)this.menu).getSlot(i).getItem();
                BlockPos markPos = ItemInit.RUNE_MARKING.get().getLocation(stack);
                Direction markFace = ItemInit.RUNE_MARKING.get().getFace(stack);
                Component blockName = ItemInit.RUNE_MARKING.get().getBlockName(stack);
                if (blockName == null) {
                    blockName = Component.translatable("item.mna.rune_marking.noPosition");
                }

                pGuiGraphics.drawString(
                    this.font,
                    Component.literal(stack.getHoverName().getString()).append(" (").append(blockName).append(")"),
                    (int)(36.0F / textScaleFactor),
                    (int)((8 + 18 * i) / textScaleFactor),
                    4210752,
                    false
                );
                if (markPos != null) {
                    pGuiGraphics.drawString(
                        this.font,
                        markPos.toShortString() + (markFace != null ? " (" + markFace.getName() + ")" : ""),
                        (int)(36.0F / textScaleFactor),
                        (int)((15 + 18 * i) / textScaleFactor),
                        4210752,
                        false
                    );
                }
            }
        }

        for (int i = 8; i < 16; i++) {
            if (((ContainerMarkBook)this.menu).getSlot(i).hasItem()) {
                ItemStack stack = ((ContainerMarkBook)this.menu).getSlot(i).getItem();
                BlockPos markPos = ItemInit.RUNE_MARKING.get().getLocation(stack);
                Direction markFace = ItemInit.RUNE_MARKING.get().getFace(stack);
                Component blockName = ItemInit.RUNE_MARKING.get().getBlockName(stack);
                if (blockName == null) {
                    blockName = Component.translatable("item.mna.rune_marking.noPosition");
                }

                pGuiGraphics.drawString(
                    this.font,
                    Component.literal(stack.getHoverName().getString()).append(" (").append(blockName).append(")"),
                    (int)(151.0F / textScaleFactor),
                    (int)((8 + 18 * (i - 8)) / textScaleFactor),
                    4210752,
                    false
                );
                if (markPos != null) {
                    pGuiGraphics.drawString(
                        this.font,
                        markPos.toShortString() + (markFace != null ? " (" + markFace.getName() + ")" : ""),
                        (int)(151.0F / textScaleFactor),
                        (int)((15 + 18 * (i - 8)) / textScaleFactor),
                        4210752,
                        false
                    );
                }
            }
        }

        pGuiGraphics.pose().popPose();
    }

    @Override
    public ResourceLocation texture() {
        return GuiTextures.Items.BOOK_MARKS;
    }

    @Override
    public String name() {
        return "Book of Marks";
    }

    protected void init() {
        super.init();
        ManaAndArtifice.instance.proxy.playSingleSound(SFX.Gui.BOOK_OPEN);
    }

    public void onClose() {
        ManaAndArtifice.instance.proxy.playSingleSound(SFX.Gui.BOOK_CLOSE);
        super.onClose();
    }
}
