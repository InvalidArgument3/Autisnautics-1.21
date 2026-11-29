package com.mna.gui.radial.components;

import com.mna.gui.radial.GenericRadialMenu;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag.Default;

public class ItemStackRadialMenuItem extends TextRadialMenuItem {
    private final ItemStack stack;
    private final boolean forceSimpleTooltip;

    public ItemStack getStack() {
        return this.stack;
    }

    public ItemStackRadialMenuItem(GenericRadialMenu owner, ItemStack stack, Component altText) {
        this(owner, stack, altText, true);
    }

    public ItemStackRadialMenuItem(GenericRadialMenu owner, ItemStack stack, Component altText, boolean simpleTooltip) {
        super(owner, altText, Integer.MAX_VALUE);
        this.stack = stack;
        this.forceSimpleTooltip = simpleTooltip;
    }

    @Override
    public void draw(DrawingContext context) {
        if (this.stack.getCount() > 0) {
            context.guiGraphics.renderItem(this.stack, (int)context.x - 8, (int)context.y - 8);
        } else {
            super.draw(context);
        }
    }

    @Override
    public void drawTooltips(DrawingContext context) {
        if (this.stack.getCount() > 0) {
            Minecraft mc = Minecraft.getInstance();
            List<Component> tooltipLines = this.stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(net.minecraft.client.Minecraft.getInstance().level), mc.player, mc.options.advancedItemTooltips ? Default.ADVANCED : Default.NORMAL);
            if (this.forceSimpleTooltip) {
                if (this.stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
                    tooltipLines = Arrays.asList(this.stack.getHoverName());
                } else {
                    tooltipLines = Arrays.asList(Component.translatable(this.stack.getDescriptionId()));
                }
            }

            context.guiGraphics.renderTooltip(mc.font, tooltipLines, this.stack.getTooltipImage(), (int)context.x, (int)context.y);
        } else {
            super.drawTooltips(context);
        }
    }
}
