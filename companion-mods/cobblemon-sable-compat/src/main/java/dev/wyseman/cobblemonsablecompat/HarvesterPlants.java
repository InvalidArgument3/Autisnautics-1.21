package dev.wyseman.cobblemonsablecompat;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.tags.CobblemonBlockTags;
import com.cobblemon.mod.common.block.ApricornBlock;
import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.HeartyGrainsBlock;
import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import com.simibubi.create.AllTags;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.function.Consumer;

/**
 * Cobblemon plants that Create's harvester cannot handle by itself, because they are picked and
 * regrow from a middle age, turn into another block when ripe, or have a collision box (#439, #503).
 */
public final class HarvesterPlants {
    private HarvesterPlants() {
    }

    /**
     * Stops contraptions from picking up apricorns when they assemble. Create treats every block
     * with a collision box as part of the structure in front of it.
     */
    public static void registerMovementChecks() {
        BlockMovementChecks.registerMovementNecessaryCheck((state, level, pos) ->
                state.getBlock() instanceof ApricornBlock
                        ? BlockMovementChecks.CheckResult.FAIL
                        : BlockMovementChecks.CheckResult.PASS);
    }

    public static boolean isRipeApricorn(BlockState state) {
        return state.getBlock() instanceof ApricornBlock
                && state.getValue(ApricornBlock.Companion.getAGE()) == ApricornBlock.MAX_AGE;
    }

    /** @return true if the plant was handled here and Create must not break it */
    public static boolean visit(ServerLevel level, BlockPos pos, Consumer<ItemStack> collector) {
        BlockState state = level.getBlockState(pos);
        if (AllTags.AllBlockTags.NON_HARVESTABLE.matches(state)) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof BerryBlock) {
            return visitBerry(level, pos, state, collector);
        }
        if (block instanceof ApricornBlock) {
            if (isRipeApricorn(state)) {
                pickApricorn(level, pos, state, collector);
            }
            return true;
        }
        if (block instanceof HeartyGrainsBlock) {
            reapHeartyGrains(level, pos, state, collector);
            return true;
        }
        Block seed = terrainSeedOf(block);
        if (seed != null) {
            return replantTerrainPlant(level, pos, state, seed, collector);
        }
        // Create shears all leaves, and apricorns fall off without the leaves they hang on.
        return state.is(CobblemonBlockTags.APRICORN_LEAVES);
    }

    private static boolean visitBerry(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemStack> collector) {
        if (state.getValue(BerryBlock.Companion.getAGE()) < BerryBlock.FRUIT_AGE) {
            return true;
        }
        if (!(level.getBlockEntity(pos) instanceof BerryBlockEntity berry)) {
            return false;
        }
        berry.harvest(level, state, pos).forEach(collector);
        return true;
    }

    private static void pickApricorn(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemStack> collector) {
        var drops = Block.getDrops(state, level, pos, null);
        level.setBlock(pos, state.setValue(ApricornBlock.Companion.getAGE(), 0), Block.UPDATE_CLIENTS);
        level.playSound(null, pos, CobblemonSounds.APRICORN_HARVEST, SoundSource.BLOCKS, 1.0F, 1.0F);
        drops.forEach(collector);
    }

    /** Terrain seeds turn into a different block when they ripen, so Create sees a flower and does not replant it. */
    private static Block terrainSeedOf(Block plant) {
        if (plant == CobblemonBlocks.VOLTACONIA) return CobblemonBlocks.ELECTRIC_SEED;
        if (plant == CobblemonBlocks.VERDROOT) return CobblemonBlocks.GRASSY_SEED;
        if (plant == CobblemonBlocks.LUCIBELL) return CobblemonBlocks.PSYCHIC_SEED;
        if (plant == CobblemonBlocks.MISTLEAF) return CobblemonBlocks.MISTY_SEED;
        return null;
    }

    private static boolean replantTerrainPlant(ServerLevel level, BlockPos pos, BlockState state, Block seed, Consumer<ItemStack> collector) {
        BlockPos lowerPos = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        BlockPos upperPos = lowerPos.above();
        BlockState lower = level.getBlockState(lowerPos);
        if (!AllConfigs.server().kinetics.harvesterReplants.get()
                || !lower.is(state.getBlock()) || !level.getBlockState(upperPos).is(state.getBlock())
                || !seed.defaultBlockState().canSurvive(level, lowerPos)) {
            return false;
        }
        var drops = Block.getDrops(lower, level, lowerPos, null);
        ItemStack planted = drops.stream().filter(stack -> stack.is(seed.asItem())).findFirst().orElse(ItemStack.EMPTY);
        if (planted.isEmpty()) {
            return false;
        }
        planted.shrink(1);
        level.setBlock(upperPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(lowerPos, seed.defaultBlockState(), Block.UPDATE_ALL);
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, lowerPos, Block.getId(lower));
        drops.forEach(collector);
        return true;
    }

    /** Takes the ripe top half and leaves the bottom half at the age Cobblemon regrows it from. */
    private static void reapHeartyGrains(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemStack> collector) {
        var half = HeartyGrainsBlock.Companion.getHALF();
        var age = HeartyGrainsBlock.Companion.getAGE();
        BlockPos upperPos = state.getValue(half) == DoubleBlockHalf.UPPER ? pos : pos.above();
        BlockState upper = level.getBlockState(upperPos);
        BlockPos lowerPos = upperPos.below();
        BlockState lower = level.getBlockState(lowerPos);
        if (!(upper.getBlock() instanceof HeartyGrainsBlock) || upper.getValue(half) != DoubleBlockHalf.UPPER
                || upper.getValue(age) < HeartyGrainsBlock.MATURE_AGE
                || !(lower.getBlock() instanceof HeartyGrainsBlock) || lower.getValue(half) != DoubleBlockHalf.LOWER) {
            return;
        }
        var drops = Block.getDrops(upper, level, upperPos, null);
        level.setBlock(lowerPos, lower.setValue(age, HeartyGrainsBlock.AGE_AFTER_HARVEST), Block.UPDATE_CLIENTS);
        level.setBlock(upperPos, upper.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, upperPos, Block.getId(upper));
        drops.forEach(collector);
    }
}
