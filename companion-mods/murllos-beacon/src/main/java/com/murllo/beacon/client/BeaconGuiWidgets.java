package com.murllo.beacon.client;

import com.murllo.beacon.BeaconRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.effect.MobEffect;
import org.jetbrains.annotations.Nullable;

public final class BeaconGuiWidgets {
    public static final ResourceLocation BUTTON_DISABLED_SPRITE = ResourceLocation.withDefaultNamespace("container/beacon/button_disabled");
    public static final ResourceLocation BUTTON_SELECTED_SPRITE = ResourceLocation.withDefaultNamespace("container/beacon/button_selected");
    public static final ResourceLocation BUTTON_HIGHLIGHTED_SPRITE = ResourceLocation.withDefaultNamespace("container/beacon/button_highlighted");
    public static final ResourceLocation BUTTON_SPRITE = ResourceLocation.withDefaultNamespace("container/beacon/button");
    public static final ResourceLocation CONFIRM_SPRITE = ResourceLocation.withDefaultNamespace("container/beacon/confirm");
    private static final String[] ROMAN = new String[]{"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private BeaconGuiWidgets() {
    }

    public static String roman(int amplifier) {
        if (amplifier >= 0 && amplifier < ROMAN.length) {
            return ROMAN[amplifier];
        }
        return String.valueOf(amplifier + 1);
    }

    private static ResourceLocation standardSprite(boolean active, boolean selected, boolean hovered) {
        if (!active) return BUTTON_DISABLED_SPRITE;
        if (selected) return BUTTON_SELECTED_SPRITE;
        if (hovered) return BUTTON_HIGHLIGHTED_SPRITE;
        return BUTTON_SPRITE;
    }

    private static void setTint(GuiGraphics graphics, int argb) {
        float a = (float) FastColor.ARGB32.alpha(argb) / 255.0f;
        float r = (float) FastColor.ARGB32.red(argb) / 255.0f;
        float g = (float) FastColor.ARGB32.green(argb) / 255.0f;
        float b = (float) FastColor.ARGB32.blue(argb) / 255.0f;
        graphics.setColor(r, g, b, a);
    }

    public static class CloseCornerButton extends AbstractButton {
        private final Runnable onPressAction;

        public CloseCornerButton(int x, int y, Runnable onPressAction) {
            super(x, y, 12, 12, CommonComponents.GUI_CANCEL);
            this.onPressAction = onPressAction;
            this.setTooltip(Tooltip.create(Component.literal("Close")));
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = this.getX();
            int y = this.getY();
            boolean hovered = this.isHoveredOrFocused();
            int bg = hovered ? -3390396 : -6381922;
            int light = hovered ? -30584 : -2302756;
            int dark = hovered ? -8774628 : -11184811;
            graphics.fill(x, y, x + 12, y + 12, bg);
            graphics.fill(x, y, x + 12, y + 1, light);
            graphics.fill(x, y, x + 1, y + 12, light);
            graphics.fill(x, y + 11, x + 12, y + 12, dark);
            graphics.fill(x + 11, y, x + 12, y + 12, dark);
            int xColor = hovered ? -1 : -13948117;
            for (int i = 0; i < 6; i++) {
                graphics.fill(x + 3 + i, y + 3 + i, x + 4 + i, y + 4 + i, xColor);
                graphics.fill(x + 8 - i, y + 3 + i, x + 9 - i, y + 4 + i, xColor);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static class PauseToggleButton extends AbstractButton {
        private final Runnable onPressAction;
        private boolean paused;

        public PauseToggleButton(int x, int y, Runnable onPressAction) {
            super(x, y, 22, 22, Component.literal("Pause"));
            this.onPressAction = onPressAction;
        }

        public void sync(boolean activated, boolean paused) {
            this.active = activated;
            this.paused = paused;
            if (!activated) {
                this.setTooltip(Tooltip.create(Component.literal("Pause Beacon\nRequires an active beacon").withStyle(s -> s.withColor(0xAAAAAA))));
            } else if (paused) {
                this.setTooltip(Tooltip.create(Component.literal("Resume Beacon").withStyle(s -> s.withColor(0xFFFF55))));
            } else {
                this.setTooltip(Tooltip.create(Component.literal("Pause Beacon").withStyle(s -> s.withColor(0xFFFF55))));
            }
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = this.getX();
            int y = this.getY();
            ResourceLocation bg = standardSprite(this.active, false, this.isHoveredOrFocused());
            if (this.active) {
                int tint = this.isHoveredOrFocused() ? -5520 : -1654219;
                setTint(graphics, tint);
                graphics.blitSprite(bg, x, y, this.width, this.height);
                graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            } else {
                graphics.blitSprite(bg, x, y, this.width, this.height);
            }
            int iconColor = this.active ? -12965888 : -10066330;
            int highlight = this.active ? -2640 : -7829368;
            if (this.active && this.paused) {
                graphics.fill(x + 8, y + 6, x + 10, y + 16, iconColor);
                graphics.fill(x + 10, y + 7, x + 12, y + 15, iconColor);
                graphics.fill(x + 12, y + 8, x + 13, y + 14, iconColor);
                graphics.fill(x + 13, y + 9, x + 14, y + 13, iconColor);
                graphics.fill(x + 14, y + 10, x + 15, y + 12, iconColor);
                graphics.fill(x + 8, y + 6, x + 9, y + 15, highlight);
            } else {
                graphics.fill(x + 7, y + 6, x + 10, y + 16, iconColor);
                graphics.fill(x + 12, y + 6, x + 15, y + 16, iconColor);
                graphics.fill(x + 7, y + 6, x + 8, y + 15, highlight);
                graphics.fill(x + 12, y + 6, x + 13, y + 15, highlight);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static class ActionSpriteButton extends AbstractButton {
        private final ResourceLocation sprite;
        private final Runnable onPressAction;

        public ActionSpriteButton(int x, int y, ResourceLocation sprite, Component label, Runnable onPressAction) {
            super(x, y, 22, 22, label);
            this.sprite = sprite;
            this.onPressAction = onPressAction;
            this.setTooltip(Tooltip.create(label));
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            ResourceLocation bg = standardSprite(this.active, false, this.isHoveredOrFocused());
            graphics.blitSprite(bg, this.getX(), this.getY(), this.width, this.height);
            if (!this.active) {
                setTint(graphics, -8947849);
            }
            graphics.blitSprite(this.sprite, this.getX() + 2, this.getY() + 2, 18, 18);
            if (!this.active) {
                graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static class AmplifierDrawerButton extends AbstractButton {
        private final int amplifier;
        private final Runnable onSelect;
        private final Runnable onLocked;
        private boolean unlocked;
        private boolean selected;

        public AmplifierDrawerButton(int x, int y, int amplifier, Runnable onSelect, Runnable onLocked) {
            super(x, y, 22, 22, CommonComponents.EMPTY);
            this.amplifier = amplifier;
            this.onSelect = onSelect;
            this.onLocked = onLocked;
        }

        public void sync(@Nullable BeaconRules.EffectSpec spec, int pyramidLevels, int currentAmplifier, boolean drawerOpen) {
            if (!drawerOpen || spec == null || this.amplifier > spec.maxAmplifier()) {
                this.visible = false;
                return;
            }
            this.visible = true;
            this.active = true;
            int req = spec.requiredLevelFor(this.amplifier);
            this.unlocked = pyramidLevels >= req;
            this.selected = currentAmplifier == this.amplifier;
            MutableComponent tip = Component.literal("Level " + roman(this.amplifier));
            if (!this.unlocked) {
                tip.append(Component.literal("\nRequires Pyramid Lv. " + req).withStyle(s -> s.withColor(0xFF5555)));
            } else {
                tip.append(Component.literal("\nTier " + req + " cost").withStyle(s -> s.withColor(0xAAAAAA)));
            }
            this.setTooltip(Tooltip.create(tip));
        }

        @Override
        public void onPress() {
            if (this.unlocked) {
                this.onSelect.run();
            } else {
                this.onLocked.run();
            }
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            if (!this.unlocked) {
                graphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, -15461356);
                graphics.renderOutline(this.getX(), this.getY(), this.width, this.height, -12961222);
                graphics.drawCenteredString(font, roman(this.amplifier), this.getX() + 11, this.getY() + 7, -11184811);
            } else {
                ResourceLocation sprite = standardSprite(true, this.selected, this.isHoveredOrFocused());
                graphics.blitSprite(sprite, this.getX(), this.getY(), this.width, this.height);
                int textColor = this.selected ? -8090 : -1;
                graphics.drawCenteredString(font, roman(this.amplifier), this.getX() + 11, this.getY() + 7, textColor);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static class EffectDrawerButton extends AbstractButton {
        private final BeaconRules.EffectSpec spec;
        private final Runnable onSelect;
        private final Runnable onLocked;
        private boolean unlocked;
        private boolean selected;

        public EffectDrawerButton(int x, int y, BeaconRules.EffectSpec spec, Runnable onSelect, Runnable onLocked) {
            super(x, y, 22, 22, CommonComponents.EMPTY);
            this.spec = spec;
            this.onSelect = onSelect;
            this.onLocked = onLocked;
        }

        public void sync(int pyramidLevels, @Nullable Holder<MobEffect> currentEffect, boolean visible) {
            this.visible = visible;
            this.active = true;
            this.unlocked = pyramidLevels >= this.spec.minUnlockLevel();
            this.selected = BeaconRules.sameEffect(this.spec.effect(), currentEffect);
            MutableComponent tip = Component.translatable(this.spec.effect().value().getDescriptionId());
            if (!this.unlocked) {
                tip.append(Component.literal("\nRequires Pyramid Lv. " + this.spec.minUnlockLevel()).withStyle(s -> s.withColor(0xFF5555)));
            }
            this.setTooltip(Tooltip.create(tip));
        }

        @Override
        public void onPress() {
            if (this.unlocked) {
                this.onSelect.run();
            } else {
                this.onLocked.run();
            }
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            TextureAtlasSprite icon = Minecraft.getInstance().getMobEffectTextures().get(this.spec.effect());
            if (!this.unlocked) {
                graphics.blitSprite(BUTTON_DISABLED_SPRITE, this.getX(), this.getY(), this.width, this.height);
                setTint(graphics, -12237499);
                graphics.blit(this.getX() + 2, this.getY() + 2, 0, 18, 18, icon);
                graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
                graphics.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1, -2013265920);
            } else {
                ResourceLocation sprite = standardSprite(true, this.selected, this.isHoveredOrFocused());
                graphics.blitSprite(sprite, this.getX(), this.getY(), this.width, this.height);
                graphics.blit(this.getX() + 2, this.getY() + 2, 0, 18, 18, icon);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static class AmplifierSelectorButton extends AbstractButton {
        private final Runnable onPressAction;
        private int selectedAmplifier = 0;
        private boolean drawerOpen;

        public AmplifierSelectorButton(int x, int y, Runnable onPressAction) {
            super(x, y, 22, 22, CommonComponents.EMPTY);
            this.onPressAction = onPressAction;
        }

        public void sync(int amplifier, boolean open, boolean visible) {
            this.selectedAmplifier = amplifier;
            this.drawerOpen = open;
            this.visible = visible;
            this.setTooltip(Tooltip.create(Component.literal("Effect Level: " + roman(amplifier))));
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            ResourceLocation sprite = standardSprite(true, this.drawerOpen, this.isHoveredOrFocused());
            graphics.blitSprite(sprite, this.getX(), this.getY(), this.width, this.height);
            Font font = Minecraft.getInstance().font;
            graphics.drawCenteredString(font, roman(this.selectedAmplifier), this.getX() + 11, this.getY() + 7, -1);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static class EffectSelectorButton extends AbstractButton {
        private final Runnable onPressAction;
        @Nullable
        private Holder<MobEffect> selectedEffect;
        private boolean drawerOpen;

        public EffectSelectorButton(int x, int y, Runnable onPressAction) {
            super(x, y, 22, 22, CommonComponents.EMPTY);
            this.onPressAction = onPressAction;
        }

        public void sync(@Nullable Holder<MobEffect> effect, boolean open) {
            this.selectedEffect = effect;
            this.drawerOpen = open;
            if (effect == null) {
                this.setTooltip(Tooltip.create(Component.literal("Select effect")));
            } else {
                this.setTooltip(Tooltip.create(Component.translatable(effect.value().getDescriptionId())));
            }
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            ResourceLocation sprite = standardSprite(true, this.drawerOpen, this.isHoveredOrFocused());
            graphics.blitSprite(sprite, this.getX(), this.getY(), this.width, this.height);
            if (this.selectedEffect != null) {
                TextureAtlasSprite icon = Minecraft.getInstance().getMobEffectTextures().get(this.selectedEffect);
                graphics.blit(this.getX() + 2, this.getY() + 2, 0, 18, 18, icon);
            } else {
                Font font = Minecraft.getInstance().font;
                graphics.drawCenteredString(font, "?", this.getX() + 11, this.getY() + 7, -2039584);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
