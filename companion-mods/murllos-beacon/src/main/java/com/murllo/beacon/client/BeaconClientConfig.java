package com.murllo.beacon.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BeaconClientConfig {
    public static final LaserVisibility DEFAULT_LASER_VISIBILITY = LaserVisibility.ALWAYS;
    public static final boolean DEFAULT_ORBITING_CLOUDS = true;
    public static final boolean DEFAULT_COLORED_CLOUDS = true;
    public static final boolean DEFAULT_COLORED_CLOUD_GLOW_BOOST = false;
    public static final boolean DEFAULT_INTER_BEACON_LINKS = true;
    public static final double DEFAULT_BEAM_THICKNESS = 0.13;
    public static final double DEFAULT_CLOUD_SHADER_BLOOM = 1.0;
    public static final boolean DEFAULT_PAUSED_PULSE_ENABLED = true;
    public static final double DEFAULT_PAUSED_PULSE_INTERVAL = 2.0;
    public static final double MIN_PAUSED_PULSE_INTERVAL = 0.5;
    public static final double MAX_PAUSED_PULSE_INTERVAL = 5.0;
    private static final double MIN_CLOUD_LUMINANCE = 0.12;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("murllos-beacon-client.json");

    public BeaconEffects effects = new BeaconEffects();
    public LaserVisibility laserVisibility = DEFAULT_LASER_VISIBILITY;
    public boolean orbitingCloudsEnabled = DEFAULT_ORBITING_CLOUDS;
    public boolean coloredCloudsEnabled = DEFAULT_COLORED_CLOUDS;
    public boolean coloredCloudGlowBoost = DEFAULT_COLORED_CLOUD_GLOW_BOOST;
    public boolean interBeaconLinksEnabled = DEFAULT_INTER_BEACON_LINKS;
    public double beamThickness = DEFAULT_BEAM_THICKNESS;
    public double cloudShaderBloom = DEFAULT_CLOUD_SHADER_BLOOM;
    public boolean pausedPulseEnabled = DEFAULT_PAUSED_PULSE_ENABLED;
    public double pausedPulseIntervalSeconds = DEFAULT_PAUSED_PULSE_INTERVAL;

    private static BeaconClientConfig instance;

    private BeaconClientConfig() {
    }

    public static BeaconClientConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public static BeaconClientConfig load() {
        BeaconClientConfig cfg = new BeaconClientConfig();
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
                BeaconClientConfig parsed = GSON.fromJson(json, BeaconClientConfig.class);
                if (parsed != null) {
                    if (parsed.effects != null) {
                        parsed.effects.validate();
                        cfg.effects = parsed.effects;
                    }
                    if (parsed.laserVisibility != null) {
                        cfg.laserVisibility = parsed.laserVisibility;
                    }
                    cfg.orbitingCloudsEnabled = parsed.orbitingCloudsEnabled;
                    cfg.coloredCloudsEnabled = parsed.coloredCloudsEnabled;
                    cfg.coloredCloudGlowBoost = parsed.coloredCloudGlowBoost;
                    cfg.interBeaconLinksEnabled = parsed.interBeaconLinksEnabled;
                    cfg.beamThickness = clamp01(parsed.beamThickness, DEFAULT_BEAM_THICKNESS);
                    cfg.cloudShaderBloom = clamp01(parsed.cloudShaderBloom, DEFAULT_CLOUD_SHADER_BLOOM);
                    cfg.pausedPulseEnabled = parsed.pausedPulseEnabled;
                    cfg.pausedPulseIntervalSeconds = clampRange(
                        parsed.pausedPulseIntervalSeconds,
                        MIN_PAUSED_PULSE_INTERVAL,
                        MAX_PAUSED_PULSE_INTERVAL,
                        DEFAULT_PAUSED_PULSE_INTERVAL
                    );
                }
            } catch (IOException | RuntimeException ignored) {
            }
        }
        return cfg;
    }

    public boolean isLongRangeEnabled() {
        return this.laserVisibility != LaserVisibility.VANILLA;
    }

    public double getCloudLuminance() {
        double b = clamp01(this.cloudShaderBloom, DEFAULT_CLOUD_SHADER_BLOOM);
        return MIN_CLOUD_LUMINANCE + (1.0 - MIN_CLOUD_LUMINANCE) * Math.pow(b, 1.6);
    }

    public void resetToDefaults() {
        this.effects = new BeaconEffects();
        this.laserVisibility = DEFAULT_LASER_VISIBILITY;
        this.orbitingCloudsEnabled = DEFAULT_ORBITING_CLOUDS;
        this.coloredCloudsEnabled = DEFAULT_COLORED_CLOUDS;
        this.coloredCloudGlowBoost = DEFAULT_COLORED_CLOUD_GLOW_BOOST;
        this.interBeaconLinksEnabled = DEFAULT_INTER_BEACON_LINKS;
        this.beamThickness = DEFAULT_BEAM_THICKNESS;
        this.cloudShaderBloom = DEFAULT_CLOUD_SHADER_BLOOM;
        this.pausedPulseEnabled = DEFAULT_PAUSED_PULSE_ENABLED;
        this.pausedPulseIntervalSeconds = DEFAULT_PAUSED_PULSE_INTERVAL;
        this.save();
    }

    public void save() {
        this.effects.validate();
        if (this.laserVisibility == null) {
            this.laserVisibility = DEFAULT_LASER_VISIBILITY;
        }
        this.beamThickness = clamp01(this.beamThickness, DEFAULT_BEAM_THICKNESS);
        this.cloudShaderBloom = clamp01(this.cloudShaderBloom, DEFAULT_CLOUD_SHADER_BLOOM);
        this.pausedPulseIntervalSeconds = clampRange(
            this.pausedPulseIntervalSeconds,
            MIN_PAUSED_PULSE_INTERVAL,
            MAX_PAUSED_PULSE_INTERVAL,
            DEFAULT_PAUSED_PULSE_INTERVAL
        );
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public double getDistanceDivisor(boolean scoping) {
        double baseDivisor = lerp(165.0, 36.0, this.beamThickness);
        return scoping ? baseDivisor * 2.5 : baseDivisor;
    }

    private static double clamp01(double value, double fallback) {
        return clampRange(value, 0.0, 1.0, fallback);
    }

    private static double clampRange(double value, double min, double max, double fallback) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return fallback;
        return Math.max(min, Math.min(max, value));
    }

    private static double lerp(double min, double max, double t) {
        return min + (max - min) * clamp01(t, DEFAULT_BEAM_THICKNESS);
    }

    public enum LaserVisibility {
        ALWAYS("Always", "Infinite range. The laser beam remains visible from any distance."),
        BEACON_REACH("Only in Beacon's Reach", "Fully visible within the beacon's active reach (with vanilla render distance as minimum), fading out smoothly over up to 50 blocks beyond the edge."),
        VANILLA("Vanilla", "Disables long-range laser rendering. Uses standard vanilla render distance with a smooth fade-out over the last 50 blocks.");

        private final String displayName;
        private final String tooltip;

        LaserVisibility(String displayName, String tooltip) {
            this.displayName = displayName;
            this.tooltip = tooltip;
        }

        public String getDisplayName() { return this.displayName; }
        public String getTooltip() { return this.tooltip; }
        public LaserVisibility next() {
            LaserVisibility[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }
}
