package com.murllo.beacon;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common/server configuration for Murllo's Beacons ({@code config/murllos-beacon-common.toml}).
 * Controls beacon warp XP costs (free by default) and sky-bridge shared benefit behavior.
 */
public final class BeaconConfig {
    public static final boolean DEFAULT_WARP_XP_COST_ENABLED = false;
    public static final double DEFAULT_WARP_BASE_XP = 5.0;
    public static final int DEFAULT_WARP_MIN_XP = 5;
    public static final double DEFAULT_WARP_DISTANCE_MULTIPLIER = 0.45;
    public static final double DEFAULT_WARP_DISTANCE_EXPONENT = 0.78;
    public static final int DEFAULT_RIFT_SAME_DIM_SURCHARGE = 35;
    public static final int DEFAULT_RIFT_SAME_DIM_MIN_XP = 50;
    public static final int DEFAULT_INTERDIMENSIONAL_XP_COST = 250;

    public static final boolean DEFAULT_SHARED_BENEFITS_ENABLED = true;
    public static final int DEFAULT_SHARED_LEVELS_PER_BEACON = 1;
    public static final int DEFAULT_MAX_SHARED_LEVELS = 10;

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue WARP_XP_COST_ENABLED;
    public static final ModConfigSpec.DoubleValue WARP_BASE_XP;
    public static final ModConfigSpec.IntValue WARP_MIN_XP;
    public static final ModConfigSpec.DoubleValue WARP_DISTANCE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue WARP_DISTANCE_EXPONENT;
    public static final ModConfigSpec.IntValue RIFT_SAME_DIM_SURCHARGE;
    public static final ModConfigSpec.IntValue RIFT_SAME_DIM_MIN_XP;
    public static final ModConfigSpec.IntValue INTERDIMENSIONAL_XP_COST;

    public static final ModConfigSpec.BooleanValue SHARED_BENEFITS_ENABLED;
    public static final ModConfigSpec.IntValue SHARED_LEVELS_PER_BEACON;
    public static final ModConfigSpec.IntValue MAX_SHARED_LEVELS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Waypoint teleportation (Sky-Bridge and Dimensional Rift warp) settings.")
            .push("warp");

        WARP_XP_COST_ENABLED = builder
            .comment("If true, warping between beacons costs experience points. Default is false (free teleportation).")
            .define("xpCostEnabled", DEFAULT_WARP_XP_COST_ENABLED);

        WARP_BASE_XP = builder
            .comment("Flat base XP added to same-dimension sky-bridge warp cost when xpCostEnabled is true.")
            .defineInRange("baseXpCost", DEFAULT_WARP_BASE_XP, 0.0, 10000.0);

        WARP_MIN_XP = builder
            .comment("Minimum XP cost for a same-dimension sky-bridge warp when xpCostEnabled is true.")
            .defineInRange("minXpCost", DEFAULT_WARP_MIN_XP, 0, 10000);

        WARP_DISTANCE_MULTIPLIER = builder
            .comment("Multiplier applied to (distance ^ distanceExponent) when xpCostEnabled is true.")
            .defineInRange("distanceMultiplier", DEFAULT_WARP_DISTANCE_MULTIPLIER, 0.0, 1000.0);

        WARP_DISTANCE_EXPONENT = builder
            .comment("Sub-linear distance exponent for sky-bridge warp XP scaling when xpCostEnabled is true.")
            .defineInRange("distanceExponent", DEFAULT_WARP_DISTANCE_EXPONENT, 0.0, 2.0);

        RIFT_SAME_DIM_SURCHARGE = builder
            .comment("Extra XP added on top of distance cost for same-dimension Dimensional Rift warps.")
            .defineInRange("sameDimensionRiftSurcharge", DEFAULT_RIFT_SAME_DIM_SURCHARGE, 0, 10000);

        RIFT_SAME_DIM_MIN_XP = builder
            .comment("Minimum XP cost for same-dimension Dimensional Rift warps when xpCostEnabled is true.")
            .defineInRange("sameDimensionRiftMinCost", DEFAULT_RIFT_SAME_DIM_MIN_XP, 0, 10000);

        INTERDIMENSIONAL_XP_COST = builder
            .comment("Fixed XP cost for cross-dimension Dimensional Rift warps when xpCostEnabled is true.")
            .defineInRange("interdimensionalXpCost", DEFAULT_INTERDIMENSIONAL_XP_COST, 0, 100000);

        builder.pop();

        builder.comment("Shared beacon powers across same-dimension sky-bridge networks.")
            .push("shared_benefits");

        SHARED_BENEFITS_ENABLED = builder
            .comment("If true, beacons connected via sky bridges share levels of their selected effect with linked beacons that have a different effect.")
            .define("enabled", DEFAULT_SHARED_BENEFITS_ENABLED);

        SHARED_LEVELS_PER_BEACON = builder
            .comment("Effect levels contributed by each connected beacon with a different effect.")
            .defineInRange("levelsPerConnectedBeacon", DEFAULT_SHARED_LEVELS_PER_BEACON, 1, 10);

        MAX_SHARED_LEVELS = builder
            .comment("Maximum stacked shared levels a beacon can inherit for a single effect.")
            .defineInRange("maxSharedLevels", DEFAULT_MAX_SHARED_LEVELS, 1, 255);

        builder.pop();

        SPEC = builder.build();
    }

    private BeaconConfig() {
    }

    public static boolean isWarpXpCostEnabled() {
        return SPEC.isLoaded() ? WARP_XP_COST_ENABLED.get() : DEFAULT_WARP_XP_COST_ENABLED;
    }

    public static BeaconWarpRules.WarpCostConfig warpCostConfig() {
        if (!SPEC.isLoaded()) {
            return BeaconWarpRules.WarpCostConfig.FREE_DEFAULT;
        }
        return new BeaconWarpRules.WarpCostConfig(
            WARP_XP_COST_ENABLED.get(),
            WARP_BASE_XP.get(),
            WARP_MIN_XP.get(),
            WARP_DISTANCE_MULTIPLIER.get(),
            WARP_DISTANCE_EXPONENT.get(),
            RIFT_SAME_DIM_SURCHARGE.get(),
            RIFT_SAME_DIM_MIN_XP.get(),
            INTERDIMENSIONAL_XP_COST.get()
        );
    }

    public static boolean isSharedBenefitsEnabled() {
        return SPEC.isLoaded() ? SHARED_BENEFITS_ENABLED.get() : DEFAULT_SHARED_BENEFITS_ENABLED;
    }

    public static int sharedLevelsPerBeacon() {
        return SPEC.isLoaded() ? SHARED_LEVELS_PER_BEACON.get() : DEFAULT_SHARED_LEVELS_PER_BEACON;
    }

    public static int maxSharedLevels() {
        return SPEC.isLoaded() ? MAX_SHARED_LEVELS.get() : DEFAULT_MAX_SHARED_LEVELS;
    }
}
