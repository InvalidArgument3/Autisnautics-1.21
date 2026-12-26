package com.murllo.beacon;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class BeaconRules {
    public static final int MAX_PYRAMID_LEVELS = 10;
    public static final int MAX_PYRAMID_BLOCKS = 1770;
    public static final int MIN_RADIUS = 9;
    public static final double BASE_RADIUS = 10.0;
    public static final double MIN_DURATION_SECONDS = 15.0;
    public static final double DURATION_K = 2.0;
    public static final int BLOCK_NONE = 0;
    public static final int BLOCK_IRON = 1;
    public static final int BLOCK_GOLD = 2;
    public static final int BLOCK_EMERALD = 3;
    public static final int BLOCK_DIAMOND = 4;
    public static final int BLOCK_NETHERITE = 5;
    public static final int BLOCK_MODDED = 6;

    public static final List<EffectSpec> EFFECTS = List.of(
        new EffectSpec(MobEffects.JUMP, new int[]{1, 3, 5, 6, 8}),
        new EffectSpec(MobEffects.DAMAGE_BOOST, new int[]{1, 2, 4, 6, 9, 10}),
        new EffectSpec(MobEffects.MOVEMENT_SPEED, new int[]{2, 3, 4, 6}),
        new EffectSpec(MobEffects.LUCK, new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10}),
        new EffectSpec(MobEffects.REGENERATION, new int[]{3, 5, 6, 7, 9}),
        new EffectSpec(MobEffects.DIG_SPEED, new int[]{3, 4, 5, 6, 7, 8, 9, 10}),
        new EffectSpec(MobEffects.DAMAGE_RESISTANCE, new int[]{4, 6, 7, 10}),
        new EffectSpec(MobEffects.NIGHT_VISION, new int[]{9}),
        new EffectSpec(MobEffects.SATURATION, new int[]{10}),
        new EffectSpec(BeaconMobEffects.REACH, new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    );

    private BeaconRules() {
    }

    public static int getBlockId(BlockState state) {
        if (state.is(Blocks.IRON_BLOCK)) return BLOCK_IRON;
        if (state.is(Blocks.GOLD_BLOCK)) return BLOCK_GOLD;
        if (state.is(Blocks.EMERALD_BLOCK)) return BLOCK_EMERALD;
        if (state.is(Blocks.DIAMOND_BLOCK)) return BLOCK_DIAMOND;
        if (state.is(Blocks.NETHERITE_BLOCK)) return BLOCK_NETHERITE;
        if (state.is(BlockTags.BEACON_BASE_BLOCKS)) return BLOCK_MODDED;
        return BLOCK_NONE;
    }

    public static boolean hasModdedBaseBlocks() {
        for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(BlockTags.BEACON_BASE_BLOCKS)) {
            Block block = holder.value();
            if (block == Blocks.IRON_BLOCK || block == Blocks.GOLD_BLOCK || block == Blocks.EMERALD_BLOCK
                || block == Blocks.DIAMOND_BLOCK || block == Blocks.NETHERITE_BLOCK) {
                continue;
            }
            return true;
        }
        return false;
    }

    public static double getBlockWeight(int id) {
        return switch (id) {
            case BLOCK_IRON -> 0.3;
            case BLOCK_GOLD -> 1.3;
            case BLOCK_EMERALD -> 2.3;
            case BLOCK_DIAMOND -> 14.0;
            case BLOCK_NETHERITE -> 50.0;
            case BLOCK_MODDED -> 1.0;
            default -> 0.0;
        };
    }

    public static int calculateRadius(int iron, int gold, int emerald, int diamond, int netherite) {
        return calculateRadius(0, iron, gold, emerald, diamond, netherite, 0);
    }

    public static int calculateRadius(int iron, int gold, int emerald, int diamond, int netherite, int modded) {
        return calculateRadius(0, iron, gold, emerald, diamond, netherite, modded);
    }

    public static int calculateRadius(
        int effectiveLevels, int iron, int gold, int emerald, int diamond, int netherite, int modded
    ) {
        return BeaconUpgradeRules.calculateRadius(
            effectiveLevels, iron, gold, emerald, diamond, netherite, modded
        );
    }

    public static int calculateRadiusFromBlocks(int effectiveLevels, int[] snapshotBlocks) {
        if (effectiveLevels <= 0 || snapshotBlocks == null || snapshotBlocks.length == 0) {
            return 0;
        }
        int iron = 0, gold = 0, emerald = 0, diamond = 0, netherite = 0, modded = 0;
        for (int id : snapshotBlocks) {
            switch (id) {
                case BLOCK_IRON -> iron++;
                case BLOCK_GOLD -> gold++;
                case BLOCK_EMERALD -> emerald++;
                case BLOCK_DIAMOND -> diamond++;
                case BLOCK_NETHERITE -> netherite++;
                case BLOCK_MODDED -> modded++;
                default -> {}
            }
        }
        return calculateRadius(effectiveLevels, iron, gold, emerald, diamond, netherite, modded);
    }

    public static int calculateEffectiveLevels(
        int physicalLayers, int iron, int gold, int emerald, int diamond, int netherite, int modded
    ) {
        return BeaconUpgradeRules.calculateEffectiveLevels(
            physicalLayers, iron, gold, emerald, diamond, netherite, modded
        );
    }

    public static int calculateEffectiveLevelsFromBlocks(int physicalLayers, int[] snapshotBlocks) {
        if (physicalLayers <= 0 || snapshotBlocks == null || snapshotBlocks.length == 0) {
            return Math.clamp(physicalLayers, 0, MAX_PYRAMID_LEVELS);
        }
        int iron = 0, gold = 0, emerald = 0, diamond = 0, netherite = 0, modded = 0;
        for (int id : snapshotBlocks) {
            switch (id) {
                case BLOCK_IRON -> iron++;
                case BLOCK_GOLD -> gold++;
                case BLOCK_EMERALD -> emerald++;
                case BLOCK_DIAMOND -> diamond++;
                case BLOCK_NETHERITE -> netherite++;
                case BLOCK_MODDED -> modded++;
                default -> {}
            }
        }
        return calculateEffectiveLevels(physicalLayers, iron, gold, emerald, diamond, netherite, modded);
    }

    public static double durationSeconds(int radius) {
        double effective = Math.max(radius, MIN_RADIUS);
        return MIN_DURATION_SECONDS + DURATION_K * (Math.log(effective / MIN_RADIUS) / Math.log(2.0));
    }

    public static int durationTicks(int radius) {
        return (int) Math.floor(20.0 * durationSeconds(radius));
    }

    public static boolean sameEffect(@Nullable Holder<MobEffect> a, @Nullable Holder<MobEffect> b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        return a.is(b);
    }

    @Nullable
    public static EffectSpec findEffectSpec(@Nullable Holder<MobEffect> effect) {
        if (effect == null) return null;
        for (EffectSpec spec : EFFECTS) {
            if (sameEffect(spec.effect(), effect)) return spec;
        }
        return null;
    }

    /** Returns the stable index ({@code 0..9}) in {@link #EFFECTS}, or {@code -1} if unrecognized. */
    public static int getEffectIndex(@Nullable Holder<MobEffect> effect) {
        if (effect == null) return -1;
        for (int i = 0; i < EFFECTS.size(); i++) {
            if (sameEffect(EFFECTS.get(i).effect(), effect)) {
                return i;
            }
        }
        return -1;
    }

    public static int getRequiredTier(@Nullable Holder<MobEffect> effect, int amplifier) {
        EffectSpec spec = findEffectSpec(effect);
        return spec == null ? Integer.MAX_VALUE : spec.requiredLevelFor(amplifier);
    }

    public static boolean isEffectValid(@Nullable Holder<MobEffect> effect, int amplifier, int pyramidLevels) {
        int required = getRequiredTier(effect, amplifier);
        return required >= 1 && required <= pyramidLevels;
    }

    public static List<CostOption> getCostsForTier(int tier) {
        return getUpgradeCosts(0, tier);
    }

    /**
     * Returns the upgrade cost options to raise a beacon from {@code paidTier} to {@code targetTier}.
     * Delegates to {@link BeaconUpgradeRules#getUpgradeCosts(int, int)} so upgrading only pays the difference.
     */
    public static List<CostOption> getUpgradeCosts(int paidTier, int targetTier) {
        List<BeaconUpgradeRules.CurrencyCost> raw = BeaconUpgradeRules.getUpgradeCosts(paidTier, targetTier);
        if (raw.isEmpty()) {
            return List.of();
        }
        List<CostOption> out = new ArrayList<>(raw.size());
        for (BeaconUpgradeRules.CurrencyCost c : raw) {
            out.add(new CostOption(itemForCurrency(c.currency()), c.count()));
        }
        return List.copyOf(out);
    }

    /**
     * Returns the required item count from {@code stack} to activate {@code targetTier} given an
     * already-paid {@code paidTier}. Returns {@code 0} when already paid (free), a positive count
     * when {@code stack} matches a valid upgrade currency, or {@code -1} when {@code stack} is not
     * an accepted currency for this upgrade.
     */
    public static int getUpgradePaymentCount(int paidTier, int targetTier, ItemStack stack) {
        if (targetTier < 1 || targetTier > MAX_PYRAMID_LEVELS) return -1;
        if (Math.clamp(paidTier, 0, MAX_PYRAMID_LEVELS) >= targetTier) return 0;
        if (stack.isEmpty()) return -1;
        for (CostOption option : getUpgradeCosts(paidTier, targetTier)) {
            if (stack.is(option.item())) return option.count();
        }
        return -1;
    }

    public static boolean hasValidUpgradePayment(int paidTier, int targetTier, ItemStack stack) {
        int required = getUpgradePaymentCount(paidTier, targetTier, stack);
        return required == 0 || (required > 0 && stack.getCount() >= required);
    }

    private static Item itemForCurrency(BeaconUpgradeRules.Currency currency) {
        return switch (currency) {
            case IRON_INGOT -> Items.IRON_INGOT;
            case IRON_BLOCK -> Items.IRON_BLOCK;
            case GOLD_INGOT -> Items.GOLD_INGOT;
            case GOLD_BLOCK -> Items.GOLD_BLOCK;
            case EMERALD -> Items.EMERALD;
            case EMERALD_BLOCK -> Items.EMERALD_BLOCK;
            case DIAMOND -> Items.DIAMOND;
            case DIAMOND_BLOCK -> Items.DIAMOND_BLOCK;
            case NETHERITE_SCRAP -> Items.NETHERITE_SCRAP;
            case NETHERITE_INGOT -> Items.NETHERITE_INGOT;
            case NETHERITE_BLOCK -> Items.NETHERITE_BLOCK;
        };
    }

    public static int getRequiredPaymentCount(int tier, ItemStack stack) {
        return getUpgradePaymentCount(0, tier, stack);
    }

    public static boolean hasValidPayment(int tier, ItemStack stack) {
        return hasValidUpgradePayment(0, tier, stack);
    }

    public static boolean isAnyPaymentCurrency(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (BeaconUpgradeRules.Currency currency : BeaconUpgradeRules.Currency.values()) {
            if (stack.is(itemForCurrency(currency))) {
                return true;
            }
        }
        return false;
    }

    public record EffectSpec(Holder<MobEffect> effect, int[] unlockPyramidLevels) {
        public int maxAmplifier() {
            return this.unlockPyramidLevels.length - 1;
        }

        public int requiredLevelFor(int amplifier) {
            if (amplifier < 0 || amplifier >= this.unlockPyramidLevels.length) return Integer.MAX_VALUE;
            return this.unlockPyramidLevels[amplifier];
        }

        public int minUnlockLevel() {
            return this.unlockPyramidLevels[0];
        }
    }

    public record CostOption(Item item, int count) {
    }
}
