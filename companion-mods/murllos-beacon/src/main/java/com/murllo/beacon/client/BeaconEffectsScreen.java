package com.murllo.beacon.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/** Two columns with at most six rows, including at Minecraft's smallest GUI scale. */
final class BeaconEffectsScreen extends Screen {
    enum Page {
        LOCAL("Local Effects"), SKY("Sky Effects"), FUNNEL("Light Funnel"), VORTEX("Particle Vortex"),
        DEBRIS("Orbiting Debris"), IGNITION("Ignition & Light Plates");
        final String title;
        Page(String title) { this.title = title; }
    }

    private final Screen parent;
    private final Page page;
    private final BeaconClientConfig config = BeaconClientConfig.get();
    private final BeaconEffects fx = config.effects;
    private int firstX, firstY, colWidth, index;

    BeaconEffectsScreen(Screen parent, Page page) {
        super(Component.literal(page.title));
        this.parent = parent;
        this.page = page;
    }

    @Override
    protected void init() {
        colWidth = Math.min(218, (width - 30) / 2);
        firstX = width / 2 - colWidth - 3;
        firstY = height / 2 - 64;
        index = 0;
        switch (page) {
            case LOCAL -> {
                open(Page.IGNITION, "Choose the launch shape, color, sparks and small rings.");
                open(Page.FUNNEL, "Change the large rings around the beam.");
                open(Page.VORTEX, "Adjust the stream of particles rising from the pyramid.");
                open(Page.DEBRIS, "Change the orbit of luminous cubes around the base.");
                toggle("Pyramid glint", () -> fx.pyramidGlint, b -> fx.pyramidGlint = b, "Twinkling lights on the pyramid steps.");
                toggle("Nozzle", () -> fx.nozzle, b -> fx.nozzle = b, "Small rotating squares at the beam source.");
                toggle("Pressure rings", () -> fx.pressureRings, b -> fx.pressureRings = b, "Tight pulses climbing the beam.");
                toggle("Light plates", () -> fx.plates, b -> fx.plates = b, "Rotating plates that rise at ignition.");
                button(() -> "Enable local effects", () -> setLocal(true), "Enable all local layers.");
                button(() -> "Disable local effects", () -> setLocal(false), "Hide local layers while keeping sky effects.");
            }
            case IGNITION -> {
                toggle("Shockwave", () -> fx.ignition, b -> fx.ignition = b, "Paired expanding edges at the beacon.");
                toggle("Sparks", () -> fx.sparks, b -> fx.sparks = b, "An upward spray on activation.");
                cycle("Shape", () -> fx.ignitionShape, s -> fx.ignitionShape = s, "Outline used for both shockwaves.");
                cycle("Color", () -> fx.ignitionColor, c -> fx.ignitionColor = c, "Tint both waves, the burst and the rotating plates.");
                toggle("Containment rings", () -> fx.containment, b -> fx.containment = b, "Small rotating rings inside the funnel.");
                toggle("Light plates", () -> fx.plates, b -> fx.plates = b, "Plates climb the beam on ignition.");
            }
            case FUNNEL -> {
                toggle("Funnel", () -> fx.funnel, b -> fx.funnel = b, "One widening ring per pyramid tier.");
                cycle("Color", () -> fx.funnelColor, c -> fx.funnelColor = c, "Beam samples the glass color at each ring. Block uses the block directly below the beacon.");
                cycle("Shape", () -> fx.shape, s -> fx.shape = s, "Choose circles or polygons with 3, 4, 5, 6 or 8 sides.");
                toggle("Long range", () -> fx.funnelLongRange, b -> fx.funnelLongRange = b, "Keep rings visible out to 1,024 blocks.");
                toggle("Rotation", () -> fx.rotate, b -> fx.rotate = b, "Adjacent polygons turn in opposite directions.");
                toggle("Resonance", () -> fx.resonance, b -> fx.resonance = b, "A small ripple travels up the funnel.");
                toggle("Contractions", () -> fx.contractions, b -> fx.contractions = b, "Tighten and release the rings in sequence.");
            }
            case VORTEX -> {
                toggle("Vortex", () -> fx.vortex, b -> fx.vortex = b, "Particles rise from the pyramid toward the beam.");
                cycle("Color", () -> fx.vortexColor, c -> fx.vortexColor = c, "Use the supporting block, beam by height, white or spectrum.");
                toggle("Spiral", () -> fx.spiral, b -> fx.spiral = b, "Turn off for a direct path to the beam.");
                toggle("Count by level", () -> fx.vortexByLevel, b -> fx.vortexByLevel = b, "Fewer particles on smaller pyramids.");
                slider("Particles", fx.particles, 10, 600, 10, "%.0f", v -> fx.particles = (int)v);
                slider("Curve", fx.curve, 0, 2, 0.1, "%.1fx", v -> fx.curve = v);
                slider("Speed", fx.vortexSpeed, 0.2, 3, 0.1, "%.1fx", v -> fx.vortexSpeed = v);
                slider("Size", fx.particleSize * 100, 25, 200, 5, "%.0f%%", v -> fx.particleSize = v / 100);
            }
            case DEBRIS -> {
                toggle("Debris", () -> fx.debris, b -> fx.debris = b, "An orbit of glowing cubes encircles the pyramid.");
                cycle("Color", () -> fx.debrisColor, c -> fx.debrisColor = c, "Color sampled at each cube's altitude.");
                toggle("Capture", () -> fx.capture, b -> fx.capture = b, "Debris flies outward before it settles into orbit.");
                toggle("Tilt", () -> fx.tilt, b -> fx.tilt = b, "Tilt the orbit around the beam.");
                toggle("Count by level", () -> fx.countByLevel, b -> fx.countByLevel = b, "Scale the count with the pyramid tier.");
                slider("Max cubes", fx.cubes, 10, 200, 5, "%.0f", v -> fx.cubes = (int)v);
                toggle("Radius by level", () -> fx.radiusByLevel, b -> fx.radiusByLevel = b, "Scale the radius with the pyramid tier.");
                slider("Radius", fx.radius, 2, 32, 0.5, "%.1f", v -> fx.radius = v);
                slider("Cube size", fx.cubeSize, 0.05, 0.65, 0.05, "%.2f", v -> fx.cubeSize = v);
                slider("Speed", fx.orbitSpeed * 100, 0, 200, 5, "%.0f%%", v -> fx.orbitSpeed = v / 100);
                toggle("Long range", () -> fx.debrisLongRange, b -> fx.debrisLongRange = b, "Keep the orbit visible up to 1,024 blocks.");
            }
            case SKY -> {
                toggle("Beacon aurora", () -> fx.aurora, b -> fx.aurora = b, "Moving curtains above each active beacon, even without a bridge.");
                cycle("Color", () -> fx.auroraColor, c -> fx.auroraColor = c, "Default blends green, cyan, blue and violet.");
                toggle("Night only", () -> fx.nightOnly, b -> fx.nightOnly = b, "Fade the aurora in at dusk and out at dawn.");
                toggle("Scale by level", () -> fx.scaleByLevel, b -> fx.scaleByLevel = b, "Full aurora size at tier ten.");
                slider("Transparency", fx.transparency * 100, 0, 100, 5, "%.0f%%", v -> fx.transparency = v / 100);
                toggle("Celestial halo", () -> fx.halo, b -> fx.halo = b, "Segmented rings above the aurora.");
                toggle("Sky shockwave", () -> fx.skyWave, b -> fx.skyWave = b, "Second, high expanding wave after ignition.");
                toggle("Sky bridges", () -> config.interBeaconLinksEnabled, b -> config.interBeaconLinksEnabled = b, "Connect active beams high above the funnel.");
                toggle("Same color only", () -> fx.matchingLinks, b -> fx.matchingLinks = b, "Require equal colors at the bridge anchors.");
                button(() -> fx.useCombinedReach ? "Range: Combined" : "Range: 15,000", () -> fx.useCombinedReach = !fx.useCombinedReach,
                    "Use the sum of the beacons' ranges or a fixed 15,000 blocks.");
            }
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
            .bounds(firstX, firstY + 6 * 23 + 3, colWidth * 2 + 6, 20).build());
    }

    private void setLocal(boolean state) {
        fx.funnel = fx.vortex = fx.debris = fx.nozzle = fx.pressureRings = fx.pyramidGlint =
            fx.plates = fx.containment = fx.ignition = fx.sparks = state;
        rebuildWidgets();
    }

    private void open(Page dest, String hint) {
        button(() -> dest.title + "...", () -> minecraft.setScreen(new BeaconEffectsScreen(this, dest)), hint);
    }

    private int x() { return firstX + index % 2 * (colWidth + 6); }
    private int y() { return firstY + index / 2 * 23; }

    private void button(Supplier<String> label, Runnable action, String hint) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(x(), y(), colWidth, 20).tooltip(Tooltip.create(Component.literal(hint))).build());
        index++;
    }

    private void toggle(String label, Supplier<Boolean> value, Consumer<Boolean> set, String hint) {
        button(() -> label + (value.get() ? ": ON" : ": OFF"), () -> set.accept(!value.get()), hint);
    }

    private <T extends Enum<T>> void cycle(String label, Supplier<T> value, Consumer<T> set, String hint) {
        T[] options = value.get().getDeclaringClass().getEnumConstants();
        button(() -> {
            String name = value.get().name();
            return label + ": " + name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
        }, () -> set.accept(options[(value.get().ordinal() + 1) % options.length]), hint);
    }

    private void slider(String label, double initial, double min, double max, double step, String format, DoubleConsumer set) {
        addRenderableWidget(new AbstractSliderButton(x(), y(), colWidth, 20, Component.empty(), (initial - min) / (max - min)) {
            { updateMessage(); }
            private double amount() { return min + Math.round(value * (max - min) / step) * step; }
            @Override protected void updateMessage() {
                setMessage(Component.literal(label + ": " + String.format(Locale.ROOT, format, amount())));
            }
            @Override protected void applyValue() { set.accept(amount()); }
        });
        index++;
    }

    @Override public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int right = firstX + 2 * colWidth + 6;
        g.fill(firstX - 6, firstY - 25, right + 6, firstY + 167, 0xc408101d);
        g.fill(firstX, firstY - 6, right, firstY - 5, page == Page.SKY ? 0xff95baff : 0xff5bdec6);
        g.drawCenteredString(font, title, width / 2, firstY - 19, 0xffffffff);
    }

    @Override public void onClose() {
        config.save();
        minecraft.setScreen(parent);
    }
}
