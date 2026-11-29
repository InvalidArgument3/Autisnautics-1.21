package com.mna.gui.block;

import com.google.common.collect.UnmodifiableIterator;
import com.mna.ManaAndArtifice;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.spells.SpellValidityResult;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.api.spells.base.IModifiable;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.api.spells.parts.Modifier;
import com.mna.api.spells.parts.Shape;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.gui.GuiTextures;
import com.mna.gui.base.SearchableGui;
import com.mna.gui.containers.block.ContainerInscriptionTable;
import com.mna.gui.widgets.AttributeButton;
import com.mna.gui.widgets.BorderedImageButton;
import com.mna.gui.widgets.ReagentList;
import com.mna.gui.widgets.SpellPartList;
import com.mna.network.messages.to_client.ShowDidYouKnow;
import com.mna.spells.crafting.ModifiedSpellPart;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Inventory;
import com.mna.port.capabilities.Opt;

public class GuiInscriptionTable extends SearchableGui<ContainerInscriptionTable> {
    SheetImageButton buildButton;
    SheetImageButton[] pieceWidgets;
    SheetImageButton activeShapeButton;
    SheetImageButton activeComponentButton;
    SheetImageButton[] activeModifierButtons;
    ArrayList<SheetImageButton> shapeAttributeButtons;
    ArrayList<SheetImageButton> componentAttributeButtons;
    private SpellPartList spellPartList;
    private ReagentList reagentList;
    final float textScaleFactor = 0.5F;
    final int textColor = 4467972;
    final int colWidth = 38;
    final int rowHeight = 13;
    final int texSize = 32;
    final List<Component> currentTooltip;
    MutableComponent craftMessage = null;
    SpellValidityResult lastResult;
    IPlayerProgression playerProgression;
    private static long lastModifierClickTime = -1L;
    private static long clickCount = 0L;

    public GuiInscriptionTable(ContainerInscriptionTable screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 256;
        this.imageHeight = 256;
        this.activeModifierButtons = new SheetImageButton[3];
        this.currentTooltip = new ArrayList<>();
    }

    public void addTooltipLine(Component comp) {
        this.currentTooltip.add(comp);
    }

    public boolean mouseScrolled(double p_mouseScrolled_1_, double p_mouseScrolled_3_, double scrollX, double p_mouseScrolled_5_) {
        if (this.spellPartList.isMouseOver(p_mouseScrolled_1_, p_mouseScrolled_3_)) {
            return this.spellPartList.mouseScrolled(p_mouseScrolled_1_, p_mouseScrolled_3_, scrollX, p_mouseScrolled_5_);
        } else {
            return this.reagentList.isMouseOver(p_mouseScrolled_1_, p_mouseScrolled_3_)
                ? this.reagentList.mouseScrolled(p_mouseScrolled_1_, p_mouseScrolled_3_, scrollX, p_mouseScrolled_5_)
                : true;
        }
    }

    protected void init() {
        super.init();
        this.playerProgression = Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).orElse(null);
        this.spellPartList = new SpellPartList(
                true,
                false,
                this.leftPos,
                this.topPos,
                4,
                53,
                64,
                111,
                s -> this.OnShapeClicked(s),
                c -> this.OnComponentClicked(c),
                m -> this.OnModifierClicked(m),
                tt -> this.currentTooltip.add(tt)
            )
            .enableTierChecks();
        this.addRenderableWidget(this.spellPartList);
        this.reagentList = new ReagentList(this.leftPos, this.topPos, 196, 111, 51, 53, this::addTooltipLine);
        this.addRenderableWidget(this.reagentList);
        int tbWidth = 66;
        int x = this.leftPos + 6;
        int y = this.topPos + 30;
        this.shapeAttributeButtons = new ArrayList<>();
        this.componentAttributeButtons = new ArrayList<>();
        this.setupBuildButton();
        if (((ContainerInscriptionTable)this.menu).getCurrentShape() != null) {
            this.setupShapeWidgetsFor(((ContainerInscriptionTable)this.menu).getCurrentShape().getPart());
        }

        if (((ContainerInscriptionTable)this.menu).getCurrentComponent() != null) {
            this.setupComponentWidgetsFor(((ContainerInscriptionTable)this.menu).getCurrentComponent().getPart());
        }

        for (int i = 0; i < 3; i++) {
            if (((ContainerInscriptionTable)this.menu).getCurrentModifier(i) != null) {
                this.setupModifierWidgetsFor(((ContainerInscriptionTable)this.menu).getCurrentModifier(i), i);
            }
        }

        this.reagentList.reInit(((ContainerInscriptionTable)this.menu).getCurrentReagents());
        this.initSearch(x, y, tbWidth, 16);
    }

    @Override
    protected void searchTermChanged(String newTerm) {
        this.currentSearchTerm = newTerm.toLowerCase();
        this.spellPartList.clear();
        this.spellPartList.reInit(this.currentSearchTerm);
        this.spellPartList.setScrollAmount(0.0);
    }

    private void setupShapeAttributeButtons(Shape shape) {
        this.clearAttributeButtons(this.shapeAttributeButtons);
        if (shape != null) {
            this.setupAttributeButtons(115, 34, this.shapeAttributeButtons, shape);
        }
    }

    private void setupComponentAttributeButtons(SpellEffect component) {
        this.clearAttributeButtons(this.componentAttributeButtons);
        if (component != null) {
            this.setupAttributeButtons(115, 81, this.componentAttributeButtons, component);
        }
    }

    private void setupAttributeButtons(int xStart, int yStart, ArrayList<SheetImageButton> addTo, IModifiable<? extends ISpellComponent> modifiable) {
        int count = 0;

        for (UnmodifiableIterator var6 = modifiable.getModifiableAttributes().iterator(); var6.hasNext(); count++) {
            AttributeValuePair attribute = (AttributeValuePair)var6.next();
            boolean attributeModifiable = false;

            for (int i = 0; i < 3; i++) {
                Modifier modifier = ((ContainerInscriptionTable)this.menu).getCurrentModifier(i);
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
                SheetImageButton upButton = (SheetImageButton)this.addRenderableWidget(
                    new SheetImageButton(
                        this.leftPos + xOffset + 16,
                        this.topPos + yOffset + 1,
                        6,
                        3,
                        1,
                        49,
                        0,
                        GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                        128,
                        128,
                        button -> {
                            ((ContainerInscriptionTable)this.menu)
                                .increaseAttribute(this.minecraft.player, modifiable, attribute.getAttribute(), this.minecraft.level, Screen.hasShiftDown());
                            checkAndShowShiftTooltip();
                        }
                    )
                );
                SheetImageButton downButton = (SheetImageButton)this.addRenderableWidget(
                    new SheetImageButton(
                        this.leftPos + xOffset + 16,
                        this.topPos + yOffset + 6,
                        6,
                        3,
                        1,
                        54,
                        0,
                        GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                        128,
                        128,
                        button -> {
                            ((ContainerInscriptionTable)this.menu)
                                .decreaseAttribute(this.minecraft.player, modifiable, attribute.getAttribute(), this.minecraft.level, Screen.hasShiftDown());
                            checkAndShowShiftTooltip();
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
                    this.leftPos + xOffset + 6,
                    this.topPos + yOffset + 1,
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

    public static void checkAndShowShiftTooltip() {
        Minecraft mc = Minecraft.getInstance();
        if (!Screen.hasShiftDown()) {
            if (mc.level.getGameTime() - lastModifierClickTime < 200L) {
                clickCount++;
                if (clickCount >= 4L) {
                    ManaAndArtifice.instance.proxy.showDidYouKnow(mc.player, ShowDidYouKnow.Messages.MODIFIER_SHIFT);
                }
            } else {
                clickCount = 0L;
            }

            lastModifierClickTime = mc.level.getGameTime();
        }
    }

    private void clearAttributeButtons(ArrayList<SheetImageButton> attributeButtons) {
        for (SheetImageButton button : attributeButtons) {
            this.removeWidget(button);
        }

        attributeButtons.clear();
    }

    private void setupBuildButton() {
        this.buildButton = (SheetImageButton)this.addRenderableWidget(
            new SheetImageButton(
                this.leftPos + 81,
                this.topPos + 9,
                25,
                14,
                0,
                20,
                0,
                GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                128,
                128,
                button -> ((ContainerInscriptionTable)this.menu).sendStartBuild()
            )
        );
        this.buildButton.visible = false;
        this.buildButton.active = false;
    }

    private void setupShapeWidgetsFor(Shape shape) {
        int texSize = 32;
        if (shape != null) {
            if (this.activeShapeButton != null) {
                this.removeWidget(this.activeShapeButton);
            }

            this.activeShapeButton = (SheetImageButton)this.addRenderableWidget(
                new BorderedImageButton(this.leftPos + 82, this.topPos + 36, texSize, texSize, 0, 0, 0, shape.getGuiIcon(), texSize, texSize, button -> {
                    if (((ContainerInscriptionTable)this.menu).setCurrentShape(null, this.minecraft.level)) {
                        this.removeWidget(button);
                        this.setupShapeWidgetsFor(null);
                        this.reagentList.reInit(((ContainerInscriptionTable)this.menu).getCurrentReagents());
                    }
                }).setBorder(shape.isSilverSpell())
            );
        }

        this.setupShapeAttributeButtons(shape);
    }

    private void OnShapeClicked(Shape shape) {
        if (((ContainerInscriptionTable)this.menu).setCurrentShape(shape, this.minecraft.level)) {
            this.setupShapeWidgetsFor(shape);
            if (this.searchBox != null) {
                this.searchBox.setHighlightPos(0);
            }

            this.reagentList.reInit(((ContainerInscriptionTable)this.menu).getCurrentReagents());
        }
    }

    private void setupComponentWidgetsFor(SpellEffect component) {
        int texSize = 32;
        if (component != null) {
            if (this.activeComponentButton != null) {
                this.removeWidget(this.activeComponentButton);
            }

            this.activeComponentButton = (SheetImageButton)this.addRenderableWidget(
                new BorderedImageButton(this.leftPos + 82, this.topPos + 83, 32, 32, 0, 0, 0, component.getGuiIcon(), 32, 32, button -> {
                    if (((ContainerInscriptionTable)this.menu).setCurrentComponent(null, this.minecraft.level)) {
                        this.removeWidget(button);
                        this.setupComponentWidgetsFor(null);
                        this.reagentList.reInit(((ContainerInscriptionTable)this.menu).getCurrentReagents());
                    }
                }).setBorder(component.isSilverSpell())
            );
        }

        this.setupComponentAttributeButtons(component);
    }

    private void OnComponentClicked(SpellEffect component) {
        if (((ContainerInscriptionTable)this.menu).setCurrentComponent(component, this.minecraft.level)) {
            this.setupComponentWidgetsFor(component);
            if (this.searchBox != null) {
                this.searchBox.setHighlightPos(0);
            }

            this.reagentList.reInit(((ContainerInscriptionTable)this.menu).getCurrentReagents());
        }
    }

    private void setupModifierWidgetsFor(Modifier modifier, int index) {
        if (modifier != null) {
            this.activeModifierButtons[index] = (SheetImageButton)this.addRenderableWidget(
                new BorderedImageButton(this.leftPos + 82 + 37 * index, this.topPos + 130, 32, 32, 0, 0, 0, modifier.getGuiIcon(), 32, 32, button -> {
                    if (((ContainerInscriptionTable)this.menu).setCurrentModifier(index, null, this.minecraft.level)) {
                        this.removeWidget(button);
                        this.setupModifierWidgetsFor(null, index);
                        this.activeModifierButtons[index] = null;
                        this.reagentList.reInit(((ContainerInscriptionTable)this.menu).getCurrentReagents());
                    }
                }).setBorder(modifier.isSilverSpell())
            );
        }

        ModifiedSpellPart<Shape> curShape = ((ContainerInscriptionTable)this.menu).getCurrentShape();
        if (curShape != null) {
            this.setupShapeAttributeButtons(curShape.getPart());
        }

        ModifiedSpellPart<SpellEffect> curComp = ((ContainerInscriptionTable)this.menu).getCurrentComponent();
        if (curComp != null) {
            this.setupComponentAttributeButtons(curComp.getPart());
        }
    }

    private void OnModifierClicked(Modifier modifier) {
        if (this.searchBox != null) {
            this.searchBox.setHighlightPos(0);
        }

        for (int i = 0; i < 3; i++) {
            if (((ContainerInscriptionTable)this.menu).getCurrentModifier(i) == modifier) {
                return;
            }
        }

        for (int i = 0; i < 3; i++) {
            if (this.activeModifierButtons[i] == null) {
                if (!((ContainerInscriptionTable)this.menu).setCurrentModifier(i, modifier, this.minecraft.level)) {
                    return;
                }

                this.setupModifierWidgetsFor(modifier, i);
                break;
            }
        }

        this.reagentList.reInit(((ContainerInscriptionTable)this.menu).getCurrentReagents());
    }

    @Override
    public void render(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.currentTooltip.clear();
        this.lastResult = ((ContainerInscriptionTable)this.menu).isReadyToBuild(this.playerProgression);
        if (this.lastResult == SpellValidityResult.READY) {
            this.buildButton.visible = true;
            this.buildButton.active = true;
            this.craftMessage = null;
        } else {
            this.buildButton.visible = false;
            this.buildButton.active = false;
            if (!this.lastResult.getTranslationKey().isEmpty()) {
                this.craftMessage = Component.translatable(this.lastResult.getTranslationKey()).withStyle(ChatFormatting.RED);
            }
        }

        super.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        if (this.currentTooltip.size() > 0) {
            pGuiGraphics.renderTooltip(this.font, this.currentTooltip, Optional.empty(), mouseX, mouseY);
        } else {
            this.renderTooltip(pGuiGraphics, mouseX, mouseY);
        }
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int mouseX, int mouseY) {
        int xPos = 140;
        int yPos = 37;
        int count = 0;
        pGuiGraphics.pose().pushPose();
        pGuiGraphics.pose().scale(0.5F, 0.5F, 0.5F);
        if (((ContainerInscriptionTable)this.menu).getCurrentShape() != null) {
            for (UnmodifiableIterator s = ((ContainerInscriptionTable)this.menu).getCurrentShape().getContainedAttributes().iterator();
                s.hasNext();
                count++
            ) {
                Attribute attribute = (Attribute)s.next();
                int row = (int)Math.floor(count / 2);
                int col = count % 2;
                this.drawAttributeValue(
                    pGuiGraphics,
                    xPos + col * 38,
                    yPos + row * 13,
                    ((ContainerInscriptionTable)this.menu).getCurrentShape().getValueWithoutMultipliers(attribute)
                );
            }
        }

        int var14 = 140;
        count = 0;
        int var15 = 84;
        if (((ContainerInscriptionTable)this.menu).getCurrentComponent() != null) {
            for (UnmodifiableIterator var17 = ((ContainerInscriptionTable)this.menu).getCurrentComponent().getContainedAttributes().iterator();
                var17.hasNext();
                count++
            ) {
                Attribute attribute = (Attribute)var17.next();
                int row = (int)Math.floor(count / 2);
                int col = count % 2;
                this.drawAttributeValue(
                    pGuiGraphics,
                    var14 + col * 38,
                    var15 + row * 13,
                    ((ContainerInscriptionTable)this.menu).getCurrentComponent().getValueWithoutMultipliers(attribute)
                );
            }
        }

        for (int i = 0; i < 3; i++) {
            if (((ContainerInscriptionTable)this.menu).getCurrentModifier(i) != null) {
                String s = I18n.get(((ContainerInscriptionTable)this.menu).getCurrentModifier(i).getRegistryName().toString(), new Object[0]);
                pGuiGraphics.drawString(this.font, s, (int)((81 + i * 37) / 0.5F), 244, 4467972, false);
            }
        }

        float summaryXPos = 202.0F;
        float summaryYPos = 33.0F;
        pGuiGraphics.drawString(
            this.font, I18n.get("gui.mna.complexity", new Object[0]) + ":", (int)(summaryXPos / 0.5F), (int)(summaryYPos / 0.5F), 4467972, false
        );
        if (((ContainerInscriptionTable)this.menu).getComplexity() <= this.playerProgression.getTierMaxComplexity()) {
            pGuiGraphics.drawString(
                this.font,
                String.format("%.1f / %d", ((ContainerInscriptionTable)this.menu).getComplexity(), this.playerProgression.getTierMaxComplexity()),
                (int)(summaryXPos / 0.5F),
                (int)((summaryYPos + 5.0F) / 0.5F),
                4467972,
                false
            );
        } else {
            pGuiGraphics.drawString(
                this.font,
                String.format("%.1f / %d", ((ContainerInscriptionTable)this.menu).getComplexity(), this.playerProgression.getTierMaxComplexity()),
                (int)(summaryXPos / 0.5F),
                (int)((summaryYPos + 5.0F) / 0.5F),
                ChatFormatting.DARK_RED.getColor(),
                false
            );
        }

        pGuiGraphics.drawString(
            this.font,
            I18n.get("gui.mna.mana_cost", new Object[0]) + ":",
            (int)(summaryXPos / 0.5F),
            (int)((summaryYPos + 13.0F) / 0.5F),
            4467972,
            false
        );
        pGuiGraphics.drawString(
            this.font,
            String.format("%.1f", ((ContainerInscriptionTable)this.menu).getManaCost(this.minecraft.player)),
            (int)(summaryXPos / 0.5F),
            (int)((summaryYPos + 18.0F) / 0.5F),
            4467972,
            false
        );
        if (((ContainerInscriptionTable)this.menu).getCraftTicks() <= 0) {
            RenderSystem.enableBlend();
            pGuiGraphics.blit(
                GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                (int)((summaryXPos + 3.0F) / 0.5F),
                (int)((summaryYPos + 25.0F) / 0.5F),
                29.0F,
                20.0F,
                16,
                16,
                128,
                128
            );
            pGuiGraphics.blit(
                GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                (int)((summaryXPos + 18.0F) / 0.5F),
                (int)((summaryYPos + 25.0F) / 0.5F),
                45.0F,
                20.0F,
                16,
                16,
                128,
                128
            );
            pGuiGraphics.blit(
                GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                (int)((summaryXPos + 33.0F) / 0.5F),
                (int)((summaryYPos + 25.0F) / 0.5F),
                61.0F,
                20.0F,
                16,
                16,
                128,
                128
            );
            pGuiGraphics.drawString(
                this.font,
                String.format("x%d", ((ContainerInscriptionTable)this.menu).getRequiredInk()),
                (int)((summaryXPos + 4.0F) / 0.5F),
                (int)((summaryYPos + 35.0F) / 0.5F),
                4467972,
                false
            );
            pGuiGraphics.drawString(
                this.font,
                String.format("x%d", ((ContainerInscriptionTable)this.menu).getRequiredPaper()),
                (int)((summaryXPos + 19.0F) / 0.5F),
                (int)((summaryYPos + 35.0F) / 0.5F),
                4467972,
                false
            );
            pGuiGraphics.drawString(
                this.font,
                String.format("x%d", ((ContainerInscriptionTable)this.menu).getRequiredAsh()),
                (int)((summaryXPos + 34.0F) / 0.5F),
                (int)((summaryYPos + 35.0F) / 0.5F),
                4467972,
                false
            );
            int offsetY = 44;
            if (this.craftMessage != null) {
                for (FormattedText prop : this.font.getSplitter().splitLines(this.craftMessage.getString(), 95, Style.EMPTY)) {
                    pGuiGraphics.drawString(
                        this.font,
                        prop.getString(),
                        (int)(summaryXPos / 0.5F),
                        (int)((summaryYPos + offsetY) / 0.5F),
                        ChatFormatting.DARK_PURPLE.getColor(),
                        false
                    );
                    offsetY += 5;
                }

                offsetY += 5;
            }

            int var27 = 50;
            pGuiGraphics.drawString(
                this.font,
                I18n.get("gui.mna.spell_reagents", new Object[0]),
                (int)((summaryXPos - 2.0F) / 0.5F),
                (int)((summaryYPos + var27 + 22.0F) / 0.5F),
                4467972,
                false
            );
        }

        pGuiGraphics.pose().popPose();
        if (((ContainerInscriptionTable)this.menu).getCraftTicks() > 0) {
            float pct = (float)((ContainerInscriptionTable)this.menu).getCraftTicksConsumed() / ((ContainerInscriptionTable)this.menu).getCraftTicks();
            if (pct > 0.0F) {
                pGuiGraphics.blit(GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS, 110, 6, 0.0F, 0.0F, (int)(115.0F * pct), 20, 128, 128);
            }
        }
    }

    private void drawAttributeValue(GuiGraphics pGuiGraphics, int x, int y, float value) {
        String valueString = String.format("%.1f", value);
        pGuiGraphics.drawString(this.font, valueString, (int)(x / 0.5F), (int)(y / 0.5F), 4467972, false);
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = this.leftPos;
        int j = this.topPos;
        pGuiGraphics.blit(GuiTextures.WizardLab.INSCRIPTION_TABLE, i, j, 0, 0, this.imageWidth, this.imageHeight);
    }

    public boolean mouseDragged(double p_mouseDragged_1_, double p_mouseDragged_3_, int p_mouseDragged_5_, double p_mouseDragged_6_, double p_mouseDragged_8_) {
        if (this.spellPartList.isScrolling()) {
            return this.spellPartList.mouseDragged(p_mouseDragged_1_, p_mouseDragged_3_, p_mouseDragged_5_, p_mouseDragged_6_, p_mouseDragged_8_);
        } else {
            return this.reagentList.isScrolling()
                ? this.reagentList.mouseDragged(p_mouseDragged_1_, p_mouseDragged_3_, p_mouseDragged_5_, p_mouseDragged_6_, p_mouseDragged_8_)
                : super.mouseDragged(p_mouseDragged_1_, p_mouseDragged_3_, p_mouseDragged_5_, p_mouseDragged_6_, p_mouseDragged_8_);
        }
    }
}
