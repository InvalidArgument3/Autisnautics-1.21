package com.mna.items.artifice;

import com.mna.port.FluidItemProvider;
import com.mna.api.items.IRelic;
import com.mna.blocks.artifice.FluidJugBlock;
import com.mna.items.base.InfiniteFluidCapabilityHandler;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.fluids.FluidStack;

public class InfiniteFluidJug extends FluidJug implements FluidItemProvider, IRelic {
    final Fluid contained;
    final FluidStack containedStack;
    final boolean relic;

    public InfiniteFluidJug(FluidJugBlock forBlock, Fluid contained, boolean relic) {
        super(forBlock);
        this.contained = contained;
        this.containedStack = new FluidStack(contained, Integer.MAX_VALUE);
        this.relic = relic;
    }

    @Override
    public net.neoforged.neoforge.fluids.capability.IFluidHandlerItem getFluidHandler(ItemStack stack) {
        return new InfiniteFluidCapabilityHandler(this.contained, stack);
    }

    @Override
    public FluidStack getFluidTagData(ItemStack stack) {
        return this.containedStack;
    }

    @Override
    public Component getHoverAddition(ItemStack stack, Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        return this.relic ? IRelic.super.getHoverAddition(stack, worldIn, tooltip, flagIn) : null;
    }

    public boolean hasCraftingRemainingItem() {
        return true;
    }

    public ItemStack getCraftingRemainingItem(ItemStack itemStack) {
        return new ItemStack(this);
    }

    public int getBurnTime(ItemStack itemStack, @org.jetbrains.annotations.Nullable RecipeType<?> recipeType) {
        FluidStack flStack = this.getFluidTagData(itemStack);
        ItemStack bucket = flStack.getFluid().getFluidType().getBucket(flStack);
        return bucket.getBurnTime(recipeType);
    }
}
