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

    public enum Currency {
        IRON_INGOT(null),
        IRON_BLOCK(IRON_INGOT),
        GOLD_INGOT(null),
        GOLD_BLOCK(GOLD_INGOT),
        EMERALD(null),
        EMERALD_BLOCK(EMERALD),
        DIAMOND(null),
        DIAMOND_BLOCK(DIAMOND),
        NETHERITE_INGOT(null),
        NETHERITE_BLOCK(NETHERITE_INGOT);

        @Nullable
        public final Currency smallUnit;

        Currency(@Nullable Currency smallUnit) {
            this.smallUnit = smallUnit;
        }
    }

    public record CurrencyCost(Currency currency, int count) {
    }

    private static final Map<Integer, List<CurrencyCost>> TIER_COSTS = Map.ofEntries(
        Map.entry(1, List.of(
            new CurrencyCost(Currency.IRON_INGOT, 48),
            new CurrencyCost(Currency.GOLD_INGOT, 32),
            new CurrencyCost(Currency.EMERALD, 24),
            new CurrencyCost(Currency.DIAMOND, 4)
        )),
        Map.entry(2, List.of(
            new CurrencyCost(Currency.IRON_BLOCK, 32),
            new CurrencyCost(Currency.GOLD_BLOCK, 16),
            new CurrencyCost(Currency.EMERALD, 64),
            new CurrencyCost(Currency.DIAMOND, 12)
        )),
        Map.entry(3, List.of(
            new CurrencyCost(Currency.IRON_BLOCK, 64),
            new CurrencyCost(Currency.GOLD_BLOCK, 24),
            new CurrencyCost(Currency.EMERALD_BLOCK, 12),
            new CurrencyCost(Currency.DIAMOND, 24),
            new CurrencyCost(Currency.NETHERITE_INGOT, 1)
        )),
        Map.entry(4, List.of(
            new CurrencyCost(Currency.GOLD_BLOCK, 64),
            new CurrencyCost(Currency.EMERALD_BLOCK, 32),
            new CurrencyCost(Currency.DIAMOND, 48),
            new CurrencyCost(Currency.NETHERITE_INGOT, 2)
        )),
        Map.entry(5, List.of(
            new CurrencyCost(Currency.EMERALD_BLOCK, 64),
            new CurrencyCost(Currency.DIAMOND_BLOCK, 12),
            new CurrencyCost(Currency.NETHERITE_INGOT, 4)
        )),
        Map.entry(6, List.of(
            new CurrencyCost(Currency.DIAMOND_BLOCK, 24),
            new CurrencyCost(Currency.NETHERITE_INGOT, 6)
        )),
        Map.entry(7, List.of(
            new CurrencyCost(Currency.DIAMOND_BLOCK, 48),
            new CurrencyCost(Currency.NETHERITE_INGOT, 8)
        )),
        Map.entry(8, List.of(
            new CurrencyCost(Currency.DIAMOND_BLOCK, 64),
            new CurrencyCost(Currency.NETHERITE_INGOT, 12)
        )),
        Map.entry(9, List.of(
            new CurrencyCost(Currency.NETHERITE_BLOCK, 2)
        )),
        Map.entry(10, List.of(
            new CurrencyCost(Currency.NETHERITE_BLOCK, 3)
        ))
    );

    private static final double[] TIER_VALUE_NI = {
        0.0,
        1.0 / 6.0, // Tier 1
        0.5,       // Tier 2
        1.0,       // Tier 3
        2.0,       // Tier 4
        4.0,       // Tier 5
        6.0,       // Tier 6
        8.0,       // Tier 7
        12.0,      // Tier 8
        18.0,      // Tier 9 (2 netherite blocks)
        27.0       // Tier 10 (3 netherite blocks)
    };

    private BeaconUpgradeRules() {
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
            int exactSamePaid = findCount(paidCosts, target.currency());
            if (exactSamePaid > 0) {
                int diff = Math.max(1, target.count() - exactSamePaid);
                result.add(new CurrencyCost(target.currency(), diff));
                continue;
            }
            Currency small = target.currency().smallUnit;
            if (small != null) {
                int paidSmall = findCount(paidCosts, small);
                if (paidSmall > 0) {
                    int diffSmall = Math.max(1, target.count() * 9 - paidSmall);
                    int diffBlocks = Math.max(1, (int) Math.ceil(diffSmall / 9.0));
                    if (diffSmall <= 64 && diffSmall % 9 != 0) {
                        exactSmallExtras.add(new CurrencyCost(small, diffSmall));
                    }
                    result.add(new CurrencyCost(target.currency(), diffBlocks));
                    continue;
                }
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
}
