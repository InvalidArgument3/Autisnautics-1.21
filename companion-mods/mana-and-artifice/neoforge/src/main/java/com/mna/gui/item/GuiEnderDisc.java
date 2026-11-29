package com.mna.gui.item;

import com.mna.gui.GuiTextures;
import com.mna.gui.base.GuiJEIDisable;
import com.mna.gui.containers.item.ContainerEnderDisc;
import com.mna.items.ItemInit;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.ItemHelper;

public class GuiEnderDisc extends GuiJEIDisable<ContainerEnderDisc> {
    private int[] rune_indices = new int[8];
    private int remove_index_hover = -1;
    private ArrayList<GuiEnderDisc.EnderDiscTabButton> index_buttons;
    EditBox nameBox;
    Component nameValue;
    ItemStack dragStack = ItemStack.EMPTY;
    private ItemStack[] rune_stacks = new ItemStack[]{
        new ItemStack(Items.AIR),
        new ItemStack(ItemInit.STONE_RUNE_BLACK.get()),
        new ItemStack(ItemInit.STONE_RUNE_BLUE.get()),
        new ItemStack(ItemInit.STONE_RUNE_BROWN.get()),
        new ItemStack(ItemInit.STONE_RUNE_CYAN.get()),
        new ItemStack(ItemInit.STONE_RUNE_GRAY.get()),
        new ItemStack(ItemInit.STONE_RUNE_GREEN.get()),
        new ItemStack(ItemInit.STONE_RUNE_LIGHT_BLUE.get()),
        new ItemStack(ItemInit.STONE_RUNE_LIGHT_GRAY.get()),
        new ItemStack(ItemInit.STONE_RUNE_LIME.get()),
        new ItemStack(ItemInit.STONE_RUNE_MAGENTA.get()),
        new ItemStack(ItemInit.STONE_RUNE_ORANGE.get()),
        new ItemStack(ItemInit.STONE_RUNE_PINK.get()),
        new ItemStack(ItemInit.STONE_RUNE_PURPLE.get()),
        new ItemStack(ItemInit.STONE_RUNE_RED.get()),
        new ItemStack(ItemInit.STONE_RUNE_WHITE.get()),
        new ItemStack(ItemInit.STONE_RUNE_YELLOW.get())
    };

    public GuiEnderDisc(ContainerEnderDisc screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 255;
        this.imageHeight = 191;
    }

    protected void init() {
        super.init();
        this.index_buttons = new ArrayList<>();
        int x = this.leftPos;
        int y = this.topPos;
        x = this.leftPos + 92;
        y = this.topPos + 124;

        for (int i = 0; i < 8; i++) {
            this.addIndexButton(x, y, i);
            x += 20;
        }

        this.addRenderableWidget(
            new GuiEnderDisc.EnderDiscDimensionButton(
                this.leftPos + 61, this.topPos + 142, btn -> this.minecraft.gameMode.handleInventoryButtonClick(((ContainerEnderDisc)this.menu).containerId, 0)
            )
        );
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 141, this.topPos + 40, this.rune_stacks[12], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 161, this.topPos + 40, this.rune_stacks[3], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 181, this.topPos + 40, this.rune_stacks[14], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 201, this.topPos + 40, this.rune_stacks[11], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 221, this.topPos + 40, this.rune_stacks[16], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 131, this.topPos + 60, this.rune_stacks[10], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 151, this.topPos + 60, this.rune_stacks[15], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 171, this.topPos + 60, this.rune_stacks[8], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 191, this.topPos + 60, this.rune_stacks[5], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 211, this.topPos + 60, this.rune_stacks[1], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 231, this.topPos + 60, this.rune_stacks[9], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 141, this.topPos + 80, this.rune_stacks[13], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 161, this.topPos + 80, this.rune_stacks[2], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 181, this.topPos + 80, this.rune_stacks[7], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 201, this.topPos + 80, this.rune_stacks[4], this::onGlyphButtonClicked));
        this.addRenderableWidget(new GuiEnderDisc.GlyphButton(this.leftPos + 221, this.topPos + 80, this.rune_stacks[6], this::onGlyphButtonClicked));
        this.addRenderableWidget(new SheetImageButton(this.leftPos + 84, this.topPos + 161, 7, 7, 249, 242, 7, GuiTextures.Items.ENDER_DISC, b -> {
            ResourceLocation empty = BuiltInRegistries.ITEM.getKey(Items.AIR);

            for (int ix = 0; ix < 8; ix++) {
                ((ContainerEnderDisc)this.menu).setPattern(empty, ix);
            }

            this.setCurPattern(((ContainerEnderDisc)this.menu).getCurPatternIndex());
        }));
        this.nameBox = new EditBox(this.minecraft.font, this.leftPos + 98, this.topPos + 146, 144, 16, this.nameValue);
        this.nameBox.setMaxLength(23);
        this.nameBox.setResponder(this::patternNameChanged);
        this.setCurPattern(((ContainerEnderDisc)this.menu).getCurPatternIndex());
        this.nameBox.setValue(((ContainerEnderDisc)this.menu).getCurPatternName());
        this.addRenderableWidget(this.nameBox);
        this.nameBox.setCanLoseFocus(false);
        this.nameBox.setFocused(true);
        this.setFocused(this.nameBox);
    }

    public void onGlyphButtonClicked(Button button) {
        if (button instanceof GuiEnderDisc.GlyphButton gb) {
            ItemStack stack = gb.getStack();
            this.dragStack = stack.copy();
        }
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.onClose();
            return true;
        } else if (this.nameBox.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        } else {
            return this.nameBox.isFocused() && this.nameBox.isVisible() && keyCode != 256 ? true : super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.remove_index_hover != -1) {
            ResourceLocation empty = BuiltInRegistries.ITEM.getKey(Items.AIR);
            if (!((ContainerEnderDisc)this.menu).getCurPattern().get(this.remove_index_hover).equals(empty)) {
                ((ContainerEnderDisc)this.menu).setPattern(empty, this.remove_index_hover);
                this.setCurPattern(((ContainerEnderDisc)this.menu).getCurPatternIndex());
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
        }

        if (button == 1 && this.nameBox.isMouseOver(mouseX, mouseY)) {
            this.nameBox.setValue("");
        }

        super.mouseClicked(mouseX, mouseY, button);
        this.setFocused(this.nameBox);
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!this.dragStack.isEmpty()) {
            if (mouseY - this.topPos >= 167.0 && mouseY - this.topPos <= 183.0) {
                int index = (int)Math.floor(mouseX - this.leftPos - 100.0) / 18;
                if (index >= 0 && index < 8) {
                    ((ContainerEnderDisc)this.menu).setPattern(BuiltInRegistries.ITEM.getKey(Items.AIR), index);
                    this.setCurPattern(((ContainerEnderDisc)this.menu).getCurPatternIndex());
                }
            }

            this.children()
                .forEach(
                    child -> {
                        if (child instanceof GuiEnderDisc.GlyphButton
                            && child.isMouseOver(mouseX, mouseY)
                            && ((GuiEnderDisc.GlyphButton)child).getStack().getItem() == this.dragStack.getItem()) {
                            int indexx = 0;

                            while (indexx < this.rune_indices.length && this.rune_indices[indexx] != 0) {
                                indexx++;
                            }

                            ((ContainerEnderDisc)this.menu).setPattern(BuiltInRegistries.ITEM.getKey(this.dragStack.getItem()), indexx);
                            this.setCurPattern(((ContainerEnderDisc)this.menu).getCurPatternIndex());
                        }
                    }
                );
            this.dragStack = ItemStack.EMPTY;
        }

        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void patternNameChanged(String newName) {
        ((ContainerEnderDisc)this.menu).setName(newName);
    }

    private void setCurPattern(int index) {
        ((ContainerEnderDisc)this.menu).changePatternIndex(index);
        ArrayList<ResourceLocation> curPattern = ((ContainerEnderDisc)this.menu).getCurPattern();

        for (int i = 0; i < this.rune_indices.length && curPattern.size() > i; i++) {
            ResourceLocation rLoc = curPattern.get(i);
            int count = 0;

            for (ItemStack stack : this.rune_stacks) {
                if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(rLoc)) {
                    this.rune_indices[i] = count;
                    break;
                }

                count++;
            }
        }

        this.index_buttons.get(index).setHighlighted(true);
        this.nameBox.setValue(((ContainerEnderDisc)this.menu).getCurPatternName());
    }

    private void addIndexButton(int x, int y, int index) {
        this.index_buttons.add((GuiEnderDisc.EnderDiscTabButton)this.addRenderableWidget(new GuiEnderDisc.EnderDiscTabButton(x, y, 18 * index, 220, b -> {
            this.setCurPattern(index);
            this.index_buttons.forEach(ib -> ib.setHighlighted(b == ib));
        }, String.format("%d", index + 1))));
    }

    public void render(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        if (!this.dragStack.isEmpty()) {
            pGuiGraphics.renderItem(this.dragStack, mouseX - 8, mouseY - 8);
        }
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        pGuiGraphics.blit(GuiTextures.Items.ENDER_DISC, i, j, 0, 0, this.imageWidth, this.imageHeight);
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int mouseX, int mouseY) {
        this.remove_index_hover = -1;

        for (int i = 0; i < this.rune_indices.length; i++) {
            this.renderActiveGlyph(pGuiGraphics, 100 + i * 18, 167, mouseX, mouseY, i);
        }
    }

    private void renderActiveGlyph(GuiGraphics pGuiGraphics, int x, int y, int mouseX, int mouseY, int index) {
        pGuiGraphics.renderItem(this.rune_stacks[this.rune_indices[index]], x, y);
        if (mouseX >= this.leftPos + x && mouseX <= this.leftPos + x + 16 && mouseY >= this.topPos + y && mouseY <= this.topPos + y + 16) {
            this.remove_index_hover = index;
        }
    }

    class EnderDiscDimensionButton extends SheetImageButton {
        private final int v = 244;

        public EnderDiscDimensionButton(int xIn, int yIn, OnPress onPressIn) {
            super(xIn, yIn, 12, 12, 0, 0, 0, GuiTextures.Items.ENDER_DISC, 256, 256, onPressIn, null);
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            int u = 237;
            switch (((ContainerEnderDisc)GuiEnderDisc.this.menu).getCurDimension().toString()) {
                case "mna:dimension_current":
                    u = 189;
                    break;
                case "minecraft:overworld":
                    u = 201;
                    break;
                case "minecraft:the_nether":
                    u = 213;
                    break;
                case "minecraft:the_end":
                    u = 225;
            }

            RenderSystem.enableDepthTest();
            pGuiGraphics.blit(GuiTextures.Items.ENDER_DISC, this.getX(), this.getY(), u, 244.0F, this.width, this.height, 256, 256);
        }
    }

    class EnderDiscTabButton extends SheetImageButton {
        private boolean highlighted = false;
        private String text;
        private final int TEXT_COLOR = ARGB32.color(255, 40, 40, 40);

        public EnderDiscTabButton(int xIn, int yIn, int uIn, int vIn, OnPress onPressIn, String text) {
            super(xIn, yIn, 18, 18, uIn, vIn, 18, GuiTextures.Items.ENDER_DISC, 256, 256, onPressIn);
            this.text = text;
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            super.renderWidget(pGuiGraphics, mouseX, mouseY, partialTicks);
            pGuiGraphics.drawString(
                GuiEnderDisc.this.font,
                this.text,
                (int)(this.getX() + this.width / 2 - GuiEnderDisc.this.font.width(this.text) / 2 + 0.5F),
                (int)(this.getY() + this.height / 2 - 9 / 2 + 0.5F),
                this.TEXT_COLOR,
                false
            );
        }

        public boolean isHoveredOrFocused() {
            return this.highlighted;
        }

        public void setHighlighted(boolean highlighted) {
            this.highlighted = highlighted;
        }
    }

    class GlyphButton extends Button {
        private final ItemStack renderStack;

        public GlyphButton(int x, int y, ItemStack stack, OnPress clickHandler) {
            super(x, y, 16, 16, Component.literal(""), clickHandler, DEFAULT_NARRATION);
            this.renderStack = stack;
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            pGuiGraphics.renderItem(this.renderStack, this.getX(), this.getY());
        }

        public ItemStack getStack() {
            return this.renderStack;
        }
    }
}
