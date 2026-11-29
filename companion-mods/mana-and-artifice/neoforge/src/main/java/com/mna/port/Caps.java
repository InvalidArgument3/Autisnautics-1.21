package com.mna.port;

import com.mna.port.capabilities.Opt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Capability lookups in the 1.21.1 shape.
 *
 * <p>1.20.1 asked the block entity ({@code be.getCapability(...)}) and got a {@code LazyOptional};
 * 1.21.1 asks the level with a {@code BlockPos} and gets a nullable instance, so these helpers keep the
 * mod's call sites terse while using the documented API.
 */
public final class Caps {

    private Caps() {}

    public static Opt<IItemHandler> itemHandler(BlockEntity be, Direction side) {
        if (be == null) {
            return Opt.empty();
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        return level == null ? Opt.empty() : Opt.of(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side));
    }

    public static Opt<IItemHandler> itemHandler(Level level, BlockPos pos, Direction side) {
        return level == null ? Opt.empty() : Opt.of(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side));
    }

    public static Opt<IFluidHandler> fluidHandler(BlockEntity be, Direction side) {
        if (be == null) {
            return Opt.empty();
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        return level == null ? Opt.empty() : Opt.of(level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side));
    }

    public static Opt<IFluidHandlerItem> fluidHandlerItem(ItemStack stack) {
        return Opt.of(stack.getCapability(Capabilities.FluidHandler.ITEM));
    }
}
