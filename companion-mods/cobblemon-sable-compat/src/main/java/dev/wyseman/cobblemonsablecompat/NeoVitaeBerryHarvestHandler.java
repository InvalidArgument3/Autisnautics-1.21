package dev.wyseman.cobblemonsablecompat;

import com.breakinblocks.neovitae.ritual.harvest.HarvestRegistry;
import com.breakinblocks.neovitae.ritual.harvest.IHarvestHandler;
import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Registers Cobblemon berry blocks with Neo Vitae's Harvest Ritual (#436).
 */
public final class NeoVitaeBerryHarvestHandler implements IHarvestHandler {

    public static void register() {
        HarvestRegistry.registerHandler(new NeoVitaeBerryHarvestHandler());
    }

    @Override
    public boolean test(Level world, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof BerryBlock
                && state.getValue(BerryBlock.Companion.getAGE()) >= BerryBlock.FRUIT_AGE;
    }

    @Override
    public boolean harvest(Level world, BlockPos pos, BlockState state, List<ItemStack> drops, UUID ownerUUID) {
        if (!test(world, pos, state)) {
            return false;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof BerryBlockEntity berryBe)) {
            return false;
        }
        Collection<ItemStack> harvested = berryBe.harvest(world, state, pos);
        if (harvested.isEmpty()) {
            return false;
        }
        for (ItemStack stack : harvested) {
            if (!stack.isEmpty()) {
                drops.add(stack);
            }
        }
        return true;
    }
}
