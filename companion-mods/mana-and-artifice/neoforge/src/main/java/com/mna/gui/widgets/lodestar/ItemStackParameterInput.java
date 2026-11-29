package com.mna.gui.widgets.lodestar;

import com.mna.ManaAndArtifice;
import com.mna.api.entities.construct.ai.parameter.ConstructAITaskParameter;
import com.mna.api.entities.construct.ai.parameter.ConstructTaskItemStackParameter;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag.Default;

public class ItemStackParameterInput extends LodestarParameter<ItemStack> {
    public static final int V = 110;

    public ItemStackParameterInput(boolean lowTier, int x, int y, OnPress pressHandler, Component tooltip) {
        super(lowTier, x, y, 110, ItemStack.EMPTY, pressHandler, tooltip);
    }

    public ItemStackParameterInput(boolean lowTier, int x, int y, ItemStack defaultValue, OnPress pressHandler, Component tooltip) {
        super(lowTier, x, y, 110, defaultValue, pressHandler, tooltip);
    }

    @Override
    public void renderWidget(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        super.renderWidget(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        pGuiGraphics.renderItem(this.value, this.getX() + 19, this.getY() + 3);
    }

    @Override
    public void saveTo(ConstructAITaskParameter param) {
        if (param instanceof ConstructTaskItemStackParameter && this.value != null) {
            ((ConstructTaskItemStackParameter)param).setStack(this.value);
        }
    }

    @Override
    public void loadFrom(ConstructAITaskParameter param) {
        if (param instanceof ConstructTaskItemStackParameter) {
            this.value = ((ConstructTaskItemStackParameter)param).getStack();
        }
    }

    public void onClick(double mouseX, double mouseY) {
        this.setValue(this.getCursorHeldItem().copy());
        super.onClick(mouseX, mouseY);
    }

    @Override
    public List<Component> getTooltipItems() {
        List<Component> baseTT = super.getTooltipItems();
        if (!this.value.isEmpty()) {
            baseTT.add(Component.literal(" "));
            baseTT.add(this.value.getHoverName());
            this.value.getItem().appendHoverText(this.value, net.minecraft.world.item.Item.TooltipContext.of(ManaAndArtifice.instance.proxy.getClientWorld()), baseTT, Default.NORMAL);
        }

        return baseTT;
    }
}
