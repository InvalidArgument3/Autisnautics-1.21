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

import java.util.List;
import java.util.Map;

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
        new EffectSpec(MobEffects.SATURATION, new int[]{10})
    );

    private static final Map<Integer, List<CostOption>> TIER_COSTS = Map.ofEntries(
        Map.entry(1, List.of(new CostOption(Items.IRON_INGOT, 48), new CostOption(Items.GOLD_INGOT, 32), new CostOption(Items.EMERALD, 24), new CostOption(Items.DIAMOND, 4))),
        Map.entry(2, List.of(new CostOption(Items.IRON_BLOCK, 32), new CostOption(Items.GOLD_BLOCK, 16), new CostOption(Items.EMERALD, 64), new CostOption(Items.DIAMOND, 12))),
        Map.entry(3, List.of(new CostOption(Items.IRON_BLOCK, 64), new CostOption(Items.GOLD_BLOCK, 24), new CostOption(Items.EMERALD_BLOCK, 12), new CostOption(Items.DIAMOND, 24), new CostOption(Items.NETHERITE_INGOT, 1))),
        Map.entry(4, List.of(new CostOption(Items.GOLD_BLOCK, 64), new CostOption(Items.EMERALD_BLOCK, 32), new CostOption(Items.DIAMOND, 48), new CostOption(Items.NETHERITE_INGOT, 2))),
        Map.entry(5, List.of(new CostOption(Items.EMERALD_BLOCK, 64), new CostOption(Items.DIAMOND_BLOCK, 12), new CostOption(Items.NETHERITE_INGOT, 4))),
        Map.entry(6, List.of(new CostOption(Items.DIAMOND_BLOCK, 24), new CostOption(Items.NETHERITE_INGOT, 6))),
        Map.entry(7, List.of(new CostOption(Items.DIAMOND_BLOCK, 48), new CostOption(Items.NETHERITE_INGOT, 8))),
        Map.entry(8, List.of(new CostOption(Items.DIAMOND_BLOCK, 64), new CostOption(Items.NETHERITE_INGOT, 12))),
        Map.entry(9, List.of(new CostOption(Items.NETHERITE_BLOCK, 2))),
        Map.entry(10, List.of(new CostOption(Items.NETHERITE_BLOCK, 3)))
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
        return calculateRadius(iron, gold, emerald, diamond, netherite, 0);
    }

    public static int calculateRadius(int iron, int gold, int emerald, int diamond, int netherite, int modded) {
        int totalBlocks = iron + gold + emerald + diamond + netherite + modded;
        if (totalBlocks <= 0) return 0;
        double sum = iron * getBlockWeight(BLOCK_IRON)
            + gold * getBlockWeight(BLOCK_GOLD)
            + emerald * getBlockWeight(BLOCK_EMERALD)
            + diamond * getBlockWeight(BLOCK_DIAMOND)
            + netherite * getBlockWeight(BLOCK_NETHERITE)
            + modded * getBlockWeight(BLOCK_MODDED);
        return (int) Math.round(sum + BASE_RADIUS);
    }

    public static double durationSeconds(int radius) {
        double effective = Math.max(radius, MIN_RADIUS);
        return MIN_DURATION_SECONDS + DURATION_K * (Math.log(effective / MIN_RADIUS) / Math.log(2.0));
    }

    public static int durationTicks(int radius) {
        return (int) Math.floor(20.0 * durationSeconds(radius));
    }

    @Nullable
    public static EffectSpec findEffectSpec(@Nullable Holder<MobEffect> effect) {
        if (effect == null) return null;
        for (EffectSpec spec : EFFECTS) {
            if (spec.effect().equals(effect)) return spec;
        }
        return null;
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
        return TIER_COSTS.getOrDefault(tier, List.of());
    }

    public static int getRequiredPaymentCount(int tier, ItemStack stack) {
        if (stack.isEmpty()) return -1;
        for (CostOption option : getCostsForTier(tier)) {
            if (stack.is(option.item())) return option.count();
        }
        return -1;
    }

    public static boolean hasValidPayment(int tier, ItemStack stack) {
        int required = getRequiredPaymentCount(tier, stack);
        return required > 0 && stack.getCount() >= required;
    }

    public static boolean isAnyPaymentCurrency(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (List<CostOption> options : TIER_COSTS.values()) {
            for (CostOption option : options) {
                if (stack.is(option.item())) return true;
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
