package com.mna.gui.widgets.lodestar;

import com.mna.ManaAndArtifice;
import com.mna.api.blocks.DirectionalPoint;
import com.mna.api.entities.construct.ai.parameter.ConstructAITaskParameter;
import com.mna.api.entities.construct.ai.parameter.ConstructTaskAreaParameter;
import com.mna.api.items.IAreaItem;
import com.mna.api.items.IPositionalItem;
import com.mna.items.ItemInit;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag.Default;
import net.minecraft.world.phys.AABB;
import com.mna.port.Nbt;

public class AreaParameterInput extends LodestarParameter<Pair<DirectionalPoint, DirectionalPoint>> {
    public static final int V = 22;
    private ItemStack markRuneA = new ItemStack(ItemInit.RUNE_MARKING.get());
    private ItemStack markRuneB = new ItemStack(ItemInit.RUNE_MARKING.get());

    public AreaParameterInput(boolean lowTier, int x, int y, OnPress pressHandler, Component tooltip) {
        super(lowTier, x, y, 22, null, pressHandler, tooltip);
    }

    public AreaParameterInput(boolean lowTier, int x, int y, Pair<DirectionalPoint, DirectionalPoint> defaultValue, OnPress pressHandler, Component tooltip) {
        super(lowTier, x, y, 22, defaultValue, pressHandler, tooltip);
    }

    @Override
    public void renderWidget(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        super.renderWidget(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        if (Nbt.hasTag(this.markRuneA)) {
            pGuiGraphics.renderItem(this.markRuneA, this.getX() + 19, this.getY() + 3);
        }

        if (Nbt.hasTag(this.markRuneB)) {
            pGuiGraphics.renderItem(this.markRuneB, this.getX() + 37, this.getY() + 3);
        }
    }

    @Override
    public void saveTo(ConstructAITaskParameter param) {
        if (param instanceof ConstructTaskAreaParameter point && this.value != null) {
            point.setPoints((DirectionalPoint)this.value.getFirst(), (DirectionalPoint)this.value.getSecond());
        }
    }

    @Override
    public void loadFrom(ConstructAITaskParameter param) {
        if (param instanceof ConstructTaskAreaParameter) {
            this.value = ((ConstructTaskAreaParameter)param).getPoints();
            if (this.value != null) {
                if (this.value.getFirst() != null) {
                    ItemInit.RUNE_MARKING.get().setLocation(this.markRuneA, (DirectionalPoint)this.value.getFirst());
                } else {
                    Nbt.setTag(this.markRuneA, null);
                }

                if (this.value.getSecond() != null) {
                    ItemInit.RUNE_MARKING.get().setLocation(this.markRuneB, (DirectionalPoint)this.value.getSecond());
                } else {
                    Nbt.setTag(this.markRuneB, null);
                }
            }
        }
    }

    public void onClick(double mouseX, double mouseY) {
        ItemStack carried = this.getCursorHeldItem();
        if (!carried.isEmpty() && carried.getItem() instanceof IAreaItem<?> areaItem) {
            AABB bounds = areaItem.getBounds(carried);
            DirectionalPoint a = new DirectionalPoint(new BlockPos((int)bounds.minX, (int)bounds.minY, (int)bounds.minZ), Direction.UP, null, null);
            DirectionalPoint b = new DirectionalPoint(new BlockPos((int)bounds.maxX, (int)bounds.maxY, (int)bounds.maxZ), Direction.UP, null, null);
            ItemInit.RUNE_MARKING.get().setLocation(this.markRuneA, a);
            ItemInit.RUNE_MARKING.get().setLocation(this.markRuneB, b);
            this.setValue(new Pair(a, b));
        } else {
            ItemStack slotItem = this.getSlotItemFromClick(mouseX, mouseY);
            if (!slotItem.isEmpty()) {
                if (!carried.isEmpty() && carried.getItem() instanceof IPositionalItem) {
                    ItemInit.RUNE_MARKING.get().copyPositionFrom(carried, slotItem);
                } else {
                    Nbt.setTag(slotItem, null);
                }

                if (Nbt.hasTag(this.markRuneA) && Nbt.hasTag(this.markRuneB)) {
                    this.setValue(
                        new Pair(
                            ItemInit.RUNE_MARKING.get().getDirectionalPoint(this.markRuneA), ItemInit.RUNE_MARKING.get().getDirectionalPoint(this.markRuneB)
                        )
                    );
                } else {
                    DirectionalPoint a = null;
                    DirectionalPoint b = null;
                    if (Nbt.hasTag(this.markRuneA)) {
                        a = ItemInit.RUNE_MARKING.get().getDirectionalPoint(this.markRuneA);
                    }

                    if (Nbt.hasTag(this.markRuneB)) {
                        b = ItemInit.RUNE_MARKING.get().getDirectionalPoint(this.markRuneB);
                    }

                    this.setValue(new Pair(a, b));
                }

                super.onClick(mouseX, mouseY);
            }
        }
    }

    private ItemStack getSlotItemFromClick(double mouseX, double mouseY) {
        int padding = 16;
        if (mouseX < this.getX() + padding) {
            return ItemStack.EMPTY;
        } else {
            return mouseX < this.getX() + padding + (this.width - padding) / 2 ? this.markRuneA : this.markRuneB;
        }
    }

    @Override
    public List<Component> getTooltipItems() {
        List<Component> baseTT = super.getTooltipItems();
        baseTT.add(Component.literal(" "));
        ItemInit.RUNE_MARKING.get().appendHoverText(this.markRuneA, net.minecraft.world.item.Item.TooltipContext.of(ManaAndArtifice.instance.proxy.getClientWorld()), baseTT, Default.NORMAL);
        baseTT.add(Component.literal("-------"));
        ItemInit.RUNE_MARKING.get().appendHoverText(this.markRuneB, net.minecraft.world.item.Item.TooltipContext.of(ManaAndArtifice.instance.proxy.getClientWorld()), baseTT, Default.NORMAL);
        return baseTT;
    }
}
