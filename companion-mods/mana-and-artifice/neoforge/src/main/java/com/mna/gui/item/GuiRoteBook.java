package com.mna.gui.item;

import com.google.common.collect.UnmodifiableIterator;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.capabilities.IPlayerRoteSpells;
import com.mna.api.sound.SFX;
import com.mna.api.spells.SpellValidityResult;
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
import com.mna.gui.base.SearchableGuiJeiDisable;
import com.mna.gui.block.GuiInscriptionTable;
import com.mna.gui.containers.item.ContainerRoteBook;
import com.mna.gui.widgets.AttributeButton;
import com.mna.gui.widgets.BorderedImageButton;
import com.mna.gui.widgets.ImageButtonWithAlphaBlend;
import com.mna.gui.widgets.RGBPicker;
import com.mna.gui.widgets.SpellPartList;
import com.mna.items.ItemInit;
import com.mna.items.SpellIconList;
import com.mna.items.sorcery.ItemSpell;
import com.mna.network.ClientMessageDispatcher;
import com.mna.tools.DidYouKnowHelper;
import com.mojang.datafixers.util.Pair;
import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.AbstractMap.SimpleEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.mna.port.capabilities.Opt;

public class GuiRoteBook extends SearchableGuiJeiDisable<ContainerRoteBook> {
    private static final int MAX_COMPONENTS = 5;
    SheetImageButton[] pieceWidgets;
    SheetImageButton activeShapeButton;
    SheetImageButton[] activeComponentButtons;
    ArrayList<SheetImageButton> shapeAttributeButtons;
    HashMap<Integer, ArrayList<SheetImageButton>> componentAttributeButtons;
    ArrayList<SheetImageButton> inactiveCategoryButtons;
    ArrayList<SheetImageButton> activeCategoryButtons;
    private SpellPartList list;
    private Button nameAndIcon;
    final float textScaleFactor = 0.5F;
    static final int textColor = ARGB32.color(255, 49, 49, 49);
    static final int textColorLight = ARGB32.color(255, 200, 200, 200);
    final int colWidth = 38;
    final int rowHeight = 13;
    final int texSize = 32;
    final List<Component> currentTooltip;
    IPlayerRoteSpells playerRote = null;
    IPlayerProgression playerProgression = null;
    private boolean namingSpell = true;
    private int page = 0;
    private int numPages = 0;
    private int hoveredIndex;
    EditBox nameBox;
    Component nameValue;
    GuiRoteBook.ModelButton currentButton;
    RGBPicker colors;
    private static ArrayList<Pair<Integer, Integer>> pipLocations = new ArrayList<>();
    ArrayList<GuiRoteBook.ModelButton> iconButtons;
    private Button prev;
    private Button next;
    private Button clear;

    public GuiRoteBook(ContainerRoteBook screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 256;
        this.imageHeight = 256;
        this.activeComponentButtons = new SheetImageButton[5];
        this.inactiveCategoryButtons = new ArrayList<>();
        this.activeCategoryButtons = new ArrayList<>();
        this.iconButtons = new ArrayList<>();
        this.numPages = (int)Math.floor(SpellIconList.ALL.length / 100.0F);
        this.currentTooltip = new ArrayList<>();
    }

    public void addTooltipLine(Component comp) {
        this.currentTooltip.add(comp);
    }

    public boolean mouseScrolled(double p_mouseScrolled_1_, double p_mouseScrolled_3_, double scrollX, double p_mouseScrolled_5_) {
        return this.list.mouseScrolled(p_mouseScrolled_1_, p_mouseScrolled_3_, scrollX, p_mouseScrolled_5_);
    }

    protected void init() {
        this.clearWidgets();
        this.activeCategoryButtons.clear();
        this.inactiveCategoryButtons.clear();
        super.init();
        this.initSpellIcons();
        int tbWidth = 130;
        int x = this.leftPos + this.imageWidth / 2 - tbWidth / 2;
        int y = this.topPos + this.imageHeight - 95;
        this.initSearch(this.leftPos + 6, this.topPos + 185, 59, 18);
        this.playerRote = Opt.of(PlayerRoteSpellsProvider.get(this.minecraft.player)).orElse(null);
        this.playerProgression = Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).orElse(null);
        this.nameAndIcon = (Button)this.addRenderableWidget(
            new SheetImageButton(
                this.leftPos + 228, this.topPos + 12, 16, 16, 228, 12, 0, GuiTextures.Items.BOOK_OF_ROTE, 256, 256, button -> this.toggleNaming()
            )
        );
        this.list = new SpellPartList(
            false,
            true,
            this.leftPos,
            this.topPos,
            66,
            190,
            117,
            57,
            s -> this.OnShapeClicked(s),
            c -> this.OnComponentClicked(c),
            m -> {},
            tt -> this.currentTooltip.add(tt)
        );
        this.addWidget(this.list);
        this.shapeAttributeButtons = new ArrayList<>();
        this.componentAttributeButtons = new HashMap<>();

        for (int i = 0; i < 5; i++) {
            this.componentAttributeButtons.put(i, new ArrayList<>());
        }

        int sliderX = this.leftPos - 35;
        this.colors = new RGBPicker(sliderX, this.topPos + 211, this::adjustSpellColors);
        this.addRenderableWidget(this.colors);
        this.mapUIToCurrentSpell();
        x = this.leftPos + 256;
        y = this.topPos + 6;

        for (int i = 0; i < ((ContainerRoteBook)this.menu).getSize(); i++) {
            int idx = i;
            if (i < 8) {
                this.inactiveCategoryButtons
                    .add(
                        (SheetImageButton)this.addRenderableWidget(
                            new GuiRoteBook.IndexButton(x, y, 37, 22, 0, 0, 22, GuiTextures.Items.BOOK_OF_ROTE_EXTRAS, 256, 256, btn -> {
                                this.setActiveIndex(idx);
                                ((ContainerRoteBook)this.menu).changeIndex(idx);
                                ItemSpell.setCustomIcon(this.currentButton.icon, ((ContainerRoteBook)this.menu).getIconIndex());
                                this.mapUIToCurrentSpell();
                            }, i + 1, false)
                        )
                    );
                this.activeCategoryButtons
                    .add(
                        (SheetImageButton)this.addRenderableWidget(
                            new GuiRoteBook.IndexButton(x, y, 37, 22, 0, 44, 22, GuiTextures.Items.BOOK_OF_ROTE_EXTRAS, 256, 256, btn -> {}, i + 1, true)
                        )
                    );
            } else {
                this.inactiveCategoryButtons
                    .add(
                        (SheetImageButton)this.addRenderableWidget(
                            new GuiRoteBook.IndexButton(x, y, 37, 22, 37, 0, 22, GuiTextures.Items.BOOK_OF_ROTE_EXTRAS, 256, 256, btn -> {
                                this.setActiveIndex(idx);
                                ((ContainerRoteBook)this.menu).changeIndex(idx);
                                ItemSpell.setCustomIcon(this.currentButton.icon, ((ContainerRoteBook)this.menu).getIconIndex());
                                this.mapUIToCurrentSpell();
                            }, i + 1, false)
                        )
                    );
                this.activeCategoryButtons
                    .add(
                        (SheetImageButton)this.addRenderableWidget(
                            new GuiRoteBook.IndexButton(x, y, 37, 22, 37, 44, 22, GuiTextures.Items.BOOK_OF_ROTE_EXTRAS, 256, 256, btn -> {}, i + 1, true)
                        )
                    );
            }

            y += 22;
            if (i == 7) {
                x = this.leftPos - 37;
                y = this.topPos + 6;
            }
        }

        this.setActiveIndex(((ContainerRoteBook)this.menu).getActiveIndex());
        this.namingSpell = true;
        this.toggleNaming();
        ManaAndArtifice.instance.proxy.playSingleSound(SFX.Gui.BOOK_OPEN);
    }

    private void initSpellIcons() {
        int nameWidth = 218;
        int nameHeight = 256;
        int i = this.leftPos + this.imageWidth / 2 - nameWidth / 2;
        int j = this.topPos + this.imageHeight / 2 - nameHeight / 2;
        this.currentButton = new GuiRoteBook.ModelButton(this.leftPos + 12, j + 12, -1, btn -> {});
        this.addRenderableWidget(this.currentButton);
        this.nameBox = new EditBox(this.minecraft.font, i + nameWidth / 2 - 80, j + 10, 160, 20, this.nameValue);
        this.nameBox.setValue(((ContainerRoteBook)this.menu).getName());
        this.nameBox.setMaxLength(60);
        this.nameBox.setResponder(this::nameChanged);
        this.addRenderableWidget(this.nameBox);
        this.nameBox.setCanLoseFocus(false);
        this.nameBox.setFocused(true);
        this.setFocused(this.nameBox);
        this.page = 0;
        this.clear = (Button)this.addRenderableWidget(
            new SheetImageButton(
                this.leftPos + this.imageWidth - 28,
                this.topPos + 12,
                15,
                18,
                222,
                7,
                0,
                GuiTextures.Items.SPELL_CUSTOMIZE,
                256,
                256,
                button -> this.toggleNaming()
            )
        );
        this.prev = (Button)this.addRenderableWidget(
            new SheetImageButton(this.leftPos + 9, this.topPos + this.imageHeight - 18, 9, 14, 247, 31, 14, GuiTextures.Items.SPELL_CUSTOMIZE, 256, 256, button -> {
                this.page--;
                if (this.page <= 0) {
                    this.page = 0;
                    this.prev.active = false;
                }

                this.next.active = true;
                this.initIconButtons();
                this.setFocused(this.nameBox);
            })
        );
        this.next = (Button)this.addRenderableWidget(
            new SheetImageButton(
                this.leftPos + this.imageWidth - 17,
                this.topPos + this.imageHeight - 18,
                9,
                14,
                247,
                60,
                14,
                GuiTextures.Items.SPELL_CUSTOMIZE,
                256,
                256,
                button -> {
                    this.page++;
                    if (this.page >= this.numPages) {
                        this.page = this.numPages;
                        this.next.active = false;
                    }

                    this.prev.active = true;
                    this.initIconButtons();
                    this.setFocused(this.nameBox);
                }
            )
        );
        this.prev.active = false;
        i += 3;
        j += 20;
        this.initIconButtons();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            if (this.namingSpell) {
                this.toggleNaming();
            } else {
                this.onClose();
            }

            return true;
        } else if (this.nameBox.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        } else {
            return this.nameBox.isFocused() && this.nameBox.isVisible() && keyCode != 256 ? true : super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    private void adjustSpellColors(Integer[] argb) {
        ((ContainerRoteBook)this.menu).setCurColor(ARGB32.color(argb[3], argb[0], argb[1], argb[2]));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        if (this.namingSpell) {
            this.setFocused(this.nameBox);
            if (button == 1 && this.nameBox.isMouseOver(mouseX, mouseY)) {
                this.nameBox.setValue("");
            }
        } else if (button == 1 && this.searchBox.isMouseOver(mouseX, mouseY)) {
            this.searchBox.setValue("");
        }

        return false;
    }

    private void toggleNaming() {
        if (!this.namingSpell) {
            this.namingSpell = true;
            this.resetActiveSpell();
            this.list._active = false;
            this.nameAndIcon.active = false;
            this.nameAndIcon.visible = false;
            this.searchBox.active = false;
            this.searchBox.visible = false;
            this.colors.active = false;
            this.colors.visible = false;
            this.page = 0;
            this.prev.active = false;
            this.prev.visible = true;
            this.next.active = true;
            this.next.visible = true;
            this.clear.active = true;
            this.clear.visible = true;

            for (GuiRoteBook.ModelButton btn : this.iconButtons) {
                btn.active = true;
                btn.visible = true;
            }

            this.nameBox.active = true;
            this.nameBox.visible = true;
            if (this.activeShapeButton != null) {
                this.activeShapeButton.active = false;
                this.activeShapeButton.visible = false;
            }

            if (this.activeComponentButtons != null) {
                for (int i = 0; i < this.activeComponentButtons.length; i++) {
                    if (this.activeComponentButtons[i] != null) {
                        this.activeComponentButtons[i].active = false;
                        this.activeComponentButtons[i].visible = false;
                    }
                }
            }
        } else {
            this.namingSpell = false;
            this.page = 0;
            this.prev.active = false;
            this.prev.visible = false;
            this.next.active = false;
            this.next.visible = false;
            this.clear.active = false;
            this.clear.visible = false;

            for (GuiRoteBook.ModelButton btn : this.iconButtons) {
                btn.active = false;
                btn.visible = false;
            }

            this.nameBox.active = false;
            this.nameBox.visible = false;
            this.nameAndIcon.active = true;
            this.nameAndIcon.visible = true;
            this.searchBox.active = true;
            this.searchBox.visible = true;
            this.list._active = true;
            this.colors.active = true;
            this.colors.visible = true;
            this.mapUIToCurrentSpell();
        }
    }

    private void nameChanged(String newName) {
        ((ContainerRoteBook)this.menu).setName(newName);
    }

    @Override
    protected void searchTermChanged(String newName) {
        this.currentSearchTerm = newName.toLowerCase();
        this.list.clear();
        this.list.reInit(this.currentSearchTerm);
    }

    private void initIconButtons() {
        int nameHeight = 256;
        int top = this.topPos + this.imageHeight / 2 - nameHeight / 2;

        for (GuiRoteBook.ModelButton button : this.iconButtons) {
            this.removeWidget(button);
        }

        this.iconButtons.clear();
        int x = this.leftPos + 26;
        int y = top + 45;
        int count = 1;

        for (int i = this.page * 100; i < SpellIconList.ALL.length; i++) {
            int idx = i;
            GuiRoteBook.ModelButton btn = new GuiRoteBook.ModelButton(x, y, i, button -> {
                ((ContainerRoteBook)this.menu).setIconIndex(idx);
                ItemSpell.setCustomIcon(this.currentButton.icon, idx);
            });
            this.addRenderableWidget(btn);
            this.iconButtons.add(btn);
            x += 21;
            if (count % 10 == 0 && count != 0) {
                x = this.leftPos + 26;
                y += 21;
            }

            if (count == 100) {
                break;
            }

            count++;
        }

        ItemSpell.setCustomIcon(this.currentButton.icon, ((ContainerRoteBook)this.menu).getIconIndex());
    }

    private void setActiveIndex(int index) {
        if (index >= 0 && index < this.activeCategoryButtons.size()) {
            this.activeCategoryButtons.forEach(b -> {
                b.active = false;
                b.visible = false;
            });
            this.inactiveCategoryButtons.forEach(b -> {
                b.active = true;
                b.visible = true;
            });
            this.activeCategoryButtons.get(index).active = true;
            this.activeCategoryButtons.get(index).visible = true;
            this.inactiveCategoryButtons.get(index).active = false;
            this.inactiveCategoryButtons.get(index).visible = false;
        }
    }

    private void resetActiveSpell() {
        this.setupShapeAttributeButtons(null);
        if (this.activeShapeButton != null) {
            this.removeWidget(this.activeShapeButton);
        }

        for (int index : this.componentAttributeButtons.keySet()) {
            this.clearAttributeButtons(this.componentAttributeButtons.get(index));
        }
    }

    private void mapUIToCurrentSpell() {
        this.resetActiveSpell();

        for (int i = 0; i < this.activeComponentButtons.length; i++) {
            this.removeWidget(this.activeComponentButtons[i]);
            this.activeComponentButtons[i] = null;
        }

        if (((ContainerRoteBook)this.menu).getShape() != null) {
            this.setupShapeWidgetsFor(((ContainerRoteBook)this.menu).getShape().getPart());
        }

        for (int i = 0; i < 5; i++) {
            if (((ContainerRoteBook)this.menu).getComponent(i) != null) {
                this.setupComponentWidgetsFor(((ContainerRoteBook)this.menu).getComponent(i).getPart(), i);
            }
        }

        this.nameBox.setValue(((ContainerRoteBook)this.menu).getName());
        int color = ((ContainerRoteBook)this.menu).getCurColor();
        this.colors.setValue(ARGB32.red(color), ARGB32.green(color), ARGB32.blue(color), ARGB32.alpha(color));
    }

    private void setupShapeAttributeButtons(Shape shape) {
        this.clearAttributeButtons(this.shapeAttributeButtons);
        if (shape != null) {
            this.setupAttributeButtons(60, 48, this.shapeAttributeButtons, shape);
        }
    }

    private void setupAttributeButtons(int xStart, int yStart, ArrayList<SheetImageButton> addTo, IModifiable<? extends ISpellComponent> modifiable) {
        int count = 0;

        for (UnmodifiableIterator var6 = modifiable.getModifiableAttributes().iterator(); var6.hasNext(); count++) {
            AttributeValuePair attribute = (AttributeValuePair)var6.next();
            boolean attributeModifiable = false;

            for (Modifier m : Registries.Modifier.get().getValues()) {
                if (m.modifiesType(attribute.getAttribute())
                    && (
                        this.playerRote.isRote(m) && this.playerProgression.getTier() >= m.getTier(ManaAndArtifice.instance.proxy.getClientWorld())
                            || this.minecraft.player.isCreative()
                    )) {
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
                        this.leftPos + xOffset + 1,
                        this.topPos + yOffset - 3,
                        8,
                        5,
                        0,
                        48,
                        0,
                        GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                        128,
                        128,
                        button -> {
                            ((ContainerRoteBook)this.menu)
                                .increaseAttribute(this.minecraft.player, modifiable, attribute.getAttribute(), this.minecraft.level, Screen.hasShiftDown());
                            GuiInscriptionTable.checkAndShowShiftTooltip();
                        }
                    )
                );
                ImageButtonWithAlphaBlend downButton = (ImageButtonWithAlphaBlend)this.addRenderableWidget(
                    new ImageButtonWithAlphaBlend(
                        this.leftPos + xOffset + 1,
                        this.topPos + yOffset + 2,
                        8,
                        5,
                        0,
                        53,
                        0,
                        GuiTextures.WizardLab.INSCRIPTION_TABLE_WIDGETS,
                        128,
                        128,
                        button -> {
                            ((ContainerRoteBook)this.menu)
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

    private void setupShapeWidgetsFor(Shape shape) {
        int texSize = 32;
        if (shape != null) {
            if (this.activeShapeButton != null) {
                this.removeWidget(this.activeShapeButton);
            }

            this.activeShapeButton = (SheetImageButton)this.addRenderableWidget(
                new BorderedImageButton(this.leftPos + 13, this.topPos + 47, texSize, texSize, 0, 0, 0, shape.getGuiIcon(), texSize, texSize, button -> {
                    ((ContainerRoteBook)this.menu).setShape(null);
                    this.mapUIToCurrentSpell();
                }).setBorder(shape.isSilverSpell())
            );
        }

        this.setupShapeAttributeButtons(shape);
    }

    private void OnShapeClicked(Shape shape) {
        ((ContainerRoteBook)this.menu).setShape(shape);
        this.mapUIToCurrentSpell();
        if (this.searchBox != null) {
            this.searchBox.setHighlightPos(0);
        }
    }

    private void setupComponentWidgetsFor(SpellEffect component, int index) {
        int texSize = 32;
        if (component != null) {
            if (this.activeComponentButtons[index] != null) {
                this.removeWidget(this.activeComponentButtons[index]);
            }

            SimpleEntry<Integer, Integer> coords = this.getComponentRenderCoordinates(index);
            this.activeComponentButtons[index] = (SheetImageButton)this.addRenderableWidget(
                new BorderedImageButton(coords.getKey(), coords.getValue(), 32, 32, 0, 0, 0, component.getGuiIcon(), 32, 32, button -> {
                    ((ContainerRoteBook)this.menu).removeComponent(index);
                    this.mapUIToCurrentSpell();
                }).setBorder(component.isSilverSpell())
            );
        }

        this.setupComponentAttributeButtons(component, index);
    }

    private void setupComponentAttributeButtons(SpellEffect component, int index) {
        this.clearAttributeButtons(this.componentAttributeButtons.get(index));
        if (component != null) {
            SimpleEntry<Integer, Integer> coords = this.getComponentRenderCoordinates(index, -this.leftPos + 47, -this.topPos + 1);
            this.setupAttributeButtons(coords.getKey(), coords.getValue(), this.componentAttributeButtons.get(index), component);
        }
    }

    private void OnComponentClicked(SpellEffect component) {
        if (this.searchBox != null) {
            this.searchBox.setHighlightPos(0);
        }

        for (int i = 0; i < 5; i++) {
            if (((ContainerRoteBook)this.menu).getComponent(i) == null) {
                ((ContainerRoteBook)this.menu).addComponent(component);
                this.mapUIToCurrentSpell();
                return;
            }
        }
    }

    private SimpleEntry<Integer, Integer> getComponentRenderCoordinates(int index) {
        return this.getComponentRenderCoordinates(index, 0, 0);
    }

    private SimpleEntry<Integer, Integer> getComponentRenderCoordinates(int index, int offsetX, int offsetY) {
        int x = this.leftPos + 13;
        int y = this.topPos + 94;
        if (index == 1 || index == 4) {
            y += 47;
        }

        if (index == 2) {
            y -= 47;
        }

        if (index > 1) {
            x += 124;
        }

        return new SimpleEntry<>(x + offsetX, y + offsetY);
    }

    public void onClose() {
        ManaAndArtifice.instance.proxy.playSingleSound(SFX.Gui.BOOK_CLOSE);
        super.onClose();
    }

    public void removed() {
        this.checkAndShowDamageStackingTip();
        super.removed();
        ((ContainerRoteBook)this.menu).copySpellChangesToInventory();
        ClientMessageDispatcher.sendRoteSpellsUpdate((ContainerRoteBook)this.menu);
    }

    private void checkAndShowDamageStackingTip() {
        Minecraft mc = Minecraft.getInstance();
        if (((ContainerRoteBook)this.menu).countNonDelayedDamageComponents() > 1) {
            DidYouKnowHelper.CheckAndShowDidYouKnow(mc.player, "helptip.mna.damage_type_stacking");
        }
    }

    @Override
    public void render(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.currentTooltip.clear();
        this.hoveredIndex = -1;
        super.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        if (this.currentTooltip.size() > 0) {
            pGuiGraphics.renderTooltip(this.font, this.currentTooltip, Optional.empty(), mouseX, mouseY);
        }

        this.renderTooltip(pGuiGraphics, mouseX, mouseY);
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int mouseX, int mouseY) {
        if (!this.namingSpell) {
            int xPos = 71;
            int yPos = 48;
            int count = 0;
            pGuiGraphics.pose().pushPose();
            pGuiGraphics.pose().scale(0.5F, 0.5F, 0.5F);
            if (((ContainerRoteBook)this.menu).getShape() != null) {
                for (UnmodifiableIterator header = ((ContainerRoteBook)this.menu).getShape().getContainedAttributes().iterator(); header.hasNext(); count++) {
                    Attribute attribute = (Attribute)header.next();
                    int row = (int)Math.floor(count / 2);
                    int col = count % 2;
                    this.drawAttributeValue(
                        pGuiGraphics, xPos + col * 38, yPos + row * 13, ((ContainerRoteBook)this.menu).getShape().getValueWithoutMultipliers(attribute)
                    );
                }
            }

            for (int i = 0; i < 5; i++) {
                SimpleEntry<Integer, Integer> coords = this.getComponentRenderCoordinates(i, -this.leftPos + 58, -this.topPos + 1);
                xPos = coords.getKey();
                yPos = coords.getValue();
                count = 0;
                if (((ContainerRoteBook)this.menu).getComponent(i) != null) {
                    for (UnmodifiableIterator var29 = ((ContainerRoteBook)this.menu).getComponent(i).getContainedAttributes().iterator();
                        var29.hasNext();
                        count++
                    ) {
                        Attribute attribute = (Attribute)var29.next();
                        int row = (int)Math.floor(count / 2);
                        int col = count % 2;
                        this.drawAttributeValue(
                            pGuiGraphics,
                            xPos + col * 38,
                            yPos + row * 13,
                            ((ContainerRoteBook)this.menu).getComponent(i).getValueWithoutMultipliers(attribute)
                        );
                    }
                }
            }

            String header = I18n.get("gui.mna.mana_cost", new Object[0]) + ":";
            String manaCost = String.format("%.1f", ((ContainerRoteBook)this.menu).getManaCost(this.minecraft.player));
            String complexityHeader = I18n.get("gui.mna.complexity", new Object[0]) + ":";
            String complexity = String.format(
                "%.1f / %d", ((ContainerRoteBook)this.menu).getComplexity(this.minecraft.player), this.playerProgression.getTierMaxComplexity()
            );
            float manaCostWidth = this.font.width(manaCost) * 0.5F;
            float headerWidth = this.font.width(header) * 0.5F;
            float complexityHeaderWidth = this.font.width(complexityHeader) * 0.5F;
            float padding = 2.0F;
            float summaryXPos = 35.0F;
            float summaryYPos = 25.0F;
            pGuiGraphics.drawString(this.font, complexityHeader, (int)(summaryXPos / 0.5F), (int)(summaryYPos / 0.5F), textColor, false);
            summaryXPos += complexityHeaderWidth + padding;
            if (((ContainerRoteBook)this.menu).getComplexity(this.minecraft.player) <= this.playerProgression.getTierMaxComplexity()) {
                pGuiGraphics.drawString(this.font, complexity, (int)(summaryXPos / 0.5F), (int)(summaryYPos / 0.5F), textColor, false);
            } else {
                pGuiGraphics.drawString(this.font, complexity, (int)(summaryXPos / 0.5F), (int)(summaryYPos / 0.5F), ChatFormatting.RED.getColor(), false);
            }

            summaryXPos = this.imageWidth - 33 - headerWidth - manaCostWidth - padding;
            summaryYPos = 25.0F;
            pGuiGraphics.drawString(this.font, header, (int)(summaryXPos / 0.5F), (int)(summaryYPos / 0.5F), textColor, false);
            summaryXPos += headerWidth + padding;
            pGuiGraphics.drawString(this.font, manaCost, (int)(summaryXPos / 0.5F), (int)(summaryYPos / 0.5F), textColor, false);
            pGuiGraphics.pose().popPose();
            MutableComponent curSpellName = Component.literal(((ContainerRoteBook)this.menu).getName());
            int curNameWidth = this.font.width(curSpellName);
            pGuiGraphics.drawString(this.font, curSpellName, this.imageWidth / 2 - curNameWidth / 2, 12, textColor, false);

            for (int d = 0; d < 16; d++) {
                Pair<Integer, Integer> pip = pipLocations.get(d);
                if (((ContainerRoteBook)this.menu).getActiveIndex() == d) {
                    pGuiGraphics.blit(
                        GuiTextures.Items.BOOK_OF_ROTE_EXTRAS, (Integer)pip.getFirst(), (Integer)pip.getSecond(), 0.0F, 126.0F, 2, 2, 256, 256
                    );
                }

                if (this.hoveredIndex == d) {
                    pGuiGraphics.blit(
                        GuiTextures.Items.BOOK_OF_ROTE_EXTRAS, (Integer)pip.getFirst(), (Integer)pip.getSecond(), 0.0F, 124.0F, 2, 2, 256, 256
                    );
                }
            }

            SpellValidityResult craftFeedback = ((ContainerRoteBook)this.menu).calculateCraftFeedback(this.minecraft.player, this.playerProgression);
            if (craftFeedback != SpellValidityResult.READY) {
                MutableComponent craftFeedbackMessage = Component.translatable(craftFeedback.getTranslationKey());
                int craftFeedbackMessageWidth = this.font.width(craftFeedbackMessage);
                pGuiGraphics.drawString(
                    this.font, craftFeedbackMessage, this.imageWidth / 2 - craftFeedbackMessageWidth / 2, -12, ChatFormatting.YELLOW.getColor(), false
                );
            }
        }
    }

    private void drawAttributeValue(GuiGraphics pGuiGraphics, int x, int y, float value) {
        String valueString = String.format("%.1f", value);
        pGuiGraphics.drawString(this.font, valueString, (int)(x / 0.5F), (int)(y / 0.5F), textColor, false);
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = this.leftPos;
        int j = this.topPos;
        pGuiGraphics.blit(GuiTextures.Items.BOOK_OF_ROTE, i, j, 0, 0, this.imageWidth, this.imageHeight);
        pGuiGraphics.blit(GuiTextures.Items.BOOK_OF_ROTE, i + 54, j + 178, 54, 178, 148, 78);
        this.list.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        if (this.namingSpell) {
            int bannerWidth = 246;
            int bannerHeight = 30;
            pGuiGraphics.blit(
                GuiTextures.Items.SPELL_CUSTOMIZE,
                i + this.imageWidth / 2 - bannerWidth / 2,
                j + 5,
                0.0F,
                0.0F,
                bannerWidth,
                bannerHeight,
                this.imageWidth,
                this.imageHeight
            );
            int iconsWidth = 219;
            int iconsHeight = 219;
            pGuiGraphics.blit(
                GuiTextures.Items.SPELL_CUSTOMIZE,
                i + this.imageWidth / 2 - iconsWidth / 2,
                j + 38,
                0.0F,
                31.0F,
                iconsWidth,
                iconsHeight,
                this.imageWidth,
                this.imageHeight
            );
        }
    }

    public boolean mouseDragged(double p_mouseDragged_1_, double p_mouseDragged_3_, int p_mouseDragged_5_, double p_mouseDragged_6_, double p_mouseDragged_8_) {
        if (this.list.isScrolling()) {
            return this.list.mouseDragged(p_mouseDragged_1_, p_mouseDragged_3_, p_mouseDragged_5_, p_mouseDragged_6_, p_mouseDragged_8_);
        } else {
            return this.colors.mouseDragged(p_mouseDragged_1_, p_mouseDragged_3_, p_mouseDragged_5_, p_mouseDragged_6_, p_mouseDragged_8_)
                ? true
                : super.mouseDragged(p_mouseDragged_1_, p_mouseDragged_3_, p_mouseDragged_5_, p_mouseDragged_6_, p_mouseDragged_8_);
        }
    }

    static {
        pipLocations.add(new Pair(224, 202));
        pipLocations.add(new Pair(230, 203));
        pipLocations.add(new Pair(236, 206));
        pipLocations.add(new Pair(239, 212));
        pipLocations.add(new Pair(240, 218));
        pipLocations.add(new Pair(239, 224));
        pipLocations.add(new Pair(236, 230));
        pipLocations.add(new Pair(230, 233));
        pipLocations.add(new Pair(224, 234));
        pipLocations.add(new Pair(218, 233));
        pipLocations.add(new Pair(212, 230));
        pipLocations.add(new Pair(209, 224));
        pipLocations.add(new Pair(208, 218));
        pipLocations.add(new Pair(209, 212));
        pipLocations.add(new Pair(212, 206));
        pipLocations.add(new Pair(218, 203));
    }

    public class IndexButton extends SheetImageButton {
        boolean isActive;
        int index;

        public IndexButton(
            int x,
            int y,
            int width,
            int height,
            int xTexStart,
            int yTexStart,
            int hoverOffset,
            ResourceLocation textureFile,
            int texWidth,
            int texHeight,
            OnPress clickHandler,
            int index,
            boolean active
        ) {
            super(x, y, width, height, xTexStart, yTexStart, hoverOffset, textureFile, texWidth, texHeight, clickHandler, Component.literal(""));
            this.index = index;
            this.isActive = active;
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mousex, int mousey, float partialTick) {
            super.renderWidget(pGuiGraphics, mousex, mousey, partialTick);
            if (this.active && this.visible) {
                boolean left = this.index > 8;
                ItemStack spellStack = ((ContainerRoteBook)GuiRoteBook.this.menu).getStack(this.index - 1);
                pGuiGraphics.renderItem(spellStack, left ? this.getX() + 18 : this.getX() + 3, this.getY() + 3);
                if (this.isHoveredOrFocused()) {
                    GuiRoteBook.this.hoveredIndex = this.index - 1;
                }
            }
        }

        public void playDownSound(SoundManager soundHandler) {
            soundHandler.play(SimpleSoundInstance.forUI(SFX.Gui.PAGE_FLIP, (float)(0.8 + Math.random() * 0.4)));
        }
    }

    class ModelButton extends Button {
        public ItemStack icon = new ItemStack(ItemInit.SPELL.get());

        public ModelButton(int x, int y, int index, OnPress pressedAction) {
            super(x, y, 16, 16, Component.literal(""), pressedAction, DEFAULT_NARRATION);
            ItemSpell.setCustomIcon(this.icon, index);
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            pGuiGraphics.renderItem(this.icon, this.getX(), this.getY());
        }

        public void setFocused(boolean focus) {
        }
    }
}
