package com.mna.gui.item;

import com.mna.gui.GuiTextures;
import com.mna.gui.base.GuiJEIDisable;
import com.mna.gui.containers.item.ContainerSpellName;
import com.mna.items.ItemInit;
import com.mna.items.SpellIconList;
import com.mna.items.sorcery.ItemSpell;
import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.Button.CreateNarration;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class GuiSpellNaming extends GuiJEIDisable<ContainerSpellName> {
    private int page = 0;
    private int numPages = 0;
    EditBox nameBox;
    Component nameValue;
    GuiSpellNaming.ModelButton currentButton;
    ArrayList<GuiSpellNaming.ModelButton> iconButtons;
    private Button prev;
    private Button next;

    public GuiSpellNaming(ContainerSpellName screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 256;
        this.imageHeight = 256;
        this.iconButtons = new ArrayList<>();
        this.numPages = (int)Math.floor(SpellIconList.ALL.length / 100.0F);
    }

    protected void init() {
        super.init();
        int i = this.leftPos;
        int j = this.topPos;
        this.currentButton = new GuiSpellNaming.ModelButton(i + 12, j + 7, -1, btn -> {});
        this.addRenderableOnly(this.currentButton);
        this.nameBox = new EditBox(this.minecraft.font, i + this.imageWidth / 2 - 80, j + 7, 160, 16, this.nameValue);
        this.nameBox.setValue(((ContainerSpellName)this.menu).getName());
        this.nameBox.setMaxLength(60);
        this.nameBox.setResponder(this::nameChanged);
        this.nameBox.setCanLoseFocus(false);
        this.nameBox.setFocused(true);
        this.setFocused(this.nameBox);
        this.page = 0;
        this.addRenderableWidget(
            new SheetImageButton(
                this.leftPos + this.imageWidth - 28, this.topPos + 7, 15, 18, 222, 7, 0, GuiTextures.Items.SPELL_CUSTOMIZE, 256, 256, button -> this.onClose()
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
        this.addRenderableWidget(this.nameBox);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.onClose();
            return true;
        } else if (this.nameBox.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        } else {
            return this.nameBox.isFocused() && this.nameBox.isVisible() && keyCode != 256 ? true : super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1 && this.nameBox.isMouseOver(mouseX, mouseY)) {
            this.nameBox.setValue("");
        }

        super.mouseClicked(mouseX, mouseY, button);
        this.setFocused(this.nameBox);
        return false;
    }

    private void nameChanged(String newName) {
        ((ContainerSpellName)this.menu).setName(newName);
    }

    private void initIconButtons() {
        for (GuiSpellNaming.ModelButton button : this.iconButtons) {
            this.removeWidget(button);
        }

        this.iconButtons.clear();
        int x = this.leftPos + 26;
        int y = this.topPos + 40;
        int count = 1;

        for (int i = this.page * 100; i < SpellIconList.ALL.length; i++) {
            int idx = i;
            GuiSpellNaming.ModelButton btn = new GuiSpellNaming.ModelButton(x, y, i, button -> {
                ((ContainerSpellName)this.menu).setIconIndex(idx);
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

        ItemSpell.setCustomIcon(this.currentButton.icon, ((ContainerSpellName)this.menu).getIconIndex());
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float pPartialTick, int pMouseX, int pMouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = this.leftPos;
        int j = this.topPos;
        int bannerWidth = 246;
        int bannerHeight = 30;
        pGuiGraphics.blit(
            GuiTextures.Items.SPELL_CUSTOMIZE, i + this.imageWidth / 2 - bannerWidth / 2, j, 0.0F, 0.0F, bannerWidth, bannerHeight, this.imageWidth, this.imageHeight
        );
        int iconsWidth = 219;
        int iconsHeight = 219;
        pGuiGraphics.blit(
            GuiTextures.Items.SPELL_CUSTOMIZE,
            i + this.imageWidth / 2 - iconsWidth / 2,
            j + 33,
            0.0F,
            31.0F,
            iconsWidth,
            iconsHeight,
            this.imageWidth,
            this.imageHeight
        );
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY) {
    }

    class ModelButton extends Button {
        public ItemStack icon = new ItemStack(ItemInit.SPELL.get());

        public ModelButton(int x, int y, int index, OnPress pressedAction) {
            super(x, y, 16, 16, Component.literal(""), pressedAction, new CreateNarration() {
                public MutableComponent createNarrationMessage(Supplier<MutableComponent> pMessageSupplier) {
                    return Component.empty();
                }
            });
            ItemSpell.setCustomIcon(this.icon, index);
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            pGuiGraphics.renderItem(this.icon, this.getX(), this.getY());
        }

        public void setFocused(boolean focus) {
        }
    }
}
