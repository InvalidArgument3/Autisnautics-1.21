package com.mna.api.entities.construct.ai.parameter;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public class ConstructTaskItemStackParameter extends ConstructAITaskParameter {
    private ItemStack stack = ItemStack.EMPTY;

    public ConstructTaskItemStackParameter(String id) {
        super(id, ConstructParameterTypes.ITEMSTACK);
    }

    @Nullable
    public ItemStack getStack() {
        return this.stack;
    }

    public void setStack(ItemStack stack) {
        this.stack = stack.copy();
    }

    @Override
    public void loadData(CompoundTag nbt) {
        super.loadData(nbt);
        this.stack = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, nbt);
    }

    @Override
    public CompoundTag saveData() {
        CompoundTag tag = super.saveData();
        com.mna.port.ItemHelper.save(this.stack, tag);
        return tag;
    }
}
