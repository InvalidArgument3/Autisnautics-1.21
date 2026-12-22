package com.murllo.beacon.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class BeaconSettingsScreen extends Screen {
    private static final ResourceLocation LOGO_LOCATION = ResourceLocation.fromNamespaceAndPath("murllos-beacon", "textures/gui/logo.png");
    private static final double LOGO_ASPECT = 2.9941520467836256;
    private static final ResourceLocation ICON_BEAM = ResourceLocation.withDefaultNamespace("textures/item/nether_star.png");
    private static final ResourceLocation ICON_CLOUDS = ResourceLocation.withDefaultNamespace("textures/item/wind_charge.png");
    private static final ResourceLocation ICON_ADVANCED = ResourceLocation.withDefaultNamespace("textures/item/comparator.png");
    private static final int CARD_BG = -871362026;
    private static final int CARD_BORDER_OUTER = -16118769;
    private static final int CARD_BORDER_INNER = -11906980;
    private static final int ACCENT_BEAM = -14290;
    private static final int ACCENT_CLOUDS = -13049601;
    private static final int ACCENT_ADVANCED = -6591489;

    @Nullable
    private final Screen parent;
    private final BeaconClientConfig config;
    private BeamSizeSlider beamSizeSlider;
    private PausedPulseIntervalSlider pulseIntervalSlider;
    private Button coloredCloudsButton;
    private Button cloudGlowBoostButton;
    private CloudBloomSlider cloudBloomSlider;

    private int logoX, logoY, logoW, logoH;
    private int leftCardX, rightCardX, topCardsY, colW, topCardsH;
    private int advCardX, advCardY, totalW, advCardH;

    public BeaconSettingsScreen(@Nullable Screen parent) {
        super(Component.literal("Murllo's Beacon Settings"));
        this.parent = parent;
        this.config = BeaconClientConfig.get();
    }

    @Override
    protected void init() {
        boolean compact = this.height < 265;
        int gap = 10;
        int btnH = compact ? 18 : 20;
        int btnGap = compact ? 3 : 4;
        int pad = compact ? 6 : 8;
        int headerH = compact ? 22 : 26;
        int sectionGap = compact ? 5 : 8;
        int advHeaderH = compact ? 21 : 24;
        this.totalW = Math.min(460, this.width - 24);
        this.colW = (this.totalW - gap) / 2;
        this.topCardsH = headerH + btnH * 4 + btnGap * 3 + pad;
        this.advCardH = advHeaderH + btnH + pad;
        int contentBelowLogo = this.topCardsH + sectionGap + this.advCardH + sectionGap + btnH;
        int minLogoH = compact ? 18 : 28;
        this.logoH = Math.max(minLogoH, Math.min(60, this.height - contentBelowLogo - (compact ? 10 : 20)));
        this.logoW = (int) Math.round((double) this.logoH * LOGO_ASPECT);
        if (this.logoW > this.totalW) {
            this.logoW = this.totalW;
            this.logoH = (int) Math.round((double) this.logoW / LOGO_ASPECT);
        }
        int totalH = this.logoH + sectionGap + contentBelowLogo;
        int startY = Math.max(4, (this.height - totalH) / 2);
        this.logoX = (this.width - this.logoW) / 2;
        this.logoY = startY;
        this.leftCardX = (this.width - this.totalW) / 2;
        this.rightCardX = this.leftCardX + this.colW + gap;
        this.topCardsY = this.logoY + this.logoH + sectionGap;
        this.advCardX = this.leftCardX;
        this.advCardY = this.topCardsY + this.topCardsH + sectionGap;

        int btnW = this.colW - pad * 2;
        int leftBtnX = this.leftCardX + pad;
        int rightBtnX = this.rightCardX + pad;
        int firstBtnY = this.topCardsY + headerH;

        this.addRenderableWidget(Button.builder(this.getLaserVisibilityLabel(), button -> {
            this.config.laserVisibility = this.config.laserVisibility.next();
            this.config.save();
            button.setMessage(this.getLaserVisibilityLabel());
            button.setTooltip(this.getLaserVisibilityTooltip());
            this.updateWidgetStates();
        }).bounds(leftBtnX, firstBtnY, btnW, btnH).tooltip(this.getLaserVisibilityTooltip()).build());

        this.beamSizeSlider = this.addRenderableWidget(new BeamSizeSlider(leftBtnX, firstBtnY + (btnH + btnGap), btnW, btnH, this.config));

        this.addRenderableWidget(Button.builder(this.getPausedPulseToggleLabel(), button -> {
            this.config.pausedPulseEnabled = !this.config.pausedPulseEnabled;
            this.config.save();
            button.setMessage(this.getPausedPulseToggleLabel());
            this.updateWidgetStates();
        }).bounds(leftBtnX, firstBtnY + (btnH + btnGap) * 2, btnW, btnH)
            .tooltip(Tooltip.create(Component.literal("Toggles the rising dark pulse effect on paused beacon beams."))).build());

        this.pulseIntervalSlider = this.addRenderableWidget(new PausedPulseIntervalSlider(leftBtnX, firstBtnY + (btnH + btnGap) * 3, btnW, btnH, this.config));

        this.addRenderableWidget(Button.builder(this.getCloudsToggleLabel(), button -> {
            this.config.orbitingCloudsEnabled = !this.config.orbitingCloudsEnabled;
            this.config.save();
            button.setMessage(this.getCloudsToggleLabel());
            this.updateWidgetStates();
        }).bounds(rightBtnX, firstBtnY, btnW, btnH)
            .tooltip(Tooltip.create(Component.literal("Toggles the procedural cloud rings orbiting above active beacons."))).build());

        this.coloredCloudsButton = this.addRenderableWidget(Button.builder(this.getColoredCloudsToggleLabel(), button -> {
            this.config.coloredCloudsEnabled = !this.config.coloredCloudsEnabled;
            this.config.save();
            button.setMessage(this.getColoredCloudsToggleLabel());
            this.updateWidgetStates();
        }).bounds(rightBtnX, firstBtnY + (btnH + btnGap), btnW, btnH)
            .tooltip(Tooltip.create(Component.literal("When ON, each cloud ring inherits the exact beam color at its altitude. When OFF, clouds stay white."))).build());

        this.cloudGlowBoostButton = this.addRenderableWidget(Button.builder(this.getColoredCloudGlowBoostLabel(), button -> {
            this.config.coloredCloudGlowBoost = !this.config.coloredCloudGlowBoost;
            this.config.save();
            button.setMessage(this.getColoredCloudGlowBoostLabel());
        }).bounds(rightBtnX, firstBtnY + (btnH + btnGap) * 2, btnW, btnH)
            .tooltip(Tooltip.create(Component.literal("Adds an extra glow pass to colored clouds to increase brightness/bloom."))).build());

        this.cloudBloomSlider = this.addRenderableWidget(new CloudBloomSlider(rightBtnX, firstBtnY + (btnH + btnGap) * 3, btnW, btnH, this.config));

        // Advanced row: Inter-Beacon Links toggle + Reset to Defaults side-by-side
        int advHalfW = (this.totalW - pad * 2 - gap) / 2;
        this.addRenderableWidget(Button.builder(this.getLinksToggleLabel(), button -> {
            this.config.interBeaconLinksEnabled = !this.config.interBeaconLinksEnabled;
            this.config.save();
            button.setMessage(this.getLinksToggleLabel());
        }).bounds(this.advCardX + pad, this.advCardY + advHeaderH, advHalfW, btnH)
            .tooltip(Tooltip.create(Component.literal("Draws luminous sky-arc links connecting active beacons within combined reach (including moving Sable grids)."))).build());

        this.addRenderableWidget(Button.builder(Component.literal("Reset to Defaults"), button -> {
            this.config.resetToDefaults();
            this.rebuildWidgets();
        }).bounds(this.advCardX + pad + advHalfW + gap, this.advCardY + advHeaderH, this.totalW - pad * 2 - advHalfW - gap, btnH)
            .tooltip(Tooltip.create(Component.literal("Restores all visual settings to their default values."))).build());

        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> {
            this.config.save();
            this.onClose();
        }).bounds(this.advCardX, this.advCardY + this.advCardH + sectionGap, this.totalW, btnH).build());

        this.updateWidgetStates();
    }

    private void updateWidgetStates() {
        boolean longRange = this.config.isLongRangeEnabled();
        boolean pulseOn = this.config.pausedPulseEnabled;
        boolean cloudsOn = this.config.orbitingCloudsEnabled;
        boolean coloredOn = cloudsOn && this.config.coloredCloudsEnabled;
        this.beamSizeSlider.active = longRange;
        this.pulseIntervalSlider.active = pulseOn;
        this.coloredCloudsButton.active = cloudsOn;
        this.cloudGlowBoostButton.active = coloredOn;
        this.cloudBloomSlider.active = cloudsOn;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int lineY = this.logoY + this.logoH / 2;
        int leftLineEnd = this.logoX - 8;
        int rightLineStart = this.logoX + this.logoW + 8;
        if (leftLineEnd > this.leftCardX) {
            graphics.fill(this.leftCardX, lineY, leftLineEnd, lineY + 2, -868687617);
            graphics.fill(rightLineStart, lineY, this.leftCardX + this.totalW, lineY + 2, -868687617);
        }
        graphics.blit(LOGO_LOCATION, this.logoX, this.logoY, 0.0f, 0.0f, this.logoW, this.logoH, this.logoW, this.logoH);
        this.drawCategoryCard(graphics, this.leftCardX, this.topCardsY, this.colW, this.topCardsH, "Beam Settings", ACCENT_BEAM, ICON_BEAM);
        this.drawCategoryCard(graphics, this.rightCardX, this.topCardsY, this.colW, this.topCardsH, "Cloud Settings", ACCENT_CLOUDS, ICON_CLOUDS);
        this.drawCategoryCard(graphics, this.advCardX, this.advCardY, this.totalW, this.advCardH, "Advanced Options", ACCENT_ADVANCED, ICON_ADVANCED);
    }

    private void drawCategoryCard(GuiGraphics graphics, int x, int y, int w, int h, String title, int accentColor, ResourceLocation icon) {
        graphics.fill(x, y, x + w, y + h, CARD_BG);
        graphics.renderOutline(x, y, w, h, CARD_BORDER_OUTER);
        graphics.renderOutline(x + 1, y + 1, w - 2, h - 2, CARD_BORDER_INNER);
        graphics.blit(icon, x + 7, y + 4, 0.0f, 0.0f, 16, 16, 16, 16);
        int textX = x + 28 + this.font.width(title) / 2;
        graphics.drawCenteredString(this.font, title, textX, y + 8, -1);
        graphics.fill(x + 8, y + 21, x + w - 8, y + 22, accentColor);
    }

    private Component getLaserVisibilityLabel() {
        return Component.literal("Laser Visibility: " + this.config.laserVisibility.getDisplayName());
    }

    private Tooltip getLaserVisibilityTooltip() {
        return Tooltip.create(Component.literal(this.config.laserVisibility.getTooltip()));
    }

    private Component getCloudsToggleLabel() {
        return Component.literal("Orbiting Clouds: " + (this.config.orbitingCloudsEnabled ? "ON" : "OFF"));
    }

    private Component getColoredCloudsToggleLabel() {
        return Component.literal("Colored Clouds: " + (this.config.coloredCloudsEnabled ? "ON" : "OFF"));
    }

    private Component getColoredCloudGlowBoostLabel() {
        return Component.literal("Cloud Glow Boost: " + (this.config.coloredCloudGlowBoost ? "ON" : "OFF"));
    }

    private Component getPausedPulseToggleLabel() {
        return Component.literal("Paused Beam Pulse: " + (this.config.pausedPulseEnabled ? "ON" : "OFF"));
    }

    private Component getLinksToggleLabel() {
        return Component.literal("Beacon Links: " + (this.config.interBeaconLinksEnabled ? "ON" : "OFF"));
    }

    @Override
    public void onClose() {
        this.config.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private static final class BeamSizeSlider extends AbstractSliderButton {
        private final BeaconClientConfig config;

        private BeamSizeSlider(int x, int y, int width, int height, BeaconClientConfig config) {
            super(x, y, width, height, Component.empty(), config.beamThickness);
            this.config = config;
            this.updateMessage();
            this.setTooltip(Tooltip.create(Component.literal("Adjusts the apparent thickness of the laser beam at long distances.")));
        }

        @Override
        protected void updateMessage() {
            int pct = (int) Math.round(this.value * 100.0);
            this.setMessage(Component.literal("Beam Size: " + pct + "%"));
        }

        @Override
        protected void applyValue() {
            this.config.beamThickness = this.value;
            this.config.save();
        }
    }

    private static final class PausedPulseIntervalSlider extends AbstractSliderButton {
        private final BeaconClientConfig config;

        private PausedPulseIntervalSlider(int x, int y, int width, int height, BeaconClientConfig config) {
            super(x, y, width, height, Component.empty(), (config.pausedPulseIntervalSeconds - 0.5) / 4.5);
            this.config = config;
            this.updateMessage();
            this.setTooltip(Tooltip.create(Component.literal("Sets the time interval between pulses on a paused beacon beam (0.5s to 5.0s).")));
        }

        private double getSeconds() {
            double raw = 0.5 + this.value * 4.5;
            return (double) Math.round(raw * 10.0) / 10.0;
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal(String.format(Locale.ROOT, "Pulse Interval: %.1fs", this.getSeconds())));
        }

        @Override
        protected void applyValue() {
            this.config.pausedPulseIntervalSeconds = this.getSeconds();
            this.config.save();
        }
    }

    private static final class CloudBloomSlider extends AbstractSliderButton {
        private final BeaconClientConfig config;

        private CloudBloomSlider(int x, int y, int width, int height, BeaconClientConfig config) {
            super(x, y, width, height, Component.empty(), config.cloudShaderBloom);
            this.config = config;
            this.updateMessage();
            this.setTooltip(Tooltip.create(Component.literal("Modulates cloud luminance sent to shaders. Lower values reduce HDR bloom in shaderpacks (darkens clouds in vanilla).")));
        }

        @Override
        protected void updateMessage() {
            int pct = (int) Math.round(this.value * 100.0);
            this.setMessage(Component.literal("Cloud Shader Bloom: " + pct + "%"));
        }

        @Override
        protected void applyValue() {
            this.config.cloudShaderBloom = this.value;
            this.config.save();
        }
    }
}
