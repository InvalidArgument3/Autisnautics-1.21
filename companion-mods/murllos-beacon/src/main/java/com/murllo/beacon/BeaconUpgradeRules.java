package com.murllo.beacon;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pure tier-cost and upgrade-difference math for Murllo's Beacons.
 * Decoupled from Minecraft {@code Items} registry bootstrap so unit tests can verify every
 * upgrade path deterministically without booting the full server registry.
 */
public final class BeaconUpgradeRules {
    public static final int MAX_TIER = 10;
    public static final double BASE_RADIUS = 10.0;

    public enum Currency {
        IRON_INGOT(null, 1),
        IRON_BLOCK(IRON_INGOT, 9),
        GOLD_INGOT(null, 1),
        GOLD_BLOCK(GOLD_INGOT, 9),
        EMERALD(null, 1),
        EMERALD_BLOCK(EMERALD, 9),
        DIAMOND(null, 1),
        DIAMOND_BLOCK(DIAMOND, 9),
        NETHERITE_SCRAP(null, 1),
        NETHERITE_INGOT(NETHERITE_SCRAP, 4),
        NETHERITE_BLOCK(NETHERITE_INGOT, 9);

        @Nullable
        public final Currency smallUnit;
        public final int smallUnitsPerUnit;

        Currency(@Nullable Currency smallUnit, int smallUnitsPerUnit) {
            this.smallUnit = smallUnit;
            this.smallUnitsPerUnit = smallUnitsPerUnit;
        }
    }

    public record CurrencyCost(Currency currency, int count) {
    }

    // Activation costs across all tiers (1/4 of original Murllo's Beacons baseline).
    private static final Map<Integer, List<CurrencyCost>> TIER_COSTS = Map.ofEntries(
        Map.entry(1, List.of(
            new CurrencyCost(Currency.IRON_INGOT, 12),
            new CurrencyCost(Currency.GOLD_INGOT, 8),
            new CurrencyCost(Currency.EMERALD, 6),
            new CurrencyCost(Currency.DIAMOND, 1)
        )),
        Map.entry(2, List.of(
            new CurrencyCost(Currency.IRON_BLOCK, 8),
            new CurrencyCost(Currency.GOLD_BLOCK, 4),
            new CurrencyCost(Currency.EMERALD, 16),
            new CurrencyCost(Currency.DIAMOND, 3)
        )),
        Map.entry(3, List.of(
            new CurrencyCost(Currency.IRON_BLOCK, 16),
            new CurrencyCost(Currency.GOLD_BLOCK, 6),
            new CurrencyCost(Currency.EMERALD_BLOCK, 3),
            new CurrencyCost(Currency.DIAMOND, 6),
            new CurrencyCost(Currency.NETHERITE_SCRAP, 1)
        )),
        Map.entry(4, List.of(
            new CurrencyCost(Currency.GOLD_BLOCK, 16),
            new CurrencyCost(Currency.EMERALD_BLOCK, 8),
            new CurrencyCost(Currency.DIAMOND, 12),
            new CurrencyCost(Currency.NETHERITE_SCRAP, 2)
        )),
        Map.entry(5, List.of(
            new CurrencyCost(Currency.EMERALD_BLOCK, 16),
            new CurrencyCost(Currency.DIAMOND_BLOCK, 3),
            new CurrencyCost(Currency.NETHERITE_INGOT, 1)
        )),
        Map.entry(6, List.of(
            new CurrencyCost(Currency.DIAMOND_BLOCK, 6),
            new CurrencyCost(Currency.NETHERITE_SCRAP, 6),
            new CurrencyCost(Currency.NETHERITE_INGOT, 2)
        )),
        Map.entry(7, List.of(
            new CurrencyCost(Currency.DIAMOND_BLOCK, 12),
            new CurrencyCost(Currency.NETHERITE_INGOT, 2)
        )),
        Map.entry(8, List.of(
            new CurrencyCost(Currency.DIAMOND_BLOCK, 16),
            new CurrencyCost(Currency.NETHERITE_INGOT, 3)
        )),
        Map.entry(9, List.of(
            new CurrencyCost(Currency.NETHERITE_INGOT, 5)
        )),
        Map.entry(10, List.of(
            new CurrencyCost(Currency.NETHERITE_INGOT, 7)
        ))
    );

    private static final double[] TIER_VALUE_NI = {
        0.0,
        1.0 / 24.0, // Tier 1
        0.125,      // Tier 2
        0.25,       // Tier 3 (1 netherite scrap)
        0.5,        // Tier 4 (2 netherite scrap)
        1.0,        // Tier 5 (1 netherite ingot)
        1.5,        // Tier 6 (6 netherite scrap)
        2.0,        // Tier 7 (2 netherite ingots)
        3.0,        // Tier 8 (3 netherite ingots)
        4.5,        // Tier 9 (5 netherite ingots, 1/4 of 2 blocks)
        6.75        // Tier 10 (7 netherite ingots, 1/4 of 3 blocks)
    };

    /** Cumulative block counts for standard iron-only pyramids of Tiers 1..10 (sum of (2k+1)^2). */
    private static final int[] TIER_BLOCK_THRESHOLDS = {
        0,
        9,     // Tier 1 (3x3)
        34,    // Tier 2 (+ 5x5)
        83,    // Tier 3 (+ 7x7)
        164,   // Tier 4 (+ 9x9)
        285,   // Tier 5 (+ 11x11)
        454,   // Tier 6 (+ 13x13)
        679,   // Tier 7 (+ 15x15)
        968,   // Tier 8 (+ 17x17)
        1329,  // Tier 9 (+ 19x19)
        1770   // Tier 10 (+ 21x21)
    };

    private BeaconUpgradeRules() {
    }

    /** Returns the cumulative equivalent block count required to reach {@code tier} (1..10). */
    public static int tierBlockThreshold(int tier) {
        if (tier <= 0) return 0;
        if (tier >= MAX_TIER) return TIER_BLOCK_THRESHOLDS[MAX_TIER];
        return TIER_BLOCK_THRESHOLDS[tier];
    }

    /** Computes the weighted pyramid block score using active config material values. */
    public static int calculatePyramidPowerScore(int iron, int gold, int emerald, int diamond, int netherite, int modded) {
        return calculatePyramidPowerScore(
            iron, gold, emerald, diamond, netherite, modded,
            BeaconConfig.ironTierValue(),
            BeaconConfig.goldTierValue(),
            BeaconConfig.diamondTierValue(),
            BeaconConfig.emeraldTierValue(),
            BeaconConfig.netheriteTierValue(),
            BeaconConfig.moddedTierValue()
        );
    }

    public static int calculatePyramidPowerScore(
        int iron, int gold, int emerald, int diamond, int netherite, int modded,
        int ironVal, int goldVal, int diamondVal, int emeraldVal, int netheriteVal, int moddedVal
    ) {
        long score = (long) Math.max(0, iron) * Math.max(1, ironVal)
            + (long) Math.max(0, gold) * Math.max(1, goldVal)
            + (long) Math.max(0, diamond) * Math.max(1, diamondVal)
            + (long) Math.max(0, emerald) * Math.max(1, emeraldVal)
            + (long) Math.max(0, netherite) * Math.max(1, netheriteVal)
            + (long) Math.max(0, modded) * Math.max(1, moddedVal);
        return (int) Math.min(Integer.MAX_VALUE, score);
    }

    /**
     * Resolves the effective Beacon Level (0..10) from a valid physical pyramid's layer count and
     * block composition. Higher-tier blocks count as multiple blocks toward the iron-only pyramid
     * thresholds (9..1,770), allowing compact high-value pyramids to unlock higher beacon tiers.
     */
    public static int calculateEffectiveLevels(
        int physicalLayers, int iron, int gold, int emerald, int diamond, int netherite, int modded
    ) {
        if (physicalLayers <= 0) {
            return 0;
        }
        int score = calculatePyramidPowerScore(iron, gold, emerald, diamond, netherite, modded);
        return effectiveLevelsForScore(physicalLayers, score);
    }

    public static int effectiveLevelsForScore(int physicalLayers, int powerScore) {
        if (physicalLayers <= 0) {
            return 0;
        }
        int level = Math.clamp(physicalLayers, 1, MAX_TIER);
        for (int tier = MAX_TIER; tier >= 1; tier--) {
            if (powerScore >= TIER_BLOCK_THRESHOLDS[tier]) {
                level = Math.max(level, tier);
                break;
            }
        }
        return Math.clamp(level, 1, MAX_TIER);
    }

    /**
     * Calculates beacon effect radius (in blocks) from the pyramid's block composition plus
     * {@link BeaconConfig#bonusRadiusPerTier()} (default 16 blocks = 1 full chunk) per effective tier.
     */
    public static int calculateRadius(
        int effectiveLevels, int iron, int gold, int emerald, int diamond, int netherite, int modded
    ) {
        return calculateRadius(
            effectiveLevels, iron, gold, emerald, diamond, netherite, modded,
            BeaconConfig.bonusRadiusPerTier()
        );
    }

    public static int calculateRadius(
        int effectiveLevels, int iron, int gold, int emerald, int diamond, int netherite, int modded,
        int bonusRadiusPerTier
    ) {
        int totalBlocks = Math.max(0, iron) + Math.max(0, gold) + Math.max(0, emerald)
            + Math.max(0, diamond) + Math.max(0, netherite) + Math.max(0, modded);
        if (totalBlocks <= 0) {
            return 0;
        }
        double blockSum = Math.max(0, iron) * 0.3
            + Math.max(0, gold) * 1.3
            + Math.max(0, emerald) * 2.3
            + Math.max(0, diamond) * 14.0
            + Math.max(0, netherite) * 50.0
            + Math.max(0, modded) * 1.0;
        int tierBonus = Math.clamp(effectiveLevels, 0, MAX_TIER) * Math.max(0, bonusRadiusPerTier);
        return (int) Math.round(blockSum + BASE_RADIUS) + tierBonus;
    }

    public static List<CurrencyCost> getCostsForTier(int tier) {
        return TIER_COSTS.getOrDefault(tier, List.of());
    }

    /**
     * Computes the difference cost options to upgrade a beacon from {@code paidTier} to {@code targetTier}.
     * Returns an empty list when {@code paidTier >= targetTier} (already covered / free).
     */
    public static List<CurrencyCost> getUpgradeCosts(int paidTier, int targetTier) {
        if (targetTier < 1 || targetTier > MAX_TIER) {
            return List.of();
        }
        int clampedPaid = Math.clamp(paidTier, 0, MAX_TIER);
        if (clampedPaid >= targetTier) {
            return List.of();
        }
        List<CurrencyCost> targetCosts = getCostsForTier(targetTier);
        if (clampedPaid == 0) {
            return targetCosts;
        }
        List<CurrencyCost> paidCosts = getCostsForTier(clampedPaid);
        List<CurrencyCost> result = new ArrayList<>(targetCosts.size() + 1);
        List<CurrencyCost> exactSmallExtras = new ArrayList<>(1);

        double paidVal = TIER_VALUE_NI[clampedPaid];
        double targetVal = TIER_VALUE_NI[targetTier];
        double remainingFraction = targetVal > 0.0 ? Math.clamp(1.0 - (paidVal / targetVal), 0.0, 1.0) : 1.0;

        for (CurrencyCost target : targetCosts) {
            Currency small = target.currency().smallUnit;
            if (small != null) {
                int paidSmall = findCount(paidCosts, small);
                if (paidSmall > 0) {
                    int ratio = target.currency().smallUnitsPerUnit;
                    int diffSmall = Math.max(1, target.count() * ratio - paidSmall);
                    int diffUnits = Math.max(1, (int) Math.ceil(diffSmall / (double) ratio));
                    if (diffSmall <= 64 && diffSmall % ratio != 0) {
                        exactSmallExtras.add(new CurrencyCost(small, diffSmall));
                    }
                    result.add(new CurrencyCost(target.currency(), diffUnits));
                    continue;
                }
            }
            int exactSamePaid = findCount(paidCosts, target.currency());
            if (exactSamePaid > 0 && exactSamePaid < target.count()) {
                int diff = target.count() - exactSamePaid;
                result.add(new CurrencyCost(target.currency(), diff));
                continue;
            }
            int paidFromLarger = findCountFromLargerUnit(paidCosts, target.currency());
            if (paidFromLarger > 0) {
                int diff = Math.max(1, target.count() - paidFromLarger);
                result.add(new CurrencyCost(target.currency(), diff));
                continue;
            }
            int scaled = Math.max(1, (int) Math.round(target.count() * remainingFraction));
            result.add(new CurrencyCost(target.currency(), scaled));
        }

        for (CurrencyCost extra : exactSmallExtras) {
            if (result.size() < 5 && findCount(result, extra.currency()) <= 0) {
                result.add(0, extra);
            }
        }
        return List.copyOf(result);
    }

    public static int getUpgradeCostCount(int paidTier, int targetTier, Currency currency) {
        if (targetTier < 1 || targetTier > MAX_TIER) return -1;
        if (Math.clamp(paidTier, 0, MAX_TIER) >= targetTier) return 0;
        if (currency == null) return -1;
        for (CurrencyCost opt : getUpgradeCosts(paidTier, targetTier)) {
            if (opt.currency() == currency) return opt.count();
        }
        return -1;
    }

    private static int findCount(List<CurrencyCost> options, Currency currency) {
        for (CurrencyCost opt : options) {
            if (opt.currency() == currency) return opt.count();
        }
        return 0;
    }

    private static int findCountFromLargerUnit(List<CurrencyCost> options, Currency smallCurrency) {
        for (CurrencyCost opt : options) {
            if (opt.currency().smallUnit == smallCurrency) {
                return opt.count() * opt.currency().smallUnitsPerUnit;
            }
        }
        return 0;
    }
}
