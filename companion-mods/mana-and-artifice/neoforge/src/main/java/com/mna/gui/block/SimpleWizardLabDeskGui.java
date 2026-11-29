package com.mna.gui.block;

import com.mna.ManaAndArtifice;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.PowerStatus;
import com.mna.gui.GuiTextures;
import com.mna.gui.containers.block.SimpleWizardLabContainer;
import com.mna.network.ClientMessageDispatcher;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

public abstract class SimpleWizardLabDeskGui<T extends SimpleWizardLabContainer<?, ?>> extends AbstractContainerScreen<T> {
    protected SheetImageButton goButton;
    protected final int WHITE = ARGB32.color(255, 255, 255, 255);
    protected ArrayList<Component> tooltip;

    public SimpleWizardLabDeskGui(T screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 256;
        this.imageHeight = 170;
        this.tooltip = new ArrayList<>();
    }

    protected Pair<Integer, Integer> goButtonPos() {
        return new Pair(8, 82);
    }

    protected Pair<Integer, Integer> goButtonUV() {
        return new Pair(0, 228);
    }

    protected Pair<Integer, Integer> goButtonSize() {
        return new Pair(25, 14);
    }

    protected int goButtonHoverOffset() {
        return 14;
    }

    protected ResourceLocation goButtonTexture() {
        return this.texture();
    }

    protected void addTooltipLine(Component line) {
        this.tooltip.add(line);
    }

    protected void init() {
        super.init();
        this.goButton = new SheetImageButton(
            this.leftPos + (Integer)this.goButtonPos().getFirst(),
            this.topPos + (Integer)this.goButtonPos().getSecond(),
            (Integer)this.goButtonSize().getFirst(),
            (Integer)this.goButtonSize().getSecond(),
            (Integer)this.goButtonUV().getFirst(),
            (Integer)this.goButtonUV().getSecond(),
            this.goButtonHoverOffset(),
            this.goButtonTexture(),
            b -> {
                ((SimpleWizardLabContainer)this.menu).clickMenuButton(this.minecraft.player, 0);
                this.minecraft.gameMode.handleInventoryButtonClick(((SimpleWizardLabContainer)this.menu).containerId, 0);
            }
        );
        this.addRenderableWidget(this.goButton);
    }

    public void render(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.goButton.active = ((SimpleWizardLabContainer)this.menu).canActivate();
        this.goButton.visible = this.goButton.active;
        this.tooltip.clear();
        super.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(pGuiGraphics, mouseX, mouseY);
        if (this.tooltip.size() > 0) {
            pGuiGraphics.renderTooltip(this.font, this.tooltip, Optional.empty(), mouseX, mouseY);
        }

        if (ManaAndArtifice.instance.proxy.getGameTicks() % 20L == 0L) {
            ClientMessageDispatcher.sendRequestWellspringNetworkSyncMessage(false);
        }
    }

    protected boolean cursorIsWithin(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= this.leftPos + x && mouseX <= this.leftPos + x + w && mouseY >= this.topPos + y && mouseY <= this.topPos + y + h;
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int mouesX, int mouseY) {
        if (((SimpleWizardLabContainer)this.menu).getXPCost() > 0) {
            Player player = ManaAndArtifice.instance.proxy.getClientPlayer();
            if (player.totalExperience < ((SimpleWizardLabContainer)this.menu).getXPCost() && !player.isCreative()) {
                pGuiGraphics.drawString(
                    this.font,
                    Component.translatable(
                        "gui.mna.wizard_lab.xp_insufficient", new Object[]{((SimpleWizardLabContainer)this.menu).getXPCost(), player.totalExperience}
                    ),
                    0,
                    -9,
                    this.WHITE,
                    false
                );
            } else {
                pGuiGraphics.drawString(
                    this.font,
                    Component.translatable("gui.mna.wizard_lab.xp_cost", new Object[]{((SimpleWizardLabContainer)this.menu).getXPCost(), player.totalExperience}),
                    0,
                    -9,
                    this.WHITE,
                    false
                );
            }
        }
    }

    protected void renderPowerConsumeStatusIcon(GuiGraphics pGuiGraphics, int mouseX, int mouseY, int x, int y, Affinity affinity, PowerStatus status) {
        switch (status) {
            case NO_POWER:
                pGuiGraphics.blit(GuiTextures.Widgets.WIDGETS, x, y, 120.0F, 88.0F, 8, 8, 128, 128);
                if (this.cursorIsWithin(mouseX, mouseY, x - this.leftPos, y - this.topPos, 8, 8)) {
                    this.tooltip.add(Component.translatable("gui.mna.wizard_lab.no_power", new Object[]{affinity}).withStyle(ChatFormatting.RED));
                }
                break;
            case NOT_REQUESTING:
                pGuiGraphics.blit(GuiTextures.Widgets.WIDGETS, x, y, 120.0F, 96.0F, 8, 8, 128, 128);
                if (this.cursorIsWithin(mouseX, mouseY, x - this.leftPos, y - this.topPos, 8, 8)) {
                    this.tooltip.add(Component.translatable("gui.mna.wizard_lab.not_requesting").withStyle(ChatFormatting.GRAY));
                }
                break;
            case SUPPLIED:
                pGuiGraphics.blit(GuiTextures.Widgets.WIDGETS, x, y, 120.0F, 104.0F, 8, 8, 128, 128);
                if (this.cursorIsWithin(mouseX, mouseY, x - this.leftPos, y - this.topPos, 8, 8)) {
                    this.tooltip.add(Component.translatable("gui.mna.wizard_lab.supplied", new Object[]{affinity}).withStyle(ChatFormatting.GREEN));
                }
                break;
            case NO_CONDUIT:
                pGuiGraphics.blit(GuiTextures.Widgets.WIDGETS, x, y, 120.0F, 112.0F, 8, 8, 128, 128);
                if (this.cursorIsWithin(mouseX, mouseY, x - this.leftPos, y - this.topPos, 8, 8)) {
                    this.tooltip.add(Component.translatable("gui.mna.wizard_lab.conduit_missing", new Object[]{affinity}).withStyle(ChatFormatting.RED));
                }
                break;
            case PARTIAL:
                pGuiGraphics.blit(GuiTextures.Widgets.WIDGETS, x, y, 120.0F, 120.0F, 8, 8, 128, 128);
                if (this.cursorIsWithin(mouseX, mouseY, x - this.leftPos, y - this.topPos, 8, 8)) {
                    this.tooltip.add(Component.translatable("gui.mna.wizard_lab.supplied_partial", new Object[]{affinity}).withStyle(ChatFormatting.YELLOW));
                }
        }
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        pGuiGraphics.blit(this.texture(), i, j, 0, 0, this.imageWidth, this.imageHeight);
    }

    protected abstract ResourceLocation texture();
}
