package com.mna.api.items;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

public interface IAreaItem<T extends Item> {
    void setArea(ItemStack var1, AABB var2);

    void setArea(ItemStack var1, BlockPos var2, int var3);

    void setArea(ItemStack var1, BlockPos var2, BlockPos var3);

    void copyAreaFrom(ItemStack var1, ItemStack var2);

    @Nullable
    AABB getBounds(ItemStack var1);

    void adjust(ItemStack var1, Vector3f var2, boolean var3);
}
