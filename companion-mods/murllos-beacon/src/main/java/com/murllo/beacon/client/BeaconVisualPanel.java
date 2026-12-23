package com.murllo.beacon.client;

import com.murllo.beacon.BeaconVisualStyle;
import com.murllo.beacon.BeaconWarpRules;
import com.murllo.beacon.network.BeaconWarpTargetsPayload;
import com.murllo.beacon.network.RenameBeaconPayload;
import com.murllo.beacon.network.UpdateBeaconVisualStylePayload;
import com.murllo.beacon.network.WarpToBeaconPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Modular per-beacon visual customization panel embedded inside {@code BeaconScreen}.
 * Manages the 6-tab bar, per-tab visual controls (shapes, particles, debris, ignition,
 * sky effects, 16-color swatches + RGB fine-tuning), optimistic live world preview,
 * and server persistence sync.
 */
public final class BeaconVisualPanel {
    public enum Tab {
        POWER("Power", 0xFFE8B84B),
        FUNNEL("Funnel", 0xFF4BE8D8),
        VORTEX("Vortex", 0xFF4BE885),
        DEBRIS("Debris", 0xFFF5A942),
        IGNITE("Ignite", 0xFFFF6B6B),
        SKY("Sky", 0xFFA97BFF),
        WARP("Warp", 0xFF38CFFF);

        public final String label;
        public final int accent;

        Tab(String label, int accent) {
            this.label = label;
            this.accent = accent;
        }
    }

    public static final int PANEL_WIDTH = 256;
    public static final int PANEL_HEIGHT = 219;
    public static final int TAB_HEIGHT = 18;
    private static final int WARP_VISIBLE_ROWS = 4;

    private static final int[] SWATCHES = {
        0xFFFFFF, 0x55FFFF, 0x39B8FF, 0x4B6BFF,
        0x7962F5, 0xB455FF, 0xE855F5, 0xFF5C9E,
        0xFF3B3B, 0xFF7B29, 0xFFCE38, 0xFFF255,
        0x8CFF3B, 0x48FF91, 0x55FFCF, 0xC0A0C9
    };

    private static final String[] SWATCH_NAMES = {
        "Pure White", "Ice Cyan", "Sky Blue", "Royal Blue",
        "Indigo", "Violet", "Magenta", "Hot Pink",
        "Crimson", "Ember Orange", "Gold", "Sun Yellow",
        "Lime", "Emerald", "Aurora Mint", "Amethyst Silver"
    };

    private static final String[] SHAPE_LABELS = {"Cir", "Tri", "Sqr", "Pen", "Hex", "Oct"};

    private Tab activeTab = Tab.POWER;
    private BeaconEffects working = new BeaconEffects();
    private boolean customized = false;
    private int syncedSeq = -1;
    private int syncedWarpSeq = -1;
    private int pendingCommitTicks = 0;

    @Nullable
    private BeaconWarpTargetsPayload warpData;
    @Nullable
    private BlockPos lastWarpOriginPos;
    private int warpScroll = 0;
    private String renameDraft = "";
    private int renameSavedFlashTicks = 0;
    @Nullable
    private EditBox renameBox;

    private final List<AbstractWidget> tabWidgets = new ArrayList<>();
    private final List<AbstractWidget> panelWidgets = new ArrayList<>();

    private RgbSlider activeRedSlider, activeGreenSlider, activeBlueSlider;

    public Tab activeTab() {
        return this.activeTab;
    }

    public boolean isCustomized() {
        return this.customized;
    }

    public BeaconEffects workingEffects() {
        return this.working;
    }

    public boolean syncFromOpenedBeaconIfNeeded() {
        boolean rebuild = false;
        int seq = ClientBeaconBeams.getOpenedBeaconSeq();
        if (seq != this.syncedSeq) {
            this.syncedSeq = seq;
            BeaconVisualStyle style = ClientBeaconBeams.getOpenedBeaconStyle();
            loadStyle(style);
            rebuild = true;
        }
        int warpSeq = ClientBeaconBeams.getWarpTargetsSeq();
        if (warpSeq != this.syncedWarpSeq) {
            this.syncedWarpSeq = warpSeq;
            BeaconWarpTargetsPayload incoming = ClientBeaconBeams.getWarpTargets();
            this.warpData = incoming;
            BlockPos originPos = incoming != null ? incoming.originPos() : null;
            boolean originChanged = originPos != null && !originPos.equals(this.lastWarpOriginPos);
            if (originChanged) {
                this.lastWarpOriginPos = originPos;
                this.warpScroll = 0;
            }
            if (incoming != null && (originChanged || !isTextInputFocused())) {
                this.renameDraft = incoming.originName() != null ? incoming.originName() : "";
                if (this.renameBox != null) {
                    this.renameBox.setValue(this.renameDraft);
                }
            }
            clampWarpScroll();
            if (this.activeTab == Tab.WARP) {
                rebuild = true;
            }
        }
        return rebuild;
    }

    public boolean isTextInputFocused() {
        return this.activeTab == Tab.WARP && this.renameBox != null && this.renameBox.isFocused();
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!isTextInputFocused()) return false;
        return this.renameBox.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (!isTextInputFocused()) return false;
        return this.renameBox.charTyped(codePoint, modifiers);
    }

    public void submitRename() {
        if (this.renameBox != null) {
            this.renameDraft = BeaconWarpRules.sanitizeName(this.renameBox.getValue());
            this.renameBox.setValue(this.renameDraft);
            PacketDistributor.sendToServer(new RenameBeaconPayload(this.renameDraft));
            this.renameSavedFlashTicks = 30;
        }
    }

    public boolean mouseScrolled(double scrollDeltaY, Runnable rebuild) {
        if (this.activeTab != Tab.WARP || this.warpData == null) return false;
        int maxScroll = Math.max(0, this.warpData.targets().size() - WARP_VISIBLE_ROWS);
        if (maxScroll <= 0) return false;
        int next = Math.clamp(this.warpScroll + (scrollDeltaY < 0 ? 1 : -1), 0, maxScroll);
        if (next != this.warpScroll) {
            this.warpScroll = next;
            rebuild.run();
            return true;
        }
        return false;
    }

    public void unfocusTextInput() {
        if (this.renameBox != null) {
            this.renameBox.setFocused(false);
        }
    }

    private void clampWarpScroll() {
        int count = this.warpData != null ? this.warpData.targets().size() : 0;
        int maxScroll = Math.max(0, count - WARP_VISIBLE_ROWS);
        this.warpScroll = Math.clamp(this.warpScroll, 0, maxScroll);
    }

    public void loadStyle(BeaconVisualStyle style) {
        if (style != null && style.customized()) {
            this.customized = true;
            this.working = BeaconEffects.fromStyle(style);
        } else {
            this.customized = false;
            this.working = BeaconClientConfig.get().effects.copy();
        }
        this.pendingCommitTicks = 0;
    }

    public void tick() {
        if (this.pendingCommitTicks > 0) {
            this.pendingCommitTicks--;
            if (this.pendingCommitTicks == 0) {
                commitToServer(false);
            }
        }
        if (this.renameSavedFlashTicks > 0) {
            this.renameSavedFlashTicks--;
        }
    }

    public void flushPendingCommit() {
        if (this.pendingCommitTicks > 0) {
            this.pendingCommitTicks = 0;
            commitToServer(false);
        }
    }

    public void buildWidgets(int xo, int yo, Consumer<AbstractWidget> adder, Runnable onTabChanged, Consumer<AbstractWidget> remover) {
        clearPanelWidgets(remover);
        for (AbstractWidget w : this.tabWidgets) {
            remover.accept(w);
        }
        this.tabWidgets.clear();

        // Top 7-tab bar right above the container frame (7 x 36 = 252px centered at xo + 2).
        int tabX = xo + 2;
        int tabY = yo - TAB_HEIGHT;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i];
            int w = 36;
            TabButton btn = new TabButton(tabX + i * w, tabY, w, TAB_HEIGHT, tab, () -> this.activeTab == tab, () -> {
                if (this.activeTab != tab) {
                    flushPendingCommit();
                    this.activeTab = tab;
                    onTabChanged.run();
                }
            });
            this.tabWidgets.add(btn);
            adder.accept(btn);
        }

        if (this.activeTab == Tab.POWER) {
            return;
        }

        int cx = xo + 7;
        int fullW = PANEL_WIDTH - 14; // 242 px
        int col2W = (fullW - 6) / 2;  // 118 px
        int col3W = (fullW - 8) / 3;  // 78 px

        if (this.activeTab == Tab.WARP) {
            buildWarpTab(cx, yo, fullW, adder, onTabChanged);
            return;
        }

        switch (this.activeTab) {
            case FUNNEL -> buildFunnelTab(cx, yo, fullW, col2W, adder, onTabChanged);
            case VORTEX -> buildVortexTab(cx, yo, fullW, col2W, col3W, adder);
            case DEBRIS -> buildDebrisTab(cx, yo, fullW, col2W, col3W, adder);
            case IGNITE -> buildIgniteTab(cx, yo, fullW, col2W, adder);
            case SKY -> buildSkyTab(cx, yo, fullW, col2W, col3W, adder);
            case POWER, WARP -> {}
        }

        // Shared footer row across all 5 visual tabs (y = yo + 195, h = 17).
        int fy = yo + 195;
        int fh = 17;
        addPanel(adder, new FlatButton(cx, fy, 78, fh, () -> "Reset Default", () -> false, 0xFFFF6B6B, () -> {
            this.customized = false;
            this.working = BeaconClientConfig.get().effects.copy();
            applyOptimistic(false);
            commitToServer(false);
            onTabChanged.run();
        }, "Revert this beacon to your global client defaults."));

        FlatButton pasteBtn = new FlatButton(cx + 132, fy, 48, fh, () -> "Paste", () -> false, 0xFF4BE885, () -> {
            BeaconVisualStyle clip = ClientBeaconBeams.getClipboardStyle();
            if (clip != null) {
                loadStyle(clip);
                this.customized = true;
                applyOptimistic(false);
                commitToServer(false);
                onTabChanged.run();
            }
        }, "Apply the copied visual style to this beacon.");
        pasteBtn.active = ClientBeaconBeams.getClipboardStyle() != null;

        addPanel(adder, new FlatButton(cx + 82, fy, 46, fh, () -> "Copy", () -> false, 0xFF4BE8D8, () -> {
            ClientBeaconBeams.setClipboardStyle(this.working.toStyle(true));
            pasteBtn.active = true;
        }, "Copy this beacon's visual settings so you can paste them onto another beacon."));

        addPanel(adder, pasteBtn);

        addPanel(adder, new FlatButton(cx + 184, fy, 58, fh, () -> "Power \u21A9", () -> false, Tab.POWER.accent, () -> {
            flushPendingCommit();
            this.activeTab = Tab.POWER;
            onTabChanged.run();
        }, "Return to beacon power, level, and payment controls."));
    }

    private void buildFunnelTab(int cx, int yo, int fullW, int col2W, Consumer<AbstractWidget> adder, Runnable rebuild) {
        int col2X = cx + col2W + 6;
        addToggle(adder, cx, yo + 24, col2W, 17, "Funnel", () -> this.working.funnel, b -> this.working.funnel = b,
            "Toggle the widening geometric rings around this beacon.");
        addToggle(adder, col2X, yo + 24, col2W, 17, "Long Range", () -> this.working.funnelLongRange, b -> this.working.funnelLongRange = b,
            "Keep funnel rings visible out to 1,024 blocks.");

        addShapeStrip(adder, cx, yo + 45, fullW, () -> this.working.shape, s -> this.working.shape = s, Tab.FUNNEL.accent);

        addToggle(adder, cx, yo + 67, col2W, 17, "Rotation", () -> this.working.rotate, b -> this.working.rotate = b,
            "Adjacent funnel rings rotate in opposite directions.");
        addToggle(adder, col2X, yo + 67, col2W, 17, "Resonance", () -> this.working.resonance, b -> this.working.resonance = b,
            "Subtle vertical wave rippling up the funnel.");

        addToggle(adder, cx, yo + 88, col2W, 17, "Contractions", () -> this.working.contractions, b -> this.working.contractions = b,
            "Rings periodically tighten and release in sequence.");
        addCycle(adder, col2X, yo + 88, col2W, 17, "Color", () -> this.working.funnelColor, c -> this.working.funnelColor = c,
            "Beam follows stained glass; Block uses base block; Custom uses the RGB color below.");

        addColorPicker(adder, cx, yo + 120, fullW,
            () -> this.working.funnelRgb,
            rgb -> {
                this.working.funnelRgb = rgb & 0xFFFFFF;
                this.working.funnelColor = BeaconEffects.Tint.CUSTOM;
            });
    }

    private void buildVortexTab(int cx, int yo, int fullW, int col2W, int col3W, Consumer<AbstractWidget> adder) {
        int c2 = cx + col3W + 4;
        int c3 = c2 + col3W + 4;
        int col2X = cx + col2W + 6;

        addToggle(adder, cx, yo + 23, col3W, 16, "Vortex", () -> this.working.vortex, b -> this.working.vortex = b,
            "Rising particle stream around the pyramid and shaft.");
        addToggle(adder, c2, yo + 23, col3W, 16, "Spiral", () -> this.working.spiral, b -> this.working.spiral = b,
            "Swirl vortex particles around the beam.");
        addToggle(adder, c3, yo + 23, col3W, 16, "By Lvl", () -> this.working.vortexByLevel, b -> this.working.vortexByLevel = b,
            "Scale particle count with pyramid tier.");

        addSlider(adder, cx, yo + 42, col2W, 16, "Particles", this.working.particles, 10, 600, 10, "%.0f", Tab.VORTEX.accent,
            v -> this.working.particles = (int) Math.round(v));
        addSlider(adder, col2X, yo + 42, col2W, 16, "Curve", this.working.curve, 0.0, 2.0, 0.1, "%.1fx", Tab.VORTEX.accent,
            v -> this.working.curve = v);

        addSlider(adder, cx, yo + 61, col2W, 16, "Speed", this.working.vortexSpeed, 0.2, 3.0, 0.1, "%.1fx", Tab.VORTEX.accent,
            v -> this.working.vortexSpeed = v);
        addSlider(adder, col2X, yo + 61, col2W, 16, "Size", this.working.particleSize * 100.0, 25, 200, 5, "%.0f%%", Tab.VORTEX.accent,
            v -> this.working.particleSize = v / 100.0);

        addToggle(adder, cx, yo + 81, col3W, 16, "Glint", () -> this.working.pyramidGlint, b -> this.working.pyramidGlint = b,
            "Twinkling glints along the pyramid steps.");
        addToggle(adder, c2, yo + 81, col3W, 16, "Nozzle", () -> this.working.nozzle, b -> this.working.nozzle = b,
            "Rotating emitter squares at the beam base.");
        addToggle(adder, c3, yo + 81, col3W, 16, "Press.", () -> this.working.pressureRings, b -> this.working.pressureRings = b,
            "Tight pressure rings climbing the beam.");

        addToggle(adder, cx, yo + 100, col2W, 16, "Containment", () -> this.working.containment, b -> this.working.containment = b,
            "Small rotating rings inside the funnel.");
        addCycle(adder, col2X, yo + 100, col2W, 16, "Color", () -> this.working.vortexColor, c -> this.working.vortexColor = c,
            "Vortex & glint color mode.");

        addColorPicker(adder, cx, yo + 129, fullW,
            () -> this.working.vortexRgb,
            rgb -> {
                this.working.vortexRgb = rgb & 0xFFFFFF;
                this.working.vortexColor = BeaconEffects.Tint.CUSTOM;
            });
    }

    private void buildDebrisTab(int cx, int yo, int fullW, int col2W, int col3W, Consumer<AbstractWidget> adder) {
        int c2 = cx + col3W + 4;
        int c3 = c2 + col3W + 4;
        int col2X = cx + col2W + 6;

        addToggle(adder, cx, yo + 23, col3W, 16, "Debris", () -> this.working.debris, b -> this.working.debris = b,
            "Orbiting belt of luminous cubes around the pyramid.");
        addToggle(adder, c2, yo + 23, col3W, 16, "Capture", () -> this.working.capture, b -> this.working.capture = b,
            "Debris sweeps outward on ignition before settling into orbit.");
        addToggle(adder, c3, yo + 23, col3W, 16, "Tilt", () -> this.working.tilt, b -> this.working.tilt = b,
            "Tilt the debris orbit plane around the beam.");

        addToggle(adder, cx, yo + 42, col3W, 16, "Cnt/Lvl", () -> this.working.countByLevel, b -> this.working.countByLevel = b,
            "Scale cube count with pyramid tier.");
        addToggle(adder, c2, yo + 42, col3W, 16, "Rad/Lvl", () -> this.working.radiusByLevel, b -> this.working.radiusByLevel = b,
            "Scale orbit radius with pyramid tier.");
        addToggle(adder, c3, yo + 42, col3W, 16, "LongRng", () -> this.working.debrisLongRange, b -> this.working.debrisLongRange = b,
            "Keep orbiting debris visible out to 1,024 blocks.");

        addSlider(adder, cx, yo + 61, col2W, 16, "Cubes", this.working.cubes, 10, 200, 5, "%.0f", Tab.DEBRIS.accent,
            v -> this.working.cubes = (int) Math.round(v));
        addSlider(adder, col2X, yo + 61, col2W, 16, "Radius", this.working.radius, 2.0, 32.0, 0.5, "%.1f", Tab.DEBRIS.accent,
            v -> this.working.radius = v);

        addSlider(adder, cx, yo + 80, col2W, 16, "Size", this.working.cubeSize, 0.05, 0.65, 0.05, "%.2f", Tab.DEBRIS.accent,
            v -> this.working.cubeSize = v);
        addSlider(adder, col2X, yo + 80, col2W, 16, "Speed", this.working.orbitSpeed * 100.0, 0, 200, 5, "%.0f%%", Tab.DEBRIS.accent,
            v -> this.working.orbitSpeed = v / 100.0);

        addCycle(adder, cx, yo + 99, fullW, 16, "Debris Color", () -> this.working.debrisColor, c -> this.working.debrisColor = c,
            "Color mode for orbiting cubes.");

        addColorPicker(adder, cx, yo + 129, fullW,
            () -> this.working.debrisRgb,
            rgb -> {
                this.working.debrisRgb = rgb & 0xFFFFFF;
                this.working.debrisColor = BeaconEffects.Tint.CUSTOM;
            });
    }

    private void buildIgniteTab(int cx, int yo, int fullW, int col2W, Consumer<AbstractWidget> adder) {
        int col2X = cx + col2W + 6;
        addToggle(adder, cx, yo + 24, col2W, 17, "Shockwave", () -> this.working.ignition, b -> this.working.ignition = b,
            "Paired expanding shockwaves at the beacon equator on activation.");
        addToggle(adder, col2X, yo + 24, col2W, 17, "Sky Wave", () -> this.working.skyWave, b -> this.working.skyWave = b,
            "High expanding angular wave ~1 second after ignition.");

        addToggle(adder, cx, yo + 45, col2W, 17, "Sparks", () -> this.working.sparks, b -> this.working.sparks = b,
            "Upward spray of sparks when the beacon ignites.");
        addToggle(adder, col2X, yo + 45, col2W, 17, "Light Plates", () -> this.working.plates, b -> this.working.plates = b,
            "Rotating square plates climbing the shaft on activation.");

        addShapeStrip(adder, cx, yo + 67, fullW, () -> this.working.ignitionShape, s -> this.working.ignitionShape = s, Tab.IGNITE.accent);

        addCycle(adder, cx, yo + 89, 146, 17, "Color", () -> this.working.ignitionColor, c -> this.working.ignitionColor = c,
            "Tint for both shockwaves, sparks, and light plates.");

        addPanel(adder, new FlatButton(cx + 150, yo + 89, 92, 17, () -> "\u25B6 Test Ignite", () -> true, Tab.IGNITE.accent, () -> {
            this.customized = true;
            applyOptimistic(true);
            commitToServer(true);
        }, "Replay this beacon's ignition shockwave, sparks, and plates live!"));

        addColorPicker(adder, cx, yo + 121, fullW,
            () -> this.working.ignitionRgb,
            rgb -> {
                this.working.ignitionRgb = rgb & 0xFFFFFF;
                this.working.ignitionColor = BeaconEffects.Tint.CUSTOM;
            });
    }

    private void buildSkyTab(int cx, int yo, int fullW, int col2W, int col3W, Consumer<AbstractWidget> adder) {
        int c2 = cx + col3W + 4;
        int c3 = c2 + col3W + 4;
        int col2X = cx + col2W + 6;

        addToggle(adder, cx, yo + 23, col3W, 16, "Aurora", () -> this.working.aurora, b -> this.working.aurora = b,
            "Animated aurora curtains high above this beacon.");
        addToggle(adder, c2, yo + 23, col3W, 16, "Night", () -> this.working.nightOnly, b -> this.working.nightOnly = b,
            "Fade aurora in at dusk and out at dawn.");
        addToggle(adder, c3, yo + 23, col3W, 16, "By Lvl", () -> this.working.scaleByLevel, b -> this.working.scaleByLevel = b,
            "Scale aurora size with pyramid level.");

        addSlider(adder, cx, yo + 42, col2W, 16, "Opacity", (1.0 - this.working.transparency) * 100.0, 0, 100, 5, "%.0f%%", Tab.SKY.accent,
            v -> this.working.transparency = 1.0 - v / 100.0);
        addCycle(adder, col2X, yo + 42, col2W, 16, "Color", () -> this.working.auroraColor, c -> this.working.auroraColor = c,
            "Aurora palette: Default, White, Beam, or Custom harmonic gradient.");

        addToggle(adder, cx, yo + 61, col3W, 16, "Halo", () -> this.working.halo, b -> this.working.halo = b,
            "Celestial segmented rings above the aurora.");
        addToggle(adder, c2, yo + 61, col3W, 16, "Clouds", () -> this.working.clouds, b -> this.working.clouds = b,
            "Procedural cloud rings orbiting high above this beacon.");
        addToggle(adder, c3, yo + 61, col3W, 16, "Bridges", () -> this.working.bridges, b -> this.working.bridges = b,
            "Allow sky bridges to link with this beacon.");

        addToggle(adder, cx, yo + 80, col2W, 16, "Match Color", () -> this.working.matchingLinks, b -> this.working.matchingLinks = b,
            "Only form sky bridges with beacons matching this beacon's anchor color.");
        addPanel(adder, new FlatButton(col2X, yo + 80, col2W, 16,
            () -> this.working.useCombinedReach ? "Bridge: Combined" : "Bridge: 15,000",
            () -> this.working.useCombinedReach, Tab.SKY.accent, () -> {
                this.working.useCombinedReach = !this.working.useCombinedReach;
                onDiscreteEdit();
            }, "Use combined gameplay reach or 15,000 blocks for bridges from this beacon."));

        addColorPicker(adder, cx, yo + 111, fullW,
            () -> this.working.auroraRgb,
            rgb -> {
                this.working.auroraRgb = rgb & 0xFFFFFF;
                this.working.auroraColor = BeaconEffects.AuroraColor.CUSTOM;
            });
    }

    private void buildWarpTab(int cx, int yo, int fullW, Consumer<AbstractWidget> adder, Runnable rebuild) {
        Font font = Minecraft.getInstance().font;
        String currentName = this.renameDraft != null ? this.renameDraft : "";
        EditBox box = new EditBox(font, cx, yo + 23, 174, 16, Component.literal("Beacon Waypoint Name"));
        box.setMaxLength(BeaconWarpRules.MAX_NAME_LENGTH);
        box.setValue(currentName);
        box.setHint(Component.literal("Name this beacon...").withStyle(ChatFormatting.DARK_GRAY));
        box.setResponder(text -> this.renameDraft = text);
        this.renameBox = box;
        addPanel(adder, box);

        addPanel(adder, new FlatButton(cx + 178, yo + 23, 64, 16,
            () -> this.renameSavedFlashTicks > 0 ? "Saved!" : "Save Name",
            () -> {
                String serverName = this.warpData != null && this.warpData.originName() != null ? this.warpData.originName() : "";
                return this.renameSavedFlashTicks > 0 || !BeaconWarpRules.sanitizeName(this.renameDraft).equals(serverName);
            },
            Tab.WARP.accent,
            this::submitRename,
            "Save this beacon's waypoint name for all players."));

        clampWarpScroll();
        BeaconWarpTargetsPayload data = this.warpData;
        Player player = Minecraft.getInstance().player;
        boolean creative = player != null && player.getAbilities().instabuild;
        int spendableXp = player != null ? BeaconWarpRules.getSpendableXp(player) : 0;

        List<BeaconWarpTargetsPayload.WarpTarget> targets = data != null ? data.targets() : List.of();
        boolean canOriginWarp = data != null && data.canWarpFromOrigin();
        int visible = Math.min(WARP_VISIBLE_ROWS, Math.max(0, targets.size() - this.warpScroll));

        for (int row = 0; row < visible; row++) {
            BeaconWarpTargetsPayload.WarpTarget target = targets.get(this.warpScroll + row);
            int rowY = yo + 56 + row * 33;
            int btnX = cx + fullW - 86;
            int btnY = rowY + 5;
            int btnW = 82;
            int btnH = 20;

            if (target.discovered()) {
                boolean affordable = creative || spendableXp >= target.xpCost();
                String btnLabel = creative
                    ? "Warp (Free)"
                    : (affordable ? "Warp " + target.xpCost() + " XP" : "Need " + target.xpCost() + " XP");
                String tip = creative
                    ? "Launch across the sky bridge to " + target.name() + " (Free in Creative)."
                    : (affordable
                        ? "Launch across the sky bridge to " + target.name() + " for " + target.xpCost() + " XP (" + target.distanceBlocks() + " blocks)."
                        : "Requires " + target.xpCost() + " XP to warp " + target.distanceBlocks() + " blocks (you have " + spendableXp + " XP).");
                int accent = affordable ? Tab.WARP.accent : 0xFFFF6B6B;
                FlatButton warpBtn = new FlatButton(btnX, btnY, btnW, btnH,
                    () -> btnLabel, () -> canOriginWarp && affordable, accent,
                    () -> PacketDistributor.sendToServer(new WarpToBeaconPayload(target.pos())), tip);
                warpBtn.active = canOriginWarp && affordable;
                addPanel(adder, warpBtn);
            } else {
                String tip = "Visit this beacon in the world (" + target.pos().getX() + ", " + target.pos().getY()
                    + ", " + target.pos().getZ() + ") first to unlock waypoint travel.";
                FlatButton lockedBtn = new FlatButton(btnX, btnY, btnW, btnH,
                    () -> "Visit First", () -> false, 0xFF6B7B94, () -> {}, tip);
                lockedBtn.active = false;
                addPanel(adder, lockedBtn);
            }
        }

        // Footer: scroll arrows + Power return button.
        int fy = yo + 195;
        int fh = 17;
        int maxScroll = Math.max(0, targets.size() - WARP_VISIBLE_ROWS);

        FlatButton upBtn = new FlatButton(cx, fy, 22, fh, () -> "\u25B2", () -> this.warpScroll > 0, Tab.WARP.accent, () -> {
            if (this.warpScroll > 0) {
                this.warpScroll--;
                rebuild.run();
            }
        }, "Scroll up");
        upBtn.active = this.warpScroll > 0;
        addPanel(adder, upBtn);

        FlatButton downBtn = new FlatButton(cx + 25, fy, 22, fh, () -> "\u25BC", () -> this.warpScroll < maxScroll, Tab.WARP.accent, () -> {
            if (this.warpScroll < maxScroll) {
                this.warpScroll++;
                rebuild.run();
            }
        }, "Scroll down");
        downBtn.active = this.warpScroll < maxScroll;
        addPanel(adder, downBtn);

        addPanel(adder, new FlatButton(cx + 184, fy, 58, fh, () -> "Power \u21A9", () -> false, Tab.POWER.accent, () -> {
            flushPendingCommit();
            this.activeTab = Tab.POWER;
            rebuild.run();
        }, "Return to beacon power, level, and payment controls."));
    }

    private void addShapeStrip(Consumer<AbstractWidget> adder, int cx, int y, int fullW,
                               Supplier<BeaconEffects.Shape> getter, Consumer<BeaconEffects.Shape> setter, int accent) {
        BeaconEffects.Shape[] shapes = BeaconEffects.Shape.values();
        int gap = 2;
        int btnW = (fullW - gap * (shapes.length - 1)) / shapes.length; // 38px
        int startX = cx + (fullW - (btnW * shapes.length + gap * (shapes.length - 1))) / 2;
        for (int i = 0; i < shapes.length; i++) {
            BeaconEffects.Shape sh = shapes[i];
            String shortName = SHAPE_LABELS[i];
            addPanel(adder, new ShapeButton(startX + i * (btnW + gap), y, btnW, 18, sh, shortName, accent,
                () -> getter.get() == sh, () -> {
                    setter.accept(sh);
                    onDiscreteEdit();
                }));
        }
    }

    private void addColorPicker(Consumer<AbstractWidget> adder, int cx, int y, int fullW,
                                IntSupplier rgbGetter, IntConsumer rgbSetter) {
        // 16-color swatch row (14x14 tiles, 1px gap = 239px centered in 242px).
        int sw = 14;
        int gap = 1;
        int sx = cx + (fullW - (SWATCHES.length * sw + (SWATCHES.length - 1) * gap)) / 2;
        for (int i = 0; i < SWATCHES.length; i++) {
            int col = SWATCHES[i];
            String name = SWATCH_NAMES[i];
            addPanel(adder, new SwatchButton(sx + i * (sw + gap), y, sw, sw, col, name,
                () -> (rgbGetter.getAsInt() & 0xFFFFFF) == col, () -> {
                    rgbSetter.accept(col);
                    syncRgbSliders(col);
                    onDiscreteEdit();
                }));
        }

        // Fine-tune R, G, B sliders directly underneath.
        int ry = y + 18;
        int rw = (fullW - 8) / 3; // 78px
        int cur = rgbGetter.getAsInt();
        this.activeRedSlider = new RgbSlider(cx, ry, rw, 16, "R", (cur >> 16) & 0xFF, 0xFFE84B4B, r -> {
            int next = ((r & 0xFF) << 16) | (rgbGetter.getAsInt() & 0x00FFFF);
            rgbSetter.accept(next);
            onSliderPreview();
        }, () -> commitToServer(false));
        this.activeGreenSlider = new RgbSlider(cx + rw + 4, ry, rw, 16, "G", (cur >> 8) & 0xFF, 0xFF4BE87A, g -> {
            int next = ((g & 0xFF) << 8) | (rgbGetter.getAsInt() & 0xFF00FF);
            rgbSetter.accept(next);
            onSliderPreview();
        }, () -> commitToServer(false));
        this.activeBlueSlider = new RgbSlider(cx + (rw + 4) * 2, ry, rw, 16, "B", cur & 0xFF, 0xFF4B9BFF, b -> {
            int next = (b & 0xFF) | (rgbGetter.getAsInt() & 0xFFFF00);
            rgbSetter.accept(next);
            onSliderPreview();
        }, () -> commitToServer(false));

        addPanel(adder, this.activeRedSlider);
        addPanel(adder, this.activeGreenSlider);
        addPanel(adder, this.activeBlueSlider);
    }

    private void syncRgbSliders(int rgb) {
        if (this.activeRedSlider != null) this.activeRedSlider.setChannel((rgb >> 16) & 0xFF);
        if (this.activeGreenSlider != null) this.activeGreenSlider.setChannel((rgb >> 8) & 0xFF);
        if (this.activeBlueSlider != null) this.activeBlueSlider.setChannel(rgb & 0xFF);
    }

    private void addToggle(Consumer<AbstractWidget> adder, int x, int y, int w, int h,
                           String label, BooleanSupplier getter, Consumer<Boolean> setter, String tip) {
        addPanel(adder, new FlatButton(x, y, w, h,
            () -> label + (getter.getAsBoolean() ? ": ON" : ": OFF"),
            getter, this.activeTab.accent, () -> {
                setter.accept(!getter.getAsBoolean());
                onDiscreteEdit();
            }, tip));
    }

    private <T extends Enum<T>> void addCycle(Consumer<AbstractWidget> adder, int x, int y, int w, int h,
                                              String label, Supplier<T> getter, Consumer<T> setter, String tip) {
        T[] values = getter.get().getDeclaringClass().getEnumConstants();
        addPanel(adder, new FlatButton(x, y, w, h, () -> {
            String n = getter.get().name();
            return label + ": " + n.charAt(0) + n.substring(1).toLowerCase(Locale.ROOT);
        }, () -> true, this.activeTab.accent, () -> {
            setter.accept(values[(getter.get().ordinal() + 1) % values.length]);
            onDiscreteEdit();
        }, tip));
    }

    private void addSlider(Consumer<AbstractWidget> adder, int x, int y, int w, int h,
                           String label, double initial, double min, double max, double step, String fmt, int accent,
                           DoubleConsumer setter) {
        addPanel(adder, new StyledSlider(x, y, w, h, label, initial, min, max, step, fmt, accent, v -> {
            setter.accept(v);
            onSliderPreview();
        }, () -> commitToServer(false)));
    }

    private void addPanel(Consumer<AbstractWidget> adder, AbstractWidget w) {
        this.panelWidgets.add(w);
        adder.accept(w);
    }

    private void clearPanelWidgets(Consumer<AbstractWidget> remover) {
        for (AbstractWidget w : this.panelWidgets) {
            remover.accept(w);
        }
        this.panelWidgets.clear();
        this.activeRedSlider = null;
        this.activeGreenSlider = null;
        this.activeBlueSlider = null;
        this.renameBox = null;
    }

    private void onDiscreteEdit() {
        this.customized = true;
        this.pendingCommitTicks = 0;
        applyOptimistic(false);
        commitToServer(false);
    }

    private void onSliderPreview() {
        this.customized = true;
        applyOptimistic(false);
        this.pendingCommitTicks = 4; // Debounced server sync (~200ms) + immediate commit on release.
    }

    private void applyOptimistic(boolean replayIgnition) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = ClientBeaconBeams.getOpenedBeaconPos();
        BeaconVisualStyle style = this.working.toStyle(this.customized);
        ClientBeaconBeams.applyOptimisticStyle(mc.level, pos, style, replayIgnition);
    }

    private void commitToServer(boolean replayIgnition) {
        this.pendingCommitTicks = 0;
        BeaconVisualStyle style = this.working.toStyle(this.customized);
        PacketDistributor.sendToServer(new UpdateBeaconVisualStylePayload(style, replayIgnition));
    }

    public void renderVisualTabDecorations(GuiGraphics g, Font font, int xo, int yo) {
        if (this.activeTab == Tab.POWER) {
            return;
        }
        int cx = xo + 7;
        int fullW = PANEL_WIDTH - 14;

        // Tab title + status pill in header.
        String title = switch (this.activeTab) {
            case FUNNEL -> "Light Funnel";
            case VORTEX -> "Vortex & Shaft";
            case DEBRIS -> "Orbiting Debris";
            case IGNITE -> "Ignition Sequence";
            case SKY -> "Sky, Aurora & Bridges";
            case WARP -> "Sky-Bridge Warp";
            default -> "";
        };
        g.drawString(font, title, xo + 10, yo + 8, 0xFFF2F6FF, false);

        String badge;
        int badgeColor;
        if (this.activeTab == Tab.WARP) {
            if (this.warpData != null && this.warpData.canWarpFromOrigin()) {
                int count = this.warpData.targets().size();
                badge = count + (count == 1 ? " LINK" : " LINKS");
                badgeColor = count > 0 ? Tab.WARP.accent : 0xFF7B879E;
            } else {
                badge = "OFFLINE";
                badgeColor = 0xFFFFB84D;
            }
        } else {
            badge = this.customized ? "PER-BEACON" : "DEFAULT";
            badgeColor = this.customized ? this.activeTab.accent : 0xFF7B879E;
        }
        int badgeW = font.width(badge) + 8;
        int badgeX = xo + PANEL_WIDTH - 24 - badgeW;
        g.fill(badgeX, yo + 6, badgeX + badgeW, yo + 17, 0xCC182336);
        g.renderOutline(badgeX, yo + 6, badgeW, 11, badgeColor);
        g.drawCenteredString(font, badge, badgeX + badgeW / 2, yo + 8, badgeColor);

        // Divider under header and above footer.
        g.fill(cx, yo + 19, cx + fullW, yo + 20, 0x554B6584);
        g.fill(cx, yo + 191, cx + fullW, yo + 192, 0x554B6584);

        if (this.activeTab == Tab.WARP) {
            renderWarpTabDecorations(g, font, cx, yo, fullW);
            return;
        }

        // Color swatch section label + live hex preview chip.
        int colorLabelY;
        int activeRgb;
        boolean customActive;
        switch (this.activeTab) {
            case FUNNEL -> {
                colorLabelY = yo + 109;
                activeRgb = this.working.funnelRgb;
                customActive = this.working.funnelColor == BeaconEffects.Tint.CUSTOM;
            }
            case VORTEX -> {
                colorLabelY = yo + 118;
                activeRgb = this.working.vortexRgb;
                customActive = this.working.vortexColor == BeaconEffects.Tint.CUSTOM;
            }
            case DEBRIS -> {
                colorLabelY = yo + 118;
                activeRgb = this.working.debrisRgb;
                customActive = this.working.debrisColor == BeaconEffects.Tint.CUSTOM;
            }
            case IGNITE -> {
                colorLabelY = yo + 110;
                activeRgb = this.working.ignitionRgb;
                customActive = this.working.ignitionColor == BeaconEffects.Tint.CUSTOM;
            }
            case SKY -> {
                colorLabelY = yo + 100;
                activeRgb = this.working.auroraRgb;
                customActive = this.working.auroraColor == BeaconEffects.AuroraColor.CUSTOM;
            }
            default -> {
                return;
            }
        }
        String colHeader = customActive ? "Custom Color (Active)" : "Custom Color (Pick swatch)";
        g.drawString(font, colHeader, cx + 1, colorLabelY, customActive ? 0xFFE6F4FF : 0xFF8B9AB4, false);

        String hex = String.format(Locale.ROOT, "#%06X", activeRgb & 0xFFFFFF);
        int hexW = font.width(hex);
        int chipX = cx + fullW - hexW - 14;
        g.fill(chipX, colorLabelY, chipX + 10, colorLabelY + 8, 0xFF000000 | (activeRgb & 0xFFFFFF));
        g.renderOutline(chipX, colorLabelY, 10, 8, 0xFFDDE8FF);
        g.drawString(font, hex, chipX + 13, colorLabelY, 0xFFDCE6F7, false);

        // Live 6-band Aurora gradient preview bar on the Sky tab.
        if (this.activeTab == Tab.SKY) {
            int gy = yo + 162;
            int gh = 14;
            g.fill(cx, gy, cx + fullW, gy + gh, 0xFF090F1A);
            int bandW = fullW / 6;
            for (int r = 0; r < 6; r++) {
                int bx0 = cx + 1 + r * bandW;
                int bx1 = (r == 5) ? (cx + fullW - 1) : (bx0 + bandW);
                int rgb = BeaconSkyEffects.previewAuroraBand(this.working, r);
                int a = Math.max(40, (int) Math.round((1.0 - this.working.transparency) * 235.0));
                g.fill(bx0, gy + 1, bx1, gy + gh - 1, (a << 24) | (rgb & 0xFFFFFF));
            }
            g.renderOutline(cx, gy, fullW, gh, 0xFF344766);
            g.drawCenteredString(font, "Aurora Palette Preview", cx + fullW / 2, gy + 3, 0xFFFFFFFF);
        }
    }

    private void renderWarpTabDecorations(GuiGraphics g, Font font, int cx, int yo, int fullW) {
        BeaconWarpTargetsPayload data = this.warpData;
        Player player = Minecraft.getInstance().player;
        boolean creative = player != null && player.getAbilities().instabuild;
        int spendableXp = player != null ? BeaconWarpRules.getSpendableXp(player) : 0;

        // Status strip at y = yo + 44: connection summary on left, spendable XP on right.
        String xpText = creative
            ? "Creative (Free)"
            : ("XP: " + spendableXp + " (Lv." + (player != null ? player.experienceLevel : 0) + ")");
        int xpColor = creative ? 0xFFFFDF6B : 0xFF6CFF9A;
        int xpW = font.width(xpText);
        g.drawString(font, xpText, cx + fullW - xpW - 1, yo + 44, xpColor, false);

        List<BeaconWarpTargetsPayload.WarpTarget> targets = data != null ? data.targets() : List.of();
        String statusLeft;
        int statusColor;
        if (data == null) {
            statusLeft = "Loading waypoints...";
            statusColor = 0xFF8B9AB4;
        } else if (!data.canWarpFromOrigin()) {
            statusLeft = data.statusHint();
            statusColor = 0xFFFFB84D;
        } else if (targets.isEmpty()) {
            statusLeft = "No linked beacons";
            statusColor = 0xFF8B9AB4;
        } else {
            int discoveredCount = 0;
            for (BeaconWarpTargetsPayload.WarpTarget t : targets) {
                if (t.discovered()) discoveredCount++;
            }
            statusLeft = discoveredCount + "/" + targets.size() + " visited";
            statusColor = 0xFFBFE9FF;
        }
        int maxStatusW = Math.max(40, fullW - xpW - 8);
        if (font.width(statusLeft) > maxStatusW) {
            statusLeft = font.plainSubstrByWidth(statusLeft, maxStatusW - 6) + "...";
        }
        g.drawString(font, statusLeft, cx + 1, yo + 44, statusColor, false);

        if (targets.isEmpty()) {
            int boxY = yo + 58;
            int boxH = 124;
            g.fill(cx, boxY, cx + fullW, boxY + boxH, 0xAA0C121E);
            g.renderOutline(cx, boxY, fullW, boxH, 0xFF223047);
            String line1 = (data != null && !data.canWarpFromOrigin())
                ? data.statusHint()
                : "No Connected Sky Bridges";
            String line2 = (data != null && !data.canWarpFromOrigin())
                ? "Active beacons with Sky Bridges"
                : "Link active beacons via Sky Bridges";
            String line3 = (data != null && !data.canWarpFromOrigin())
                ? "can warp to visited destinations."
                : "and visit them to unlock warping.";
            g.drawCenteredString(font, line1, cx + fullW / 2, boxY + 42, (data != null && !data.canWarpFromOrigin()) ? 0xFFFFB84D : 0xFFD9E6F7);
            g.drawCenteredString(font, line2, cx + fullW / 2, boxY + 60, 0xFF8B9AB4);
            g.drawCenteredString(font, line3, cx + fullW / 2, boxY + 72, 0xFF8B9AB4);
        } else {
            clampWarpScroll();
            int visible = Math.min(WARP_VISIBLE_ROWS, Math.max(0, targets.size() - this.warpScroll));
            int textMaxW = fullW - 98;
            for (int row = 0; row < visible; row++) {
                BeaconWarpTargetsPayload.WarpTarget target = targets.get(this.warpScroll + row);
                int rowY = yo + 56 + row * 33;
                boolean discovered = target.discovered();
                g.fill(cx, rowY, cx + fullW, rowY + 30, discovered ? 0xCC111927 : 0xAA0C111B);
                g.renderOutline(cx, rowY, fullW, 30, discovered ? 0xFF2B3D59 : 0xFF1F2A3C);

                // Left beacon color stripe.
                int stripe = 0xFF000000 | (target.beamColor() & 0xFFFFFF);
                g.fill(cx + 1, rowY + 1, cx + 4, rowY + 29, stripe);

                String name = target.name();
                if (font.width(name) > textMaxW) {
                    name = font.plainSubstrByWidth(name, textMaxW - 6) + "...";
                }
                g.drawString(font, name, cx + 8, rowY + 5, discovered ? 0xFFF2F6FF : 0xFF8C9AB3, false);

                BlockPos p = target.pos();
                String meta = target.distanceBlocks() + "m \u00B7 " + p.getX() + ", " + p.getY() + ", " + p.getZ();
                if (font.width(meta) > textMaxW) {
                    meta = target.distanceBlocks() + "m \u00B7 " + p.getX() + ", " + p.getZ();
                }
                g.drawString(font, meta, cx + 8, rowY + 17, discovered ? 0xFF8EA5C2 : 0xFF637085, false);
            }
        }

        // Footer center info between scroll buttons (x = cx + 50) and Power button (x = cx + 184).
        int fy = yo + 195;
        String footerText;
        if (targets.size() > WARP_VISIBLE_ROWS) {
            int first = this.warpScroll + 1;
            int last = Math.min(targets.size(), this.warpScroll + WARP_VISIBLE_ROWS);
            footerText = first + "-" + last + " of " + targets.size();
        } else {
            footerText = "Visit beacons to unlock";
        }
        g.drawCenteredString(font, footerText, cx + 116, fy + 5, 0xFF7D90AB);
    }

    private static final class TabButton extends AbstractButton {
        private final Tab tab;
        private final BooleanSupplier selected;
        private final Runnable onPressAction;

        TabButton(int x, int y, int w, int h, Tab tab, BooleanSupplier selected, Runnable onPressAction) {
            super(x, y, w, h, Component.literal(tab.label));
            this.tab = tab;
            this.selected = selected;
            this.onPressAction = onPressAction;
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean sel = this.selected.getAsBoolean();
            boolean hov = isHoveredOrFocused();
            int bg = sel ? 0xF0101724 : (hov ? 0xDD1A2538 : 0xCC0D131F);
            int border = sel ? 0xFF2B3A54 : 0xFF1F2B40;
            g.fill(x, y, x + w, y + h, bg);
            // Top colored accent stripe on selected or hovered tab.
            g.fill(x, y, x + w, y + (sel ? 2 : 1), sel ? this.tab.accent : (hov ? this.tab.accent : border));
            g.fill(x, y, x + 1, y + h, border);
            g.fill(x + w - 1, y, x + w, y + h, border);
            if (!sel) {
                g.fill(x, y + h - 1, x + w, y + h, 0xFF2B3A54);
            }
            Font font = Minecraft.getInstance().font;
            int textColor = sel ? 0xFFFFFFFF : (hov ? 0xFFDCE6F7 : 0xFF8B9AB4);
            g.drawCenteredString(font, this.tab.label, x + w / 2, y + (h - 8) / 2 + 1, textColor);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private static final class FlatButton extends AbstractButton {
        private final Supplier<String> label;
        private final BooleanSupplier activeState;
        private final int accent;
        private final Runnable onPressAction;

        FlatButton(int x, int y, int w, int h, Supplier<String> label, BooleanSupplier activeState,
                   int accent, Runnable onPressAction, String tip) {
            super(x, y, w, h, Component.literal(label.get()));
            this.label = label;
            this.activeState = activeState;
            this.accent = accent;
            this.onPressAction = onPressAction;
            if (tip != null && !tip.isEmpty()) {
                this.setTooltip(Tooltip.create(Component.literal(tip)));
            }
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean on = this.activeState.getAsBoolean();
            boolean hov = this.active && isHoveredOrFocused();
            int bg = !this.active ? 0xAA0C111B : (hov ? 0xEE223149 : (on ? 0xDD172438 : 0xCC111927));
            int border = !this.active ? 0xFF1D2738 : (hov ? this.accent : (on ? 0xFF395070 : 0xFF263348));
            g.fill(x, y, x + w, y + h, bg);
            g.renderOutline(x, y, w, h, border);
            if (this.active && on) {
                g.fill(x + 1, y + 1, x + 3, y + h - 1, this.accent);
            }
            Font font = Minecraft.getInstance().font;
            String text = this.label.get();
            int textColor = !this.active ? 0xFF556075 : (on ? 0xFFF2F7FF : 0xFFA2B0C7);
            g.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, textColor);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private static final class ShapeButton extends AbstractButton {
        private final BeaconEffects.Shape shape;
        private final String shortName;
        private final int accent;
        private final BooleanSupplier selected;
        private final Runnable onPressAction;

        ShapeButton(int x, int y, int w, int h, BeaconEffects.Shape shape, String shortName, int accent,
                    BooleanSupplier selected, Runnable onPressAction) {
            super(x, y, w, h, Component.literal(shortName));
            this.shape = shape;
            this.shortName = shortName;
            this.accent = accent;
            this.selected = selected;
            this.onPressAction = onPressAction;
            String nice = shape.name().charAt(0) + shape.name().substring(1).toLowerCase(Locale.ROOT);
            this.setTooltip(Tooltip.create(Component.literal("Shape: " + nice)));
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean sel = this.selected.getAsBoolean();
            boolean hov = isHoveredOrFocused();
            int bg = sel ? 0xEE1D334A : (hov ? 0xEE1C2A40 : 0xCC111927);
            int border = sel ? this.accent : (hov ? 0xFF4F6B94 : 0xFF263348);
            g.fill(x, y, x + w, y + h, bg);
            g.renderOutline(x, y, w, h, border);

            // Mini geometric polygon icon on the left side of the chip.
            drawMiniShape(g, x + 8, y + h / 2, 4, this.shape.sides, sel ? this.accent : 0xFF8FA4C2);
            Font font = Minecraft.getInstance().font;
            g.drawString(font, this.shortName, x + 16, y + (h - 8) / 2, sel ? 0xFFFFFFFF : 0xFFB0BED4, false);
        }

        private static void drawMiniShape(GuiGraphics g, int cx, int cy, int r, int sides, int color) {
            int n = sides == 0 ? 12 : sides;
            double rot = sides == 4 ? Math.PI / 4.0 : -Math.PI / 2.0;
            int prevX = cx + (int) Math.round(Math.cos(rot) * r);
            int prevY = cy + (int) Math.round(Math.sin(rot) * r);
            for (int i = 1; i <= n; i++) {
                double a = rot + (Math.PI * 2.0 * i) / n;
                int nx = cx + (int) Math.round(Math.cos(a) * r);
                int ny = cy + (int) Math.round(Math.sin(a) * r);
                drawLine(g, prevX, prevY, nx, ny, color);
                prevX = nx;
                prevY = ny;
            }
        }

        private static void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
            if (steps == 0) {
                g.fill(x0, y0, x0 + 1, y0 + 1, color);
                return;
            }
            for (int s = 0; s <= steps; s++) {
                int px = x0 + (x1 - x0) * s / steps;
                int py = y0 + (y1 - y0) * s / steps;
                g.fill(px, py, px + 1, py + 1, color);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private static final class SwatchButton extends AbstractButton {
        private final int rgb;
        private final BooleanSupplier selected;
        private final Runnable onPressAction;

        SwatchButton(int x, int y, int w, int h, int rgb, String name, BooleanSupplier selected, Runnable onPressAction) {
            super(x, y, w, h, Component.literal(name));
            this.rgb = rgb & 0xFFFFFF;
            this.selected = selected;
            this.onPressAction = onPressAction;
            this.setTooltip(Tooltip.create(Component.literal(name + String.format(Locale.ROOT, " (#%06X)", this.rgb))));
        }

        @Override
        public void onPress() {
            this.onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean sel = this.selected.getAsBoolean();
            boolean hov = isHoveredOrFocused();
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000 | this.rgb);
            int border = sel ? 0xFFFFFFFF : (hov ? 0xFFC5D8F5 : 0xFF28354B);
            g.renderOutline(x, y, w, h, border);
            if (sel) {
                g.renderOutline(x + 1, y + 1, w - 2, h - 2, 0xFF0B111C);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private static final class StyledSlider extends AbstractSliderButton {
        private final String label;
        private final double min, max, step;
        private final String format;
        private final int accent;
        private final DoubleConsumer onPreview;
        private final Runnable onReleaseCommit;

        StyledSlider(int x, int y, int w, int h, String label, double initial, double min, double max,
                     double step, String format, int accent, DoubleConsumer onPreview, Runnable onReleaseCommit) {
            super(x, y, w, h, Component.empty(), Math.clamp((initial - min) / (max - min), 0.0, 1.0));
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.format = format;
            this.accent = accent;
            this.onPreview = onPreview;
            this.onReleaseCommit = onReleaseCommit;
            updateMessage();
        }

        private double amount() {
            return Math.clamp(this.min + Math.round(this.value * (this.max - this.min) / this.step) * this.step, this.min, this.max);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(this.label + ": " + String.format(Locale.ROOT, this.format, amount())));
        }

        @Override
        protected void applyValue() {
            this.onPreview.accept(amount());
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            this.onReleaseCommit.run();
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hov = isHoveredOrFocused();
            g.fill(x, y, x + w, y + h, 0xDD0C1320);
            int fillW = (int) Math.round((w - 2) * this.value);
            int fillColor = (0x66 << 24) | (this.accent & 0xFFFFFF);
            if (fillW > 0) {
                g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, fillColor);
                g.fill(x + 1 + Math.max(0, fillW - 2), y + 1, x + 1 + fillW, y + h - 1, this.accent);
            }
            g.renderOutline(x, y, w, h, hov ? this.accent : 0xFF2B3B54);
            Font font = Minecraft.getInstance().font;
            g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, 0xFFF2F6FF);
        }
    }

    private static final class RgbSlider extends AbstractSliderButton {
        private final String channel;
        private final int barColor;
        private final IntConsumer onPreview;
        private final Runnable onReleaseCommit;

        RgbSlider(int x, int y, int w, int h, String channel, int initial255, int barColor,
                  IntConsumer onPreview, Runnable onReleaseCommit) {
            super(x, y, w, h, Component.empty(), Math.clamp(initial255 / 255.0, 0.0, 1.0));
            this.channel = channel;
            this.barColor = barColor;
            this.onPreview = onPreview;
            this.onReleaseCommit = onReleaseCommit;
            updateMessage();
        }

        void setChannel(int val255) {
            this.value = Math.clamp(val255 / 255.0, 0.0, 1.0);
            updateMessage();
        }

        private int channelValue() {
            return Math.clamp((int) Math.round(this.value * 255.0), 0, 255);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(this.channel + ": " + channelValue()));
        }

        @Override
        protected void applyValue() {
            this.onPreview.accept(channelValue());
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            this.onReleaseCommit.run();
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hov = isHoveredOrFocused();
            g.fill(x, y, x + w, y + h, 0xDD0C1320);
            int fillW = (int) Math.round((w - 2) * this.value);
            if (fillW > 0) {
                g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, (0x78 << 24) | (this.barColor & 0xFFFFFF));
                g.fill(x + 1 + Math.max(0, fillW - 2), y + 1, x + 1 + fillW, y + h - 1, this.barColor);
            }
            g.renderOutline(x, y, w, h, hov ? this.barColor : 0xFF2B3B54);
            Font font = Minecraft.getInstance().font;
            g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, 0xFFF2F6FF);
        }
    }
}
