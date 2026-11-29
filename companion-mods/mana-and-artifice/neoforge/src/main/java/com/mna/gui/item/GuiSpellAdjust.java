package com.mna.gui.item;

import com.google.common.collect.UnmodifiableIterator;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.capabilities.IPlayerRoteSpells;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.api.spells.base.IModifiable;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.api.spells.parts.Modifier;
import com.mna.api.spells.parts.Shape;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.playerdata.rote.PlayerRoteSpellsProvider;
import com.mna.gui.GuiTextures;
import com.mna.gui.base.GuiJEIDisable;
import com.mna.gui.block.GuiInscriptionTable;
import com.mna.gui.containers.item.ContainerSpellAdjustments;
import com.mna.gui.widgets.AttributeButton;
import com.mna.gui.widgets.ImageButtonWithAlphaBlend;
import com.mna.gui.widgets.RGBPicker;
import com.mna.network.ClientMessageDispatcher;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.mna.port.capabilities.Opt;

public class GuiSpellAdjust extends GuiJEIDisable<ContainerSpellAdjustments> {
    ArrayList<SheetImageButton> shapeAttributeButtons;
    ArrayList<SheetImageButton> componentAttributeButtons;
    final float textScaleFactor = (Boolean)Minecraft.getInstance().options.forceUnicodeFont.get() ? 1.0F : 0.7F;
    static final int textColor = ARGB32.color(255, 49, 49, 49);
    static final int textColorLight = ARGB32.color(255, 200, 200, 200);
    final int colWidth = 38;
    final int rowHeight = 13;
    final int texSize = 32;
    int spellNameWidth = 1;
    String spellName = "";
    final List<Component> currentTooltip;
    IPlayerRoteSpells playerRote = null;
    IPlayerProgression playerProgression = null;
    RGBPicker color;

    public GuiSpellAdjust(ContainerSpellAdjustments screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 256;
        this.imageHeight = 256;
        this.currentTooltip = new ArrayList<>();
    }

    protected void init() {
        super.init();
        this.playerRote = Opt.of(PlayerRoteSpellsProvider.get(this.minecraft.player)).orElse(null);
        this.playerProgression = Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).orElse(null);
        this.shapeAttributeButtons = new ArrayList<>();
        this.componentAttributeButtons = new ArrayList<>();
        this.spellName = ((ContainerSpellAdjustments)this.menu).getSpellName();
        this.spellNameWidth = this.font.width(this.spellName);
        this.addRenderableWidget(
            new ImageButtonWithAlphaBlend(this.leftPos + 223, this.topPos + 7, 16, 16, 223, 152, 0, GuiTextures.Items.SPELL_VALUES, 256, 256, button -> {
                this.onClose();
                ClientMessageDispatcher.sendRequestOpenSpellNameAndIconGUI();
            })
        );
        int overrideColor = ((ContainerSpellAdjustments)this.menu).getRecipe().getParticleColorOverride();
        this.color = new RGBPicker(this.leftPos + 80, this.topPos + 202, this::adjustSpellColors);
        this.color.setValue(ARGB32.red(overrideColor), ARGB32.green(overrideColor), ARGB32.blue(overrideColor), ARGB32.alpha(overrideColor));
        this.addRenderableWidget(this.color);
        var shapePart = ((ContainerSpellAdjustments)this.menu).getShape();
        this.setupShapeAttributeButtons(shapePart != null ? shapePart.getPart() : null);
        var compPart = ((ContainerSpellAdjustments)this.menu).getComponent();
        this.setupComponentAttributeButtons(compPart != null ? compPart.getPart() : null);
    }

    private void setupShapeAttributeButtons(Shape shape) {
        this.clearAttributeButtons(this.shapeAttributeButtons);
        if (shape != null && !((ContainerSpellAdjustments)this.menu).isTranscribed()) {
            this.setupAttributeButtons(122, 45, this.shapeAttributeButtons, shape);
        }
    }

    private void setupAttributeButtons(int xStart, int yStart, ArrayList<SheetImageButton> addTo, IModifiable<? extends ISpellComponent> modifiable) {
        int count = 0;

        for (UnmodifiableIterator var6 = modifiable.getModifiableAttributes().iterator(); var6.hasNext(); count++) {
            AttributeValuePair attribute = (AttributeValuePair)var6.next();
            boolean attributeModifiable = false;

            for (int i = 0; i < 3; i++) {
                Modifier modifier = ((ContainerSpellAdjustments)this.menu).getModifier(i);
                if (modifier != null && modifier.modifiesType(attribute.getAttribute())) {
                    attributeModifiable = true;
                    break;
                }
            }

            int row = (int)Math.floor(count / 2);
            int col = count % 2;
            int xOffset = xStart + 38 * col;
            int yOffset = yStart + 13 * row;
            if (attributeModifiable) {
                ImageButtonWithAlphaBlend upButton = (ImageButtonWithAlphaBlend)this.addRenderableWidget(
                    new ImageButtonWithAlphaBlend(
                        this.leftPos + xOffset + 2,
                        this.topPos + yOffset - 2,
                        6,
                        3,
                        1,
                        49,
                        0,
                        GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                        128,
                        128,
                        button -> {
                            ((ContainerSpellAdjustments)this.menu)
                                .increaseAttribute(this.minecraft.player, modifiable, attribute.getAttribute(), this.minecraft.level, Screen.hasShiftDown());
                            GuiInscriptionTable.checkAndShowShiftTooltip();
                        }
                    )
                );
                ImageButtonWithAlphaBlend downButton = (ImageButtonWithAlphaBlend)this.addRenderableWidget(
                    new ImageButtonWithAlphaBlend(
                        this.leftPos + xOffset + 2,
                        this.topPos + yOffset + 3,
                        6,
                        3,
                        1,
                        54,
                        0,
                        GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                        128,
                        128,
                        button -> {
                            ((ContainerSpellAdjustments)this.menu)
                                .decreaseAttribute(this.minecraft.player, modifiable, attribute.getAttribute(), this.minecraft.level, Screen.hasShiftDown());
                            GuiInscriptionTable.checkAndShowShiftTooltip();
                        }
                    )
                );
                addTo.add(upButton);
                addTo.add(downButton);
            }

            Point texCoord = GuiTextures.Attribute_Icon_Mappings.get(attribute.getAttribute());
            int blitSize = 8;
            float scaleFactor = blitSize / 52.0F;
            SheetImageButton iconButton = (SheetImageButton)this.addRenderableWidget(
                new AttributeButton(
                    this.leftPos + xOffset - 8,
                    this.topPos + yOffset - 2,
                    blitSize,
                    blitSize,
                    (int)(texCoord.x * scaleFactor),
                    (int)(texCoord.y * scaleFactor),
                    0,
                    GuiTextures.Widgets.ATTRIBUTE_ICONS,
                    (int)(208.0F * scaleFactor),
                    (int)(208.0F * scaleFactor),
                    button -> {},
                    new String[]{attribute.getAttribute().getLocaleKey(), ((ISpellComponent)modifiable).getDescriptionTooltip(attribute.getAttribute())},
                    this::addTooltipLine
                )
            );
            addTo.add(iconButton);
        }
    }

    private void clearAttributeButtons(ArrayList<SheetImageButton> attributeButtons) {
        for (SheetImageButton button : attributeButtons) {
            this.removeWidget(button);
        }

        attributeButtons.clear();
    }

    private void setupComponentAttributeButtons(SpellEffect component) {
        this.clearAttributeButtons(this.componentAttributeButtons);
        if (component != null && !((ContainerSpellAdjustments)this.menu).isTranscribed()) {
            this.setupAttributeButtons(122, 92, this.componentAttributeButtons, component);
        }
    }

    private void adjustSpellColors(Integer[] colors) {
        ((ContainerSpellAdjustments)this.menu).getRecipe().setParticleColorOverride(ARGB32.color(colors[3], colors[0], colors[1], colors[2]));
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return this.color.mouseDragged(mouseX, mouseY, button, deltaX, deltaY) ? true : super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    public void removed() {
        super.removed();
        if (((ContainerSpellAdjustments)this.menu).getRecipe().isValid()) {
            ClientMessageDispatcher.sendSpellAdjustmentMessage(
                ((ContainerSpellAdjustments)this.menu).getRecipe(), ((ContainerSpellAdjustments)this.menu).getHand()
            );
        }
    }

    public void render(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.currentTooltip.clear();
        RenderSystem.enableBlend();
        super.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        if (this.currentTooltip != null) {
            pGuiGraphics.renderTooltip(this.font, this.currentTooltip, Optional.empty(), mouseX, mouseY);
        }

        this.renderTooltip(pGuiGraphics, mouseX, mouseY);
        RenderSystem.disableBlend();
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int mouseX, int mouseY) {
        int xPos = 133;
        int yPos = 45;
        int count = 0;
        int text_y = 12;

        for (FormattedText line : this.font.getSplitter().splitLines(this.spellName, 150, Style.EMPTY)) {
            String textLine = line.getString();
            int snw = this.font.width(textLine);
            pGuiGraphics.drawString(this.font, textLine, this.imageWidth / 2 - snw / 2, text_y, textColor, false);
            text_y += 9;
        }

        ItemStack stack = ((ContainerSpellAdjustments)this.menu).getSpellStack();
        pGuiGraphics.renderItem(stack, 7, 7);
        pGuiGraphics.pose().pushPose();
        pGuiGraphics.pose().scale(0.5F, 0.5F, 0.5F);
        if (((ContainerSpellAdjustments)this.menu).getShape() != null) {
            pGuiGraphics.blit(((ContainerSpellAdjustments)this.menu).getShape().getPart().getGuiIcon(), 150, 88, 0.0F, 0.0F, 64, 64, 64, 64);

            for (UnmodifiableIterator var24 = ((ContainerSpellAdjustments)this.menu).getShape().getContainedAttributes().iterator();
                var24.hasNext();
                count++
            ) {
                Attribute attribute = (Attribute)var24.next();
                int row = (int)Math.floor(count / 2);
                int col = count % 2;
                this.drawAttributeValue(
                    pGuiGraphics, xPos + col * 38, yPos + row * 13, ((ContainerSpellAdjustments)this.menu).getShape().getValueWithoutMultipliers(attribute)
                );
            }
        }

        yPos += 47;
        count = 0;
        if (((ContainerSpellAdjustments)this.menu).getComponent() != null) {
            pGuiGraphics.blit(((ContainerSpellAdjustments)this.menu).getComponent().getPart().getGuiIcon(), 150, 182, 0.0F, 0.0F, 64, 64, 64, 64);

            for (UnmodifiableIterator var25 = ((ContainerSpellAdjustments)this.menu).getComponent().getContainedAttributes().iterator();
                var25.hasNext();
                count++
            ) {
                Attribute attribute = (Attribute)var25.next();
                int row = (int)Math.floor(count / 2);
                int col = count % 2;
                this.drawAttributeValue(
                    pGuiGraphics,
                    xPos + col * 38,
                    yPos + row * 13,
                    ((ContainerSpellAdjustments)this.menu).getComponent().getValueWithoutMultipliers(attribute)
                );
            }
        }

        for (int i = 0; i < 3; i++) {
            Modifier m = ((ContainerSpellAdjustments)this.menu).getModifier(i);
            if (m != null) {
                pGuiGraphics.blit(m.getGuiIcon(), 150 + 74 * i, 276, 0.0F, 0.0F, 64, 64, 64, 64);
            }
        }

        pGuiGraphics.pose().popPose();
        pGuiGraphics.pose().pushPose();
        pGuiGraphics.pose().scale(this.textScaleFactor, this.textScaleFactor, this.textScaleFactor);
        String header = I18n.get("gui.mna.mana_cost", new Object[0]) + ":";
        String manaCost = String.format("%.1f", ((ContainerSpellAdjustments)this.menu).getManaCost(this.minecraft.player));
        String complexityHeader = I18n.get("gui.mna.complexity", new Object[0]) + ":";
        String complexity = String.format(
            "%.1f / %d", ((ContainerSpellAdjustments)this.menu).getComplexity(this.minecraft.player), this.playerProgression.getTierMaxComplexity()
        );
        float manaCostWidth = this.font.width(manaCost) * this.textScaleFactor;
        float headerWidth = this.font.width(header) * this.textScaleFactor;
        float complexityHeaderWidth = this.font.width(complexityHeader) * this.textScaleFactor;
        float complexityWidth = this.font.width(complexity) * this.textScaleFactor;
        float padding = 2.0F;
        float summaryXPos = this.imageWidth / 2 - (complexityHeaderWidth + complexityWidth + padding) / 2.0F;
        float summaryYPos = this.minecraft.options.forceUnicodeFont.get() ? 180.0F : 182.0F;
        pGuiGraphics.drawString(
            this.font, complexityHeader, (int)(summaryXPos / this.textScaleFactor), (int)(summaryYPos / this.textScaleFactor), textColor, false
        );
        summaryXPos += complexityHeaderWidth + padding;
        if (((ContainerSpellAdjustments)this.menu).getComplexity(this.minecraft.player) <= this.playerProgression.getTierMaxComplexity()) {
            pGuiGraphics.drawString(
                this.font, complexity, (int)(summaryXPos / this.textScaleFactor), (int)(summaryYPos / this.textScaleFactor), textColor, false
            );
        } else {
            pGuiGraphics.drawString(
                this.font,
                complexity,
                (int)(summaryXPos / this.textScaleFactor),
                (int)(summaryYPos / this.textScaleFactor),
                ChatFormatting.RED.getColor(),
                false
            );
        }

        summaryXPos = this.imageWidth / 2 - (headerWidth + manaCostWidth + padding) / 2.0F;
        summaryYPos = (this.minecraft.options.forceUnicodeFont.get() ? 180 : 184) + 9.0F * this.textScaleFactor;
        pGuiGraphics.drawString(this.font, header, (int)(summaryXPos / this.textScaleFactor), (int)(summaryYPos / this.textScaleFactor), textColor, false);
        summaryXPos += headerWidth + padding;
        pGuiGraphics.drawString(this.font, manaCost, (int)(summaryXPos / this.textScaleFactor), (int)(summaryYPos / this.textScaleFactor), textColor, false);
        pGuiGraphics.pose().popPose();
    }

    private void drawAttributeValue(GuiGraphics pGuiGraphics, int x, int y, float value) {
        String valueString = String.format("%.1f", value);
        pGuiGraphics.drawString(this.font, valueString, (int)(x / 0.5F), (int)(y / 0.5F), textColor, false);
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        int i = this.leftPos;
        int j = this.topPos;
        pGuiGraphics.blit(GuiTextures.Items.SPELL_VALUES, i, j, 0.0F, 145.0F, 247, 30, this.imageWidth, this.imageHeight);
        pGuiGraphics.blit(GuiTextures.Items.SPELL_VALUES, i + this.imageWidth / 2 - 50, j + 170, 0.0F, 176.0F, 100, 30, this.imageWidth, this.imageHeight);
        pGuiGraphics.blit(GuiTextures.Items.SPELL_VALUES, i + this.imageWidth / 2 - 60, j + 35, 0.0F, 0.0F, 120, 144, this.imageWidth, this.imageHeight);
    }

    public void addTooltipLine(Component comp) {
        this.currentTooltip.add(comp);
    }
}
