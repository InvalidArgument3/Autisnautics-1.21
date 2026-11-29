package com.mna.port;

import java.util.List;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forge's {@code TierSortingRegistry} is gone in NeoForge 1.21.1 (tiers are sorted by data-driven
 * tags). The mod only needs the vanilla order plus the "can this tier harvest this block" test, so
 * this reproduces that over {@link Tiers}.
 */
public final class TierSorting {

    private static final List<Tier> SORTED =
            List.of(Tiers.WOOD, Tiers.STONE, Tiers.IRON, Tiers.DIAMOND, Tiers.NETHERITE);

    private TierSorting() {}

    public static List<Tier> getSortedTiers() {
        return SORTED;
    }

    public static boolean isTierSorted(Tier tier) {
        return SORTED.contains(tier);
    }

    public static boolean isCorrectTierForDrops(Tier tier, BlockState state) {
        return !state.is(tier.getIncorrectBlocksForDrops());
    }
}
