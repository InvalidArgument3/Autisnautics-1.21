package com.mna.gui.block;

import com.mna.ManaAndArtifice;
import com.mna.api.config.ClientConfigValues;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.sound.SFX;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.gui.GuiTextures;
import com.mna.gui.containers.block.ContainerRunescribingTable;
import com.mna.guide.recipe.RecipeRunescribing;
import com.mna.items.ItemInit;
import com.mna.recipes.runeforging.RunescribingRecipe;
import com.mna.tools.math.MathUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.apache.commons.lang3.mutable.MutableInt;
import com.mna.port.ItemHelper;
import com.mna.port.capabilities.Opt;

public class GuiRunescribingTable extends AbstractContainerScreen<ContainerRunescribingTable> {
    public static final int LEFT_PANEL_WIDTH = 198;
    public static final int RIGHT_PANEL_WIDTH = 111;
    public static final int PANEL_PADDING = 5;
    public static final int PANEL_HEIGHT = 238;
    long mutex_h = 0L;
    long mutex_v = 0L;
    RecipeRunescribing recipe;
    boolean hasRequiredItems;

    public GuiRunescribingTable(ContainerRunescribingTable screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 314;
        this.imageHeight = 256;
        this.recipe = new RecipeRunescribing(324, 70);
    }

    protected void init() {
        super.init();
        this.reinitializeButtons();
    }

    private void reinitializeButtons() {
        this.clearWidgets();
        this.mutex_h = ((ContainerRunescribingTable)this.menu).getHMutex();
        this.mutex_v = ((ContainerRunescribingTable)this.menu).getVMutex();
        if (((ContainerRunescribingTable)this.menu).hasRequiredItems()) {
            long count = 0L;

            for (int i = 0; i < 7; i++) {
                for (int j = 0; j < 8; j++) {
                    long loopCount = count;
                    this.addRenderableWidget(
                        new GuiRunescribingTable.ChiselImageButton(
                            this.leftPos + 49 + i * 16,
                            this.topPos + 13 + j * 16,
                            4,
                            16,
                            215,
                            224,
                            16,
                            GuiTextures.WizardLab.RUNESCRIBING_TABLE,
                            256,
                            256,
                            (this.mutex_v & 1L << (int)loopCount) != 0L,
                            button -> {
                                boolean value = ((GuiRunescribingTable.ChiselImageButton)button).getValue();
                                if (!value || ((ContainerRunescribingTable)this.menu).canUndo(ManaAndArtifice.instance.proxy.getClientPlayer())) {
                                    ((GuiRunescribingTable.ChiselImageButton)button).toggle();
                                    if (!value) {
                                        this.mutex_v |= 1L << (int)loopCount;
                                    } else {
                                        this.mutex_v &= ~(1L << (int)loopCount);
                                    }

                                    this.onMutexChanged(this.minecraft.player, value);
                                }
                            }
                        )
                    );
                    this.addRenderableWidget(
                        new GuiRunescribingTable.ChiselImageButton(
                            this.leftPos + 36 + j * 16,
                            this.topPos + 27 + i * 16,
                            16,
                            4,
                            224,
                            211,
                            4,
                            GuiTextures.WizardLab.RUNESCRIBING_TABLE,
                            256,
                            256,
                            (this.mutex_h & 1L << (int)loopCount) != 0L,
                            button -> {
                                boolean value = ((GuiRunescribingTable.ChiselImageButton)button).getValue();
                                if (!value || ((ContainerRunescribingTable)this.menu).canUndo(ManaAndArtifice.instance.proxy.getClientPlayer())) {
                                    ((GuiRunescribingTable.ChiselImageButton)button).toggle();
                                    if (!value) {
                                        this.mutex_h |= 1L << (int)loopCount;
                                    } else {
                                        this.mutex_h &= ~(1L << (int)loopCount);
                                    }

                                    this.onMutexChanged(this.minecraft.player, value);
                                }
                            }
                        )
                    );
                    count++;
                }
            }

            this.setGuideRecipe();
        }
    }

    private void setGuideRecipe() {
        if (this.recipe != null) {
            ItemStack stack = ((ContainerRunescribingTable)this.menu).getSlot(3).getItem();
            if (!stack.isEmpty()) {
                RunescribingRecipe r = ItemInit.RECIPE_SCRAP_RUNESCRIBING.get().getRecipe(stack, this.minecraft.level);
                if (r != null) {
                    this.recipe.init(new ResourceLocation[]{r.getId()});
                    this.recipe.disablePaperBackground();
                    this.recipe.disableLabels();
                    this.recipe.disableOutputRender();
                    this.recipe.active = true;
                    this.recipe.visible = true;
                    return;
                }
            }

            this.recipe.active = false;
            this.recipe.visible = false;
        }
    }

    private void onMutexChanged(Player player, boolean isRemove) {
        if (player != null) {
            Opt.of(PlayerProgressionProvider.get(player))
                .ifPresent(p -> ((ContainerRunescribingTable)this.menu).writeMutex(this.mutex_h, this.mutex_v, player, p.getTier(), isRemove));
        }
    }

    public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(pGuiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(pGuiGraphics, mouseX, mouseY);
        boolean requiredItems = ((ContainerRunescribingTable)this.menu).hasRequiredItems();
        if (!requiredItems && this.children().size() > 0 || requiredItems && !this.hasRequiredItems) {
            this.reinitializeButtons();
        }

        this.hasRequiredItems = requiredItems;
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int mouseX, int mouseY) {
        ItemStack xpBottleStack = new ItemStack(Items.EXPERIENCE_BOTTLE);
        pGuiGraphics.renderItem(xpBottleStack, 10, 79);
        pGuiGraphics.pose().pushPose();
        float scale = 0.479F;
        pGuiGraphics.pose().scale(scale, scale, scale);
        pGuiGraphics.pose().translate(108.0F, -90.0F, 0.0F);
        this.setGuideRecipe();
        if (this.recipe != null && this.recipe.active) {
            this.recipe.render(pGuiGraphics, mouseX, mouseY, 0.0F);
        }

        pGuiGraphics.pose().popPose();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (((ContainerRunescribingTable)this.menu).hasPattern()) {
            long count = 0L;

            for (int i = 0; i < 7; i++) {
                for (int j = 0; j < 8; j++) {
                    if ((this.mutex_h & 1L << (int)count) != 0L) {
                        pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_TABLE, 34 + j * 16, 27 + i * 16, 224, 215, 16, 4);
                    }

                    if ((this.mutex_v & 1L << (int)count) != 0L) {
                        pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_TABLE, 49 + i * 16, 13 + j * 16, 215, 240, 4, 16);
                    }

                    count++;
                }
            }

            for (int x = 0; x < 9; x++) {
                for (int y = 0; y < 9; y++) {
                    pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_TABLE, 34 + x * 16, 12 + y * 16, 2, 2, 250.0F, 208.0F, 6, 6, 256, 256);
                }
            }

            ItemStack stack = ((ContainerRunescribingTable)this.menu).getSlot(3).getItem();
            if (!stack.isEmpty() && this.recipe != null) {
                int tier = this.recipe.getTier();
                MutableInt playerTier = new MutableInt(0);
                Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).ifPresent(p -> playerTier.setValue(p.getTier()));
                int color = tier <= playerTier.getValue() ? ARGB32.color(255, 0, 128, 0) : ARGB32.color(255, 255, 0, 0);
                Component name = Component.translatable(this.recipe.getOutputTranslationKey());
                Component tierPrompt = Component.translatable("gui.mna.item-tier", new Object[]{tier});
                String nameContents = name.getString();
                scale = 0.65F;
                int nameLen = (int)(this.font.width(nameContents) * scale);

                boolean adjusted;
                for (adjusted = false; nameLen > 70; adjusted = true) {
                    nameContents = nameContents.substring(1);
                    nameLen = (int)(this.font.width(nameContents) * scale);
                }

                if (adjusted) {
                    nameContents = "..." + nameContents;
                    nameLen = (int)(this.font.width(nameContents) * scale);
                }

                int tierLen = (int)(this.font.width(tierPrompt) * scale);
                int textX = 219;
                pGuiGraphics.pose().pushPose();
                pGuiGraphics.pose().scale(scale, scale, scale);
                pGuiGraphics.drawString(
                    this.font, nameContents, (int)((textX + 40 - nameLen / 2) / scale), (int)(115.5F / scale), ARGB32.color(255, 255, 255, 255), false
                );
                pGuiGraphics.drawString(this.font, tierPrompt, (int)((textX + 40 - tierLen / 2) / scale), (int)(125.5F / scale), color, false);
                pGuiGraphics.pose().popPose();
            }

            if (ClientConfigValues.ShowRunescribingRecipeMutex) {
                String s = String.format("H: %d", ((ContainerRunescribingTable)this.menu).getHMutex());
                s = String.format("V: %d", ((ContainerRunescribingTable)this.menu).getVMutex());
            }
        }
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = this.leftPos;
        int j = this.topPos;
        pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_TABLE, i, j, 0, 0, 198, 238);
        if (((ContainerRunescribingTable)this.menu).getSlot(0).getItem().isEmpty()) {
            pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_TABLE, i + 8, j + 8, 240, 0, 16, 16);
        }

        if (((ContainerRunescribingTable)this.menu).getSlot(1).getItem().isEmpty()) {
            pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_TABLE, i + 8, j + 32, 240, 17, 16, 16);
        }

        if (((ContainerRunescribingTable)this.menu).hasPattern()) {
            float scale = 3.815F;
            pGuiGraphics.blit(
                GuiTextures.WizardLab.RUNESCRIBING_TABLE,
                i + 31,
                j + 9,
                (int)(220.0F * scale),
                (int)(220.0F * scale),
                (int)(36.0F * scale),
                (int)(36.0F * scale),
                (int)(256.0F * scale),
                (int)(256.0F * scale)
            );
        } else {
            this.clearWidgets();
        }

        Player player = ManaAndArtifice.instance.proxy.getClientPlayer();
        float xpPct = GeneralConfigValues.ExperiencePerRunescribeUndo <= 0
            ? 1.0F
            : MathUtils.clamp01(player.isCreative() ? 1.0F : (float)player.totalExperience / GeneralConfigValues.ExperiencePerRunescribeUndo);
        pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_TABLE, this.leftPos + 9, this.topPos + 75, 236, 0, 3, (int)(20.0F * xpPct));
        pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_EXTRAS, i + 198 + 5, j, 0, 0, 111, 238);
        ItemStack stack = ((ContainerRunescribingTable)this.menu).getSlot(3).getItem();
        if (!stack.isEmpty()) {
            pGuiGraphics.blit(GuiTextures.WizardLab.RUNESCRIBING_EXTRAS, i + 198 + 5 + 17, j + 30, 178, 178, 78, 78);
        }
    }

    protected void slotClicked(Slot slotIn, int slotId, int mouseButton, ClickType type) {
        super.slotClicked(slotIn, slotId, mouseButton, type);
        this.reinitializeButtons();
    }

    public class ChiselImageButton extends SheetImageButton {
        private int padding = 2;
        private boolean isSet = false;

        public ChiselImageButton(
            int xIn,
            int yIn,
            int widthIn,
            int heightIn,
            int xTexStartIn,
            int yTexStartIn,
            int yDiffTextIn,
            ResourceLocation resourceLocationIn,
            int p_i51135_9_,
            int p_i51135_10_,
            boolean initiallySet,
            OnPress onPressIn
        ) {
            super(xIn, yIn, widthIn, heightIn, xTexStartIn, yTexStartIn, yDiffTextIn, resourceLocationIn, p_i51135_9_, p_i51135_10_, onPressIn);
            this.isSet = initiallySet;
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            if (this.visible) {
                this.isHovered = this.isMouseOver(mouseX, mouseY) || this.isSet;
                if (this.isHovered) {
                    this.renderWidget(pGuiGraphics, mouseX, mouseY, partialTicks);
                }
            }
        }

        public boolean isMouseOver(double mouseX, double mouseY) {
            return this.width > this.height
                ? this.active
                    && this.visible
                    && mouseX >= (double)this.getX() + this.padding
                    && mouseY >= this.getY()
                    && mouseX < this.getX() + this.width - this.padding
                    && mouseY < this.getY() + this.height
                : this.active
                    && this.visible
                    && mouseX >= this.getX()
                    && mouseY >= (double)this.getY() + this.padding
                    && mouseX < this.getX() + this.width
                    && mouseY < this.getY() + this.height - this.padding;
        }

        public void playDownSound(SoundManager soundHandler) {
            soundHandler.play(SimpleSoundInstance.forUI(SFX.Gui.CHISEL, 1.0F));
        }

        public boolean getValue() {
            return this.isSet;
        }

        public void toggle() {
            this.isSet = !this.isSet;
        }
    }
}
