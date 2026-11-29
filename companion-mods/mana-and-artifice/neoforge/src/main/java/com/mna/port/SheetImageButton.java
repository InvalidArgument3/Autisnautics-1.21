package com.mna.port;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.20.1-shaped image button.
 *
 * <p>1.21.1's {@code ImageButton} draws {@code WidgetSprites} from a sprite atlas instead of a region
 * of a texture sheet, so the mod's ~40 call sites (x/y/w/h, u/v, y-step, sheet, sheet size, onPress,
 * message) get this widget instead, which blits the sheet the same way the old button did.
 */
public class SheetImageButton extends Button {

    protected final ResourceLocation texture;
    private final int xTexStart;
    private final int yTexStart;
    private final int yDiffTex;
    private final int textureWidth;
    private final int textureHeight;

    public SheetImageButton(int x, int y, int width, int height, int xTexStart, int yTexStart, int yDiffTex,
                            ResourceLocation texture, int textureWidth, int textureHeight,
                            OnPress onPress, Component message) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.texture = texture;
        this.xTexStart = xTexStart;
        this.yTexStart = yTexStart;
        this.yDiffTex = yDiffTex;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }

    /** 1.20.1 variant without explicit sheet size or message (sheet assumed 256x256). */
    public SheetImageButton(int x, int y, int width, int height, int xTexStart, int yTexStart, int yDiffTex,
                            ResourceLocation texture, OnPress onPress) {
        this(x, y, width, height, xTexStart, yTexStart, yDiffTex, texture, 256, 256, onPress, Component.empty());
    }

    /** 1.20.1 variant with a message but no explicit sheet size. */
    public SheetImageButton(int x, int y, int width, int height, int xTexStart, int yTexStart, int yDiffTex,
                            ResourceLocation texture, OnPress onPress, Component message) {
        this(x, y, width, height, xTexStart, yTexStart, yDiffTex, texture, 256, 256, onPress, message);
    }

    /** Variant where the sheet size precedes the press handler. */
    public SheetImageButton(int x, int y, int width, int height, int xTexStart, int yTexStart, int yDiffTex,
                            ResourceLocation texture, int textureWidth, int textureHeight, OnPress onPress) {
        this(x, y, width, height, xTexStart, yTexStart, yDiffTex, texture, textureWidth, textureHeight, onPress,
                Component.empty());
    }

    /** Variant with the press handler before the sheet size and message. */
    public SheetImageButton(int x, int y, int width, int height, int xTexStart, int yTexStart, int yDiffTex,
                            ResourceLocation texture, OnPress onPress, int textureWidth, int textureHeight,
                            Component message) {
        this(x, y, width, height, xTexStart, yTexStart, yDiffTex, texture, textureWidth, textureHeight, onPress, message);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int v = this.yTexStart;
        if (!this.isActive()) {
            v += this.yDiffTex * 2;
        } else if (this.isHoveredOrFocused()) {
            v += this.yDiffTex;
        }
        graphics.blit(this.texture, this.getX(), this.getY(), this.xTexStart, v,
                this.getWidth(), this.getHeight(), this.textureWidth, this.textureHeight);
    }
}
