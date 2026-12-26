package com.murllo.beacon;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common/server configuration for Murllo's Beacons ({@code config/murllos-beacon-common.toml}).
 * Controls beacon warp XP costs (free by default) and sky-bridge shared benefit behavior.
 */
public final class BeaconConfig {
    public static final boolean DEFAULT_WARP_XP_COST_ENABLED = false;
    public static final boolean DEFAULT_WARP_REQUIRE_DISCOVERY = false;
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

    public static final int DEFAULT_IRON_TIER_VALUE = 1;
    public static final int DEFAULT_GOLD_TIER_VALUE = 2;
    public static final int DEFAULT_DIAMOND_TIER_VALUE = 3;
    public static final int DEFAULT_EMERALD_TIER_VALUE = 4;
    public static final int DEFAULT_NETHERITE_TIER_VALUE = 6;
    public static final int DEFAULT_MODDED_TIER_VALUE = 1;
    public static final int DEFAULT_BONUS_RADIUS_PER_TIER = 16;

    public static final double DEFAULT_REACH_BLOCK_RANGE_PER_LEVEL = 1.0;
    public static final double DEFAULT_REACH_ENTITY_RANGE_PER_LEVEL = 1.0;

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue WARP_XP_COST_ENABLED;
    public static final ModConfigSpec.BooleanValue WARP_REQUIRE_DISCOVERY;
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

    public static final ModConfigSpec.IntValue IRON_TIER_VALUE;
    public static final ModConfigSpec.IntValue GOLD_TIER_VALUE;
    public static final ModConfigSpec.IntValue DIAMOND_TIER_VALUE;
    public static final ModConfigSpec.IntValue EMERALD_TIER_VALUE;
    public static final ModConfigSpec.IntValue NETHERITE_TIER_VALUE;
    public static final ModConfigSpec.IntValue MODDED_TIER_VALUE;
    public static final ModConfigSpec.IntValue BONUS_RADIUS_PER_TIER;

    public static final ModConfigSpec.DoubleValue REACH_BLOCK_RANGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue REACH_ENTITY_RANGE_PER_LEVEL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Waypoint teleportation (Sky-Bridge and Dimensional Rift warp) settings.")
            .push("warp");

        WARP_XP_COST_ENABLED = builder
            .comment("If true, warping between beacons costs experience points. Default is false (free teleportation).")
            .define("xpCostEnabled", DEFAULT_WARP_XP_COST_ENABLED);

        WARP_REQUIRE_DISCOVERY = builder
            .comment("If true, players must physically visit a beacon before warping to it. Default is false (any beacon connected on the network is warpable).")
            .define("requireDiscovery", DEFAULT_WARP_REQUIRE_DISCOVERY);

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

        builder.comment("Material block weights counting toward pyramid tier block totals (9..1770 for Tiers 1..10).")
            .push("pyramid");

        IRON_TIER_VALUE = builder
            .comment("Equivalent block value of an Iron Block toward pyramid tier totals.")
            .defineInRange("ironTierValue", DEFAULT_IRON_TIER_VALUE, 1, 64);

        GOLD_TIER_VALUE = builder
            .comment("Equivalent block value of a Gold Block toward pyramid tier totals.")
            .defineInRange("goldTierValue", DEFAULT_GOLD_TIER_VALUE, 1, 64);

        DIAMOND_TIER_VALUE = builder
            .comment("Equivalent block value of a Diamond Block toward pyramid tier totals.")
            .defineInRange("diamondTierValue", DEFAULT_DIAMOND_TIER_VALUE, 1, 64);

        EMERALD_TIER_VALUE = builder
            .comment("Equivalent block value of an Emerald Block toward pyramid tier totals.")
            .defineInRange("emeraldTierValue", DEFAULT_EMERALD_TIER_VALUE, 1, 64);

        NETHERITE_TIER_VALUE = builder
            .comment("Equivalent block value of a Netherite Block toward pyramid tier totals.")
            .defineInRange("netheriteTierValue", DEFAULT_NETHERITE_TIER_VALUE, 1, 64);

        MODDED_TIER_VALUE = builder
            .comment("Equivalent block value of modded #minecraft:beacon_base_blocks toward pyramid tier totals.")
            .defineInRange("moddedTierValue", DEFAULT_MODDED_TIER_VALUE, 1, 64);

        BONUS_RADIUS_PER_TIER = builder
            .comment("Extra beacon effect radius (in blocks) added per effective pyramid tier. Default is 16 (1 full chunk per tier).")
            .defineInRange("bonusRadiusPerTier", DEFAULT_BONUS_RADIUS_PER_TIER, 0, 256);

        builder.pop();

        builder.comment("Reach beacon effect settings.")
            .push("reach");

        REACH_BLOCK_RANGE_PER_LEVEL = builder
            .comment("Bonus block interaction range (in blocks) granted per level of Reach.")
            .defineInRange("blockRangePerLevel", DEFAULT_REACH_BLOCK_RANGE_PER_LEVEL, 0.25, 16.0);

        REACH_ENTITY_RANGE_PER_LEVEL = builder
            .comment("Bonus entity interaction range (in blocks) granted per level of Reach.")
            .defineInRange("entityRangePerLevel", DEFAULT_REACH_ENTITY_RANGE_PER_LEVEL, 0.0, 16.0);

        builder.pop();

        SPEC = builder.build();
    }

    private BeaconConfig() {
    }

    public static boolean isWarpXpCostEnabled() {
        return SPEC.isLoaded() ? WARP_XP_COST_ENABLED.get() : DEFAULT_WARP_XP_COST_ENABLED;
    }

    public static boolean isWarpDiscoveryRequired() {
        return SPEC.isLoaded() ? WARP_REQUIRE_DISCOVERY.get() : DEFAULT_WARP_REQUIRE_DISCOVERY;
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

    public static int ironTierValue() {
        return SPEC.isLoaded() ? IRON_TIER_VALUE.get() : DEFAULT_IRON_TIER_VALUE;
    }

    public static int goldTierValue() {
        return SPEC.isLoaded() ? GOLD_TIER_VALUE.get() : DEFAULT_GOLD_TIER_VALUE;
    }

    public static int diamondTierValue() {
        return SPEC.isLoaded() ? DIAMOND_TIER_VALUE.get() : DEFAULT_DIAMOND_TIER_VALUE;
    }

    public static int emeraldTierValue() {
        return SPEC.isLoaded() ? EMERALD_TIER_VALUE.get() : DEFAULT_EMERALD_TIER_VALUE;
    }

    public static int netheriteTierValue() {
        return SPEC.isLoaded() ? NETHERITE_TIER_VALUE.get() : DEFAULT_NETHERITE_TIER_VALUE;
    }

    public static int moddedTierValue() {
        return SPEC.isLoaded() ? MODDED_TIER_VALUE.get() : DEFAULT_MODDED_TIER_VALUE;
    }

    public static int bonusRadiusPerTier() {
        return SPEC.isLoaded() ? BONUS_RADIUS_PER_TIER.get() : DEFAULT_BONUS_RADIUS_PER_TIER;
    }

    public static double reachBlockRangePerLevel() {
        return SPEC.isLoaded() ? REACH_BLOCK_RANGE_PER_LEVEL.get() : DEFAULT_REACH_BLOCK_RANGE_PER_LEVEL;
    }

    public static double reachEntityRangePerLevel() {
        return SPEC.isLoaded() ? REACH_ENTITY_RANGE_PER_LEVEL.get() : DEFAULT_REACH_ENTITY_RANGE_PER_LEVEL;
    }
}
