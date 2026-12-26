package com.murllo.beacon.mixin.client;

import com.murllo.beacon.BeaconConfig;
import com.murllo.beacon.BeaconRules;
import com.murllo.beacon.BeaconUpgradeRules;
import com.murllo.beacon.MurlloBeaconMenuAccess;
import com.murllo.beacon.client.BeaconEffects;
import com.murllo.beacon.client.BeaconGuiWidgets;
import com.murllo.beacon.client.BeaconVisualPanel;
import com.murllo.beacon.network.ActivateBeaconPayload;
import com.murllo.beacon.network.TogglePauseBeaconPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Mixin(BeaconScreen.class)
public abstract class BeaconScreenMixin extends AbstractContainerScreen<BeaconMenu> {
    @Unique
    private static final ResourceLocation MURLLO_BEACON_LOCATION = ResourceLocation.withDefaultNamespace("textures/gui/container/beacon.png");
    @Unique
    private static final int MURLLO_X_SHIFT = 13;

    @Shadow
    @Final
    private List<?> beaconButtons;

    @Unique
    @Nullable
    private Holder<MobEffect> murllo$selectedEffect;
    @Unique
    private int murllo$selectedAmplifier = 0;
    @Unique
    private boolean murllo$effectDrawerOpen = false;
    @Unique
    private boolean murllo$amplifierDrawerOpen = false;
    @Unique
    private boolean murllo$syncedInitial = false;
    @Unique
    private int murllo$flashTicks = 0;
    @Unique
    private BeaconGuiWidgets.EffectSelectorButton murllo$effectSelector;
    @Unique
    private BeaconGuiWidgets.AmplifierSelectorButton murllo$amplifierSelector;
    @Unique
    private final List<BeaconGuiWidgets.EffectDrawerButton> murllo$effectDrawerButtons = new ArrayList<>();
    @Unique
    private final List<BeaconGuiWidgets.AmplifierDrawerButton> murllo$amplifierDrawerButtons = new ArrayList<>();
    @Unique
    private BeaconGuiWidgets.ActionSpriteButton murllo$confirmButton;
    @Unique
    private BeaconGuiWidgets.PauseToggleButton murllo$pauseButton;
    @Unique
    private final BeaconVisualPanel murllo$visualPanel = new BeaconVisualPanel();
    @Unique
    @Nullable
    private List<Component> murllo$pendingTooltip;

    protected BeaconScreenMixin(BeaconMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Unique
    private void murllo$triggerFlash() {
        this.murllo$flashTicks = 20;
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void murllo$sizeScreen(CallbackInfo ci) {
        this.imageWidth = BeaconVisualPanel.PANEL_WIDTH;
        this.imageHeight = BeaconVisualPanel.PANEL_HEIGHT;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void murllo$init(CallbackInfo ci) {
        // Reserve top margin for the 18px tab bar even at high GUI scales (e.g. 1280x720 @ scale 3 = 240px tall).
        int minTop = BeaconVisualPanel.TAB_HEIGHT + 2;
        if (this.topPos < minTop) {
            this.topPos = Math.max(BeaconVisualPanel.TAB_HEIGHT, Math.min(minTop, this.height - this.imageHeight));
        }

        for (Object obj : this.beaconButtons) {
            if (obj instanceof AbstractWidget widget) {
                widget.visible = false;
                widget.active = false;
            }
        }
        this.beaconButtons.clear();
        this.murllo$effectDrawerButtons.clear();
        this.murllo$amplifierDrawerButtons.clear();

        int xo = this.leftPos;
        int yo = this.topPos;

        this.addRenderableWidget(new BeaconGuiWidgets.CloseCornerButton(xo + this.imageWidth - 17, yo + 5, () -> {
            this.murllo$visualPanel.flushPendingCommit();
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.closeContainer();
            }
        }));

        this.murllo$effectSelector = this.addRenderableWidget(new BeaconGuiWidgets.EffectSelectorButton(xo + 116 + MURLLO_X_SHIFT, yo + 22, () -> {
            this.murllo$effectDrawerOpen = !this.murllo$effectDrawerOpen;
            if (this.murllo$effectDrawerOpen) {
                this.murllo$amplifierDrawerOpen = false;
            }
            this.murllo$updateWidgets();
        }));

        this.murllo$amplifierSelector = this.addRenderableWidget(new BeaconGuiWidgets.AmplifierSelectorButton(xo + 172 + MURLLO_X_SHIFT, yo + 22, () -> {
            this.murllo$amplifierDrawerOpen = !this.murllo$amplifierDrawerOpen;
            if (this.murllo$amplifierDrawerOpen) {
                this.murllo$effectDrawerOpen = false;
            }
            this.murllo$updateWidgets();
        }));

        for (int i = 0; i < BeaconRules.EFFECTS.size(); i++) {
            BeaconRules.EffectSpec spec = BeaconRules.EFFECTS.get(i);
            int col = i % 5;
            int row = i / 5;
            int bx = xo + 98 + MURLLO_X_SHIFT + col * 24;
            int by = yo + 47 + row * 24;
            BeaconGuiWidgets.EffectDrawerButton btn = this.addRenderableWidget(new BeaconGuiWidgets.EffectDrawerButton(bx, by, spec, () -> {
                this.murllo$selectedEffect = spec.effect();
                this.murllo$selectedAmplifier = 0;
                this.murllo$syncedInitial = true;
                this.murllo$effectDrawerOpen = false;
                this.murllo$amplifierDrawerOpen = false;
                this.murllo$updateWidgets();
            }, this::murllo$triggerFlash));
            this.murllo$effectDrawerButtons.add(btn);
        }

        for (int amp = 0; amp < BeaconRules.MAX_PYRAMID_LEVELS; amp++) {
            int finalAmp = amp;
            int col = amp % 5;
            int row = amp / 5;
            int bx = xo + 98 + MURLLO_X_SHIFT + col * 24;
            int by = yo + 47 + row * 24;
            BeaconGuiWidgets.AmplifierDrawerButton btn = this.addRenderableWidget(new BeaconGuiWidgets.AmplifierDrawerButton(bx, by, finalAmp, () -> {
                this.murllo$selectedAmplifier = finalAmp;
                this.murllo$syncedInitial = true;
                this.murllo$amplifierDrawerOpen = false;
                this.murllo$updateWidgets();
            }, this::murllo$triggerFlash));
            this.murllo$amplifierDrawerButtons.add(btn);
        }

        this.murllo$confirmButton = this.addRenderableWidget(new BeaconGuiWidgets.ActionSpriteButton(
            xo + 164 + MURLLO_X_SHIFT, yo + 107, BeaconGuiWidgets.CONFIRM_SPRITE, CommonComponents.GUI_DONE, () -> {
                if (this.murllo$selectedEffect != null && this.minecraft != null && this.minecraft.player != null) {
                    this.murllo$visualPanel.flushPendingCommit();
                    int effectId = BeaconMenu.encodeEffect(this.murllo$selectedEffect);
                    PacketDistributor.sendToServer(new ActivateBeaconPayload(effectId, this.murllo$selectedAmplifier));
                    this.minecraft.player.closeContainer();
                }
            }
        ));

        this.murllo$pauseButton = this.addRenderableWidget(new BeaconGuiWidgets.PauseToggleButton(
            xo + 190 + MURLLO_X_SHIFT, yo + 107,
            () -> PacketDistributor.sendToServer(new TogglePauseBeaconPayload())
        ));

        this.murllo$visualPanel.syncFromOpenedBeaconIfNeeded();
        this.murllo$rebuildVisualWidgets();
    }

    @Unique
    private void murllo$rebuildVisualWidgets() {
        this.murllo$visualPanel.buildWidgets(
            this.leftPos, this.topPos,
            this::addRenderableWidget,
            this::murllo$rebuildVisualWidgets,
            this::removeWidget
        );
        this.murllo$updateWidgets();
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void murllo$containerTick(CallbackInfo ci) {
        if (this.murllo$flashTicks > 0) {
            this.murllo$flashTicks--;
        }
        if (this.murllo$visualPanel.syncFromOpenedBeaconIfNeeded()) {
            this.murllo$rebuildVisualWidgets();
        }
        this.murllo$visualPanel.tick();
        if (!this.murllo$syncedInitial && this.menu instanceof MurlloBeaconMenuAccess access
            && access.murllo$isActivated() && this.menu.getPrimaryEffect() != null) {
            this.murllo$selectedEffect = this.menu.getPrimaryEffect();
            this.murllo$selectedAmplifier = access.murllo$getAmplifier();
            this.murllo$syncedInitial = true;
        }
        this.murllo$updateWidgets();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.murllo$visualPanel.activeTab() != BeaconVisualPanel.Tab.POWER) {
            for (var child : this.children()) {
                if (child.mouseClicked(mouseX, mouseY, button)) {
                    if (!(child instanceof net.minecraft.client.gui.components.EditBox)) {
                        this.murllo$visualPanel.unfocusTextInput();
                    }
                    this.setFocused(child);
                    if (button == 0) {
                        this.setDragging(true);
                    }
                    return true;
                }
            }
            this.murllo$visualPanel.unfocusTextInput();
            this.setFocused(null);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.murllo$visualPanel.isTextInputFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                this.murllo$visualPanel.submitRename();
                return true;
            }
            this.murllo$visualPanel.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.murllo$visualPanel.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.murllo$visualPanel.mouseScrolled(scrollY, this::murllo$rebuildVisualWidgets)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.getFocused() != null && this.isDragging() && button == 0) {
            if (this.getFocused().mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
                return true;
            }
        }
        if (this.murllo$visualPanel.activeTab() != BeaconVisualPanel.Tab.POWER) {
            return false;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.murllo$visualPanel.activeTab() != BeaconVisualPanel.Tab.POWER) {
            this.setDragging(false);
            if (this.getFocused() != null) {
                this.getFocused().mouseReleased(mouseX, mouseY, button);
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void removed() {
        this.murllo$visualPanel.flushPendingCommit();
        if (this.menu instanceof MurlloBeaconMenuAccess access) {
            access.murllo$setSlotsActive(true);
        }
        super.removed();
    }

    @Unique
    private void murllo$updateWidgets() {
        if (this.murllo$effectSelector == null) {
            return;
        }
        boolean powerTab = this.murllo$visualPanel.activeTab() == BeaconVisualPanel.Tab.POWER;
        if (this.menu instanceof MurlloBeaconMenuAccess access) {
            access.murllo$setSlotsActive(powerTab);
        }
        if (!powerTab) {
            this.murllo$effectSelector.visible = false;
            this.murllo$amplifierSelector.visible = false;
            for (BeaconGuiWidgets.EffectDrawerButton btn : this.murllo$effectDrawerButtons) btn.visible = false;
            for (BeaconGuiWidgets.AmplifierDrawerButton btn : this.murllo$amplifierDrawerButtons) btn.visible = false;
            this.murllo$confirmButton.visible = false;
            this.murllo$pauseButton.visible = false;
            return;
        }

        int levels = this.menu.getLevels();
        BeaconRules.EffectSpec spec = BeaconRules.findEffectSpec(this.murllo$selectedEffect);
        this.murllo$effectSelector.visible = true;
        this.murllo$effectSelector.sync(this.murllo$selectedEffect, this.murllo$effectDrawerOpen);
        this.murllo$amplifierSelector.sync(this.murllo$selectedAmplifier, this.murllo$amplifierDrawerOpen, spec != null);
        for (BeaconGuiWidgets.EffectDrawerButton btn : this.murllo$effectDrawerButtons) {
            btn.sync(levels, this.murllo$selectedEffect, this.murllo$effectDrawerOpen);
        }
        for (BeaconGuiWidgets.AmplifierDrawerButton btn : this.murllo$amplifierDrawerButtons) {
            btn.sync(spec, levels, this.murllo$selectedAmplifier, this.murllo$amplifierDrawerOpen);
        }
        boolean canConfirm = false;
        boolean activated = false;
        boolean paused = false;
        if (this.menu instanceof MurlloBeaconMenuAccess access) {
            activated = access.murllo$isActivated();
            paused = access.murllo$isPaused();
            if (this.murllo$selectedEffect != null) {
                int requiredTier = BeaconRules.getRequiredTier(this.murllo$selectedEffect, this.murllo$selectedAmplifier);
                int paidTier = access.murllo$getPaidTier();
                canConfirm = BeaconRules.isEffectValid(this.murllo$selectedEffect, this.murllo$selectedAmplifier, levels)
                    && BeaconRules.hasValidUpgradePayment(paidTier, requiredTier, access.murllo$getPaymentStack());
            }
        }
        this.murllo$confirmButton.visible = true;
        this.murllo$confirmButton.active = canConfirm;
        this.murllo$pauseButton.visible = true;
        this.murllo$pauseButton.sync(activated, paused);
    }

    @Inject(method = "renderLabels", at = @At("HEAD"), cancellable = true)
    private void murllo$renderLabels(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        if (this.murllo$visualPanel.activeTab() != BeaconVisualPanel.Tab.POWER) {
            return;
        }
        graphics.drawCenteredString(this.font, "Pyramid", 48 + MURLLO_X_SHIFT, 9, 0xFFD9E3F5);
        graphics.drawCenteredString(this.font, "Effect", 127 + MURLLO_X_SHIFT, 9, 0xFFD9E3F5);
        if (this.murllo$selectedEffect != null) {
            graphics.drawCenteredString(this.font, "Level", 183 + MURLLO_X_SHIFT, 9, 0xFFD9E3F5);
        } else {
            graphics.drawCenteredString(this.font, "Select an effect", 70 + MURLLO_X_SHIFT, 114, 0xFF8C9AB3);
        }
    }

    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void murllo$renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        this.murllo$pendingTooltip = null;
        int xo = this.leftPos;
        int yo = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;
        BeaconVisualPanel.Tab tab = this.murllo$visualPanel.activeTab();

        // Upgraded dark obsidian-slate panel frame shared across all 6 tabs.
        graphics.fill(xo, yo, xo + w, yo + h, 0xEC101724);
        graphics.renderOutline(xo, yo, w, h, 0xFF2B3A54);
        graphics.renderOutline(xo + 1, yo + 1, w - 2, h - 2, 0xFF1A2538);
        graphics.fill(xo + 2, yo + 1, xo + w - 2, yo + 2, tab.accent);

        if (tab != BeaconVisualPanel.Tab.POWER) {
            this.murllo$visualPanel.renderVisualTabDecorations(graphics, this.font, xo, yo);
            return;
        }

        // Power tab interior cards.
        murllo$drawDarkCard(graphics, xo + 10 + MURLLO_X_SHIFT, yo + 20, 76, 76, 0xFF0A101B);
        this.murllo$drawPyramid(graphics, xo + 48 + MURLLO_X_SHIFT, yo + 20);
        murllo$drawDarkCard(graphics, xo + 92 + MURLLO_X_SHIFT, yo + 20, 130, 76, 0xFF151E2E);
        if (this.murllo$effectDrawerOpen || (this.murllo$amplifierDrawerOpen && this.murllo$selectedEffect != null)) {
            murllo$drawDarkCard(graphics, xo + 95 + MURLLO_X_SHIFT, yo + 45, 124, 50, 0xFF0E1624);
        }

        // Cost tray & payment slot.
        murllo$drawDarkCard(graphics, xo + 10 + MURLLO_X_SHIFT, yo + 106, 122, 24, 0xFF141D2C);
        graphics.blit(MURLLO_BEACON_LOCATION, xo + 135 + MURLLO_X_SHIFT, yo + 109, 135, 109, 18, 18);

        // Player inventory + hotbar slot grid blitted cleanly from vanilla beacon texture.
        graphics.fill(xo + 10, yo + 133, xo + w - 10, yo + 134, 0x554B6584);
        graphics.blit(MURLLO_BEACON_LOCATION, xo + 35 + MURLLO_X_SHIFT, yo + 136, 35, 136, 162, 76);

        // Compact Custom FX indicator in the left margin beside the inventory grid (x = xo + 5..44 < 48).
        if (this.murllo$visualPanel.isCustomized()) {
            int px = xo + 5;
            int py = yo + 140;
            graphics.fill(px, py, px + 39, py + 22, 0xCC132336);
            graphics.renderOutline(px, py, 39, 22, 0xFF4BE8D8);
            graphics.drawCenteredString(this.font, "Custom", px + 20, py + 3, 0xFF4BE8D8);
            graphics.drawCenteredString(this.font, "Visuals", px + 20, py + 12, 0xFFB8D4EC);
        }

        this.murllo$drawCostsAndTooltip(graphics, xo + MURLLO_X_SHIFT, yo, mouseX, mouseY);
        if (mouseX >= xo + 10 + MURLLO_X_SHIFT && mouseX <= xo + 86 + MURLLO_X_SHIFT
            && mouseY >= yo + 20 && mouseY <= yo + 96) {
            this.murllo$pendingTooltip = this.murllo$buildPyramidTooltip();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void murllo$renderDeferredTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (this.murllo$pendingTooltip != null && !this.murllo$pendingTooltip.isEmpty()) {
            graphics.renderComponentTooltip(this.font, this.murllo$pendingTooltip, mouseX, mouseY);
            this.murllo$pendingTooltip = null;
        }
    }

    @Unique
    private static void murllo$drawDarkCard(GuiGraphics graphics, int x, int y, int w, int h, int fillColor) {
        graphics.fill(x, y, x + w, y + h, fillColor);
        graphics.fill(x, y, x + w, y + 1, 0xFF0A0F18);
        graphics.fill(x, y, x + 1, y + h, 0xFF0A0F18);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF2E3F5B);
        graphics.fill(x + w - 1, y, x + w, y + h, 0xFF2E3F5B);
    }

    @Unique
    private void murllo$drawPyramid(GuiGraphics graphics, int cx, int boxTop) {
        int levels = this.menu.getLevels();
        boolean running = this.menu instanceof MurlloBeaconMenuAccess access && access.murllo$isActivated() && !access.murllo$isPaused();
        boolean flashRed = this.murllo$flashTicks > 0 && (this.murllo$flashTicks / 3) % 2 == 1;
        BeaconEffects fx = this.murllo$visualPanel.workingEffects();
        int customBeam = this.murllo$visualPanel.isCustomized() && fx.funnelColor == BeaconEffects.Tint.CUSTOM
            ? (0xFF000000 | (fx.funnelRgb & 0xFFFFFF))
            : -8718868;
        int beamOuter = flashRed ? -3399134 : (running ? customBeam : -10855846);
        int beamInner = flashRed ? -39322 : (running ? -1 : -7697782);
        graphics.fill(cx - 2, boxTop + 3, cx + 2, boxTop + 17, beamOuter);
        graphics.fill(cx - 1, boxTop + 3, cx + 1, boxTop + 17, beamInner);
        int beaconBase = flashRed ? -2084816 : -1652686;
        int beaconLight = flashRed ? -34696 : -3467;
        int beaconDark = flashRed ? -7400428 : -5866480;
        graphics.fill(cx - 3, boxTop + 17, cx + 3, boxTop + 22, beaconBase);
        graphics.fill(cx - 3, boxTop + 17, cx + 3, boxTop + 18, beaconLight);
        graphics.fill(cx - 3, boxTop + 21, cx + 3, boxTop + 22, beaconDark);
        for (int layer = 1; layer <= BeaconRules.MAX_PYRAMID_LEVELS; layer++) {
            boolean lit = layer <= levels;
            int width = 10 + (layer - 1) * 6;
            int half = width / 2;
            int ly = boxTop + 22 + (layer - 1) * 5;
            int baseCol, lightCol, darkCol;
            if (flashRed) {
                baseCol = -3399134;
                lightCol = -41378;
                darkCol = -8777712;
            } else if (lit) {
                baseCol = -13710247;
                lightCol = -8519777;
                darkCol = -15238604;
            } else {
                baseCol = -14994654;
                lightCol = -14005709;
                darkCol = -15720170;
            }
            graphics.fill(cx - half, ly, cx + half, ly + 5, baseCol);
            graphics.fill(cx - half, ly, cx + half, ly + 1, lightCol);
            graphics.fill(cx - half, ly + 4, cx + half, ly + 5, darkCol);
            for (int bx = cx - half + 6; bx < cx + half; bx += 6) {
                graphics.fill(bx, ly + 1, bx + 1, ly + 4, darkCol);
            }
        }
    }

    @Unique
    private void murllo$drawCostsAndTooltip(GuiGraphics graphics, int xo, int yo, int mouseX, int mouseY) {
        if (this.murllo$selectedEffect == null) {
            return;
        }
        int tier = BeaconRules.getRequiredTier(this.murllo$selectedEffect, this.murllo$selectedAmplifier);
        int paidTier = this.menu instanceof MurlloBeaconMenuAccess access ? access.murllo$getPaidTier() : 0;
        if (tier <= paidTier) {
            int trayX = xo + 10;
            int trayY = yo + 106;
            graphics.renderOutline(trayX + 1, trayY + 1, 120, 22, 0xFF3CCF7A);
            graphics.drawCenteredString(this.font, "Paid (Tier " + paidTier + ") \u00B7 Free", trayX + 61, trayY + 8, 0xFF6CFF9A);
            if (mouseX >= trayX && mouseX < trayX + 122 && mouseY >= trayY && mouseY < trayY + 24) {
                this.murllo$pendingTooltip = List.of(
                    Component.literal("Already Paid (Tier " + paidTier + ")").withStyle(s -> s.withColor(0x55FF55)),
                    Component.literal("Tier " + tier + " is covered — activate or switch for free.")
                        .withStyle(s -> s.withColor(0xAAAAAA))
                );
            }
            return;
        }
        List<BeaconRules.CostOption> costs = BeaconRules.getUpgradeCosts(paidTier, tier);
        ItemStack paymentStack = this.menu instanceof MurlloBeaconMenuAccess access ? access.murllo$getPaymentStack() : ItemStack.EMPTY;
        for (int i = 0; i < costs.size(); i++) {
            BeaconRules.CostOption option = costs.get(i);
            int ix = xo + 14 + i * 22;
            int iy = yo + 110;
            ItemStack display = new ItemStack(option.item(), option.count());
            boolean satisfied = !paymentStack.isEmpty() && paymentStack.is(option.item()) && paymentStack.getCount() >= option.count();
            if (satisfied) {
                graphics.renderOutline(ix - 1, iy - 1, 18, 18, -12786082);
            }
            graphics.renderItem(display, ix, iy);
            graphics.renderItemDecorations(this.font, display, ix, iy, String.valueOf(option.count()));
            if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                String costNote = paidTier > 0
                    ? ("Upgrade cost: Tier " + paidTier + " \u2192 Tier " + tier + " (difference)")
                    : ("Activation cost (Tier " + tier + ")");
                this.murllo$pendingTooltip = List.of(
                    Component.literal(option.count() + "x ").append(display.getHoverName()),
                    Component.literal(costNote).withStyle(s -> s.withColor(paidTier > 0 ? 0x6CFF9A : 0xAAAAAA))
                );
            }
        }
    }

    @Unique
    private List<Component> murllo$buildPyramidTooltip() {
        int levels = this.menu.getLevels();
        int iron = 0, gold = 0, emerald = 0, diamond = 0, netherite = 0, modded = 0, paidTier = 0;
        if (this.menu instanceof MurlloBeaconMenuAccess access) {
            iron = access.murllo$getIronCount();
            gold = access.murllo$getGoldCount();
            emerald = access.murllo$getEmeraldCount();
            diamond = access.murllo$getDiamondCount();
            netherite = access.murllo$getNetheriteCount();
            modded = access.murllo$getModdedCount();
            paidTier = access.murllo$getPaidTier();
        }
        int radius = BeaconRules.calculateRadius(levels, iron, gold, emerald, diamond, netherite, modded);
        int powerScore = BeaconUpgradeRules.calculatePyramidPowerScore(iron, gold, emerald, diamond, netherite, modded);
        int levelColor = levels > 0 ? 0x55FF55 : 0xFF5555;
        double seconds = levels > 0 ? BeaconRules.durationSeconds(radius) : 0.0;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Pyramid Level " + levels + "/10").withStyle(s -> s.withColor(levelColor)));
        if (levels >= BeaconRules.MAX_PYRAMID_LEVELS) {
            lines.add(Component.literal("Power Score: " + powerScore + " (Max Tier)").withStyle(s -> s.withColor(0xFFD966)));
        } else {
            int nextTier = Math.max(1, levels + 1);
            int nextReq = BeaconUpgradeRules.tierBlockThreshold(nextTier);
            lines.add(Component.literal("Power Score: " + powerScore + " / " + nextReq + " (Tier " + nextTier + ")")
                .withStyle(s -> s.withColor(0x9BE7FF)));
        }
        if (paidTier > 0) {
            lines.add(Component.literal("Paid Tier: " + paidTier + "/10 (retained)").withStyle(s -> s.withColor(0x6CFF9A)));
        }
        String radiusText = radius > 0
            ? String.format(Locale.ROOT, "Radius: %d blocks (%.1f chunks)", radius, radius / 16.0)
            : "Radius: 0 blocks";
        lines.add(Component.literal(radiusText).withStyle(s -> s.withColor(0xFFFFFF)));
        lines.add(Component.literal("Duration: " + String.format(Locale.ROOT, "%.1fs", seconds)).withStyle(s -> s.withColor(0xFFFFFF)));
        lines.add(Component.literal("Pyramid blocks (tier value):").withStyle(s -> s.withColor(0xFFAA00)));
        lines.add(Component.literal("Iron: " + iron + " (" + BeaconConfig.ironTierValue() + "x)").withStyle(s -> s.withColor(0xDDDDDD)));
        lines.add(Component.literal("Gold: " + gold + " (" + BeaconConfig.goldTierValue() + "x)").withStyle(s -> s.withColor(0xFFFF55)));
        lines.add(Component.literal("Emerald: " + emerald + " (" + BeaconConfig.emeraldTierValue() + "x)").withStyle(s -> s.withColor(0x55FF55)));
        lines.add(Component.literal("Diamond: " + diamond + " (" + BeaconConfig.diamondTierValue() + "x)").withStyle(s -> s.withColor(0x55FFFF)));
        lines.add(Component.literal("Netherite: " + netherite + " (" + BeaconConfig.netheriteTierValue() + "x)").withStyle(s -> s.withColor(0xCC66FF)));
        if (BeaconRules.hasModdedBaseBlocks() || modded > 0) {
            lines.add(Component.literal("Strange blocks: " + modded + " (" + BeaconConfig.moddedTierValue() + "x)").withStyle(s -> s.withColor(0xFF55FF)));
        }
        return lines;
    }
}
