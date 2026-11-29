package com.mna.gui.widgets;

import com.mna.tools.render.GuiRenderUtils;
import net.minecraft.client.gui.GuiGraphics;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class BorderedImageButton extends SheetImageButton {
    private boolean renderBorder = false;

    public BorderedImageButton(int pX, int pY, int pWidth, int pHeight, int pXTexStart, int pYTexStart, ResourceLocation pResourceLocation, OnPress pOnPress) {
        this(pX, pY, pWidth, pHeight, pXTexStart, pYTexStart, pHeight, pResourceLocation, 256, 256, pOnPress);
    }

    public BorderedImageButton(
        int pX, int pY, int pWidth, int pHeight, int pXTexStart, int pYTexStart, int pYDiffTex, ResourceLocation pResourceLocation, OnPress pOnPress
    ) {
        this(pX, pY, pWidth, pHeight, pXTexStart, pYTexStart, pYDiffTex, pResourceLocation, 256, 256, pOnPress);
    }

    public BorderedImageButton(
        int pX,
        int pY,
        int pWidth,
        int pHeight,
        int pXTexStart,
        int pYTexStart,
        int pYDiffTex,
        ResourceLocation pResourceLocation,
        int pTextureWidth,
        int pTextureHeight,
        OnPress pOnPress
    ) {
        this(pX, pY, pWidth, pHeight, pXTexStart, pYTexStart, pYDiffTex, pResourceLocation, pTextureWidth, pTextureHeight, pOnPress, Component.empty());
    }

    public BorderedImageButton(
        int pX,
        int pY,
        int pWidth,
        int pHeight,
        int pXTexStart,
        int pYTexStart,
        int pYDiffTex,
        ResourceLocation pResourceLocation,
        int pTextureWidth,
        int pTextureHeight,
        OnPress pOnPress,
        Component pMessage
    ) {
        super(pX, pY, pWidth, pHeight, pXTexStart, pYTexStart, pYDiffTex, pResourceLocation, pTextureWidth, pTextureHeight, pOnPress, pMessage);
    }

    public BorderedImageButton setBorder(boolean border) {
        this.renderBorder = border;
        return this;
    }

    public void renderWidget(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        super.renderWidget(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        if (this.renderBorder) {
            GuiRenderUtils.renderSilverSpellBorder(pGuiGraphics, this.getX(), this.getY(), this.width, this.height);
        }
    }
}
