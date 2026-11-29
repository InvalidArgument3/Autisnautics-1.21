package com.mna.gui.widgets;

import com.mna.ManaAndArtifice;
import com.mna.api.tools.MATags;
import com.mna.gui.GuiTextures;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag.Default;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ReagentList extends ObjectSelectionList<ReagentList.ReagentListEntry> {
    private boolean _scrolling = false;
    private boolean fullTooltip = false;
    private final Font font;
    private final Consumer<Component> tooltipFunction;

    public ReagentList(int screenLeft, int screenTop, int x, int y, int width, int height, @Nullable Consumer<Component> tooltipFunction) {
        super(Minecraft.getInstance(), width, height, screenTop + y, 16);
        this.setRenderHeader(false, 24);
        this.setX(screenLeft + x);
        Minecraft mc = Minecraft.getInstance();
        this.font = mc.font;
        this.tooltipFunction = tooltipFunction;
        this.clear();
    }

    public void setFullTooltip(boolean fullTooltip) {
        this.fullTooltip = fullTooltip;
    }

    public void clear() {
        this.clearEntries();
    }

    public void reInit(Collection<ItemStack> stacks) {
        this.clear();
        if (stacks != null) {
            this.addIconsForAll(stacks.stream().map(is -> {
                ArrayList<ItemStack> mappedCollection = new ArrayList<>();
                mappedCollection.add(is);
                return mappedCollection;
            }).collect(Collectors.toList()));
        }
    }

    public void reInit(HashMap<ResourceLocation, Integer> stacks) {
        this.clear();
        if (stacks != null) {
            Collection<List<ItemStack>> collections = new ArrayList<>();
            stacks.entrySet().forEach(e -> {
                ArrayList<ItemStack> collectedStacks = new ArrayList<>();
                List<Item> items = MATags.smartLookupItem(e.getKey());
                if (items != null && items.size() != 0) {
                    items.forEach(i -> collectedStacks.add(new ItemStack(i, e.getValue())));
                    collections.add(collectedStacks);
                }
            });
            this.addIconsForAll(collections);
        }
    }

    private void addIconsForAll(Collection<List<ItemStack>> stacks) {
        ArrayList<List<ItemStack>> segment = new ArrayList<>();

        for (List<ItemStack> part : stacks) {
            segment.add(part);
            int segmentWidth = (segment.size() + 1) * 8 + 15;
            if (segmentWidth >= this.width) {
                this.addEntry(new ReagentList.ReagentListEntry(segment));
                segment.clear();
            }
        }

        if (segment.size() > 0) {
            this.addEntry(new ReagentList.ReagentListEntry(segment));
        }
    }

    @Override
    public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        int scrollBarStartX = this.getScrollbarPosition();
        pGuiGraphics.enableScissor(this.getX(), this.getY(), this.getRight(), this.getBottom());
        this.renderListItems(pGuiGraphics, mouseX, mouseY, partialTicks);
        if (this.getMaxScroll() > 0) {
            int scrollBarHeight = 20;
            int top = (int)this.getScrollAmount() * (this.getBottom() - this.getY() - scrollBarHeight) / this.getMaxScroll() + this.getY();
            if (top < this.getY()) {
                top = this.getY();
            }

            pGuiGraphics.blit(GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS, scrollBarStartX, top, 25.0F, 20.0F, 4, scrollBarHeight, 128, 128);
        }

        pGuiGraphics.disableScissor();
    }

    @Nullable
    protected final ReagentList.ReagentListEntry getEntryAtPos(double mouseX, double mouseY) {
        int lowerXBound = this.getRowLeft();
        int upperXBound = lowerXBound + this.getRowWidth();
        int adjustedY = Mth.floor(mouseY - this.getY()) + (int)this.getScrollAmount();
        int index = adjustedY / this.itemHeight;
        return index >= 0 && adjustedY >= 0 && index < this.getItemCount() && mouseX < this.getScrollbarPosition() && mouseX >= lowerXBound && mouseX <= upperXBound
            ? (ReagentList.ReagentListEntry)this.children().get(index)
            : null;
    }

    protected int getScrollbarPosition() {
        return this.getRowLeft() + this.getRowWidth() - 4;
    }

    protected int getRowTop(int p_getRowTop_1_) {
        return this.getY() - (int)this.getScrollAmount() + p_getRowTop_1_ * this.itemHeight - 4;
    }

    public int getRowLeft() {
        return this.getX();
    }

    public int getRowWidth() {
        return this.width;
    }

    protected void updateScrollingState(double p_updateScrollingState_1_, double p_updateScrollingState_3_, int p_updateScrollingState_5_) {
        super.updateScrollingState(p_updateScrollingState_1_, p_updateScrollingState_3_, p_updateScrollingState_5_);
        this._scrolling = p_updateScrollingState_5_ == 0 && p_updateScrollingState_1_ >= this.getScrollbarPosition() && p_updateScrollingState_1_ < this.getScrollbarPosition() + 6;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.updateScrollingState(mouseX, mouseY, button);
        if (!this.isMouseOver(mouseX, mouseY)) {
            return false;
        } else if (button == 0) {
            this.setDragging(true);
            return true;
        } else {
            return this._scrolling;
        }
    }

    public int getMaxScroll() {
        return Math.max(0, this.getMaxPosition() - (this.getBottom() - this.getY() - 4));
    }

    public void setSelected(@Nullable ReagentList.ReagentListEntry selected) {
        super.setSelected(selected);
    }

    public boolean isScrolling() {
        return this._scrolling;
    }

    public class ReagentListEntry extends ObjectSelectionList.Entry<ReagentList.ReagentListEntry> {
        private Collection<List<ItemStack>> stacks;
        private int spacing = 10;

        public ReagentListEntry(Collection<List<ItemStack>> parts) {
            this.stacks = new ArrayList<>(parts);
        }

        public void render(
            GuiGraphics pGuiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean isHovered, float p_render_9_
        ) {
            int i = 0;
            float scale = 0.5F;
            pGuiGraphics.pose().pushPose();
            pGuiGraphics.pose().scale(scale, scale, scale);

            for (List<ItemStack> stackList : this.stacks) {
                if (stackList != null && stackList.size() != 0) {
                    int stackIndex = (int)(ManaAndArtifice.instance.proxy.getClientWorld().getGameTime() / 20L) % Math.max(stackList.size(), 1);
                    ItemStack stack = stackList.get(stackIndex);
                    if (!stack.isEmpty()) {
                        int x = (int)((5 + left + i++ * this.spacing) / scale);
                        int y = (int)((top + 8) / scale);
                        pGuiGraphics.renderItem(stack, x, y);
                        String str = String.format("%d", stack.getCount());
                        pGuiGraphics.pose().pushPose();
                        pGuiGraphics.pose().translate(0.0F, 0.0F, 500.0F);
                        pGuiGraphics.drawString(ReagentList.this.font, str, x + 14 - ReagentList.this.font.width(str) / 2, y + 8, 16777215, false);
                        pGuiGraphics.pose().popPose();
                        boolean isOverMe = ReagentList.this.getEntryAtPos(mouseX, mouseY) == this;
                        if (this.isMouseOver(mouseX, mouseY)
                            && isOverMe
                            && mouseX >= x * scale
                            && mouseX <= (x + this.spacing + 5) * scale
                            && ReagentList.this.tooltipFunction != null) {
                            if (ReagentList.this.fullTooltip) {
                                Minecraft mc = Minecraft.getInstance();
                                stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(net.minecraft.client.Minecraft.getInstance().level), mc.player, Default.NORMAL).forEach(ReagentList.this.tooltipFunction);
                            } else {
                                ReagentList.this.tooltipFunction.accept(Component.translatable(stack.getDescriptionId()));
                            }
                        }
                    }
                }
            }

            pGuiGraphics.pose().popPose();
        }

        public boolean mouseClicked(double p_mouseClicked_1_, double p_mouseClicked_3_, int p_mouseClicked_5_) {
            return true;
        }

        public Component getNarration() {
            return Component.translatable("narrator.select", new Object[]{""});
        }
    }
}
