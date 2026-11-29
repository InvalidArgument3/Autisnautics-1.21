package com.mna.port;

import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;

/**
 * Helpers for 1.20.1 item-stack shapes that 1.21.1 changed.
 *
 * <p>{@code ItemStack#hurtAndBreak(int, LivingEntity, Consumer<LivingEntity>)} became
 * {@code hurtAndBreak(int, LivingEntity, EquipmentSlot)}, and the {@code (Item, int, CompoundTag)}
 * constructor is gone.
 */
public final class ItemHelper {

    private ItemHelper() {}

    /** 1.20.1 durability damage, including the "item broke" callback. */
    public static void hurtAndBreak(ItemStack stack, int amount, LivingEntity entity, Consumer<LivingEntity> onBroken) {
        boolean wasEmpty = stack.isEmpty();
        stack.hurtAndBreak(amount, entity, entity.getEquipmentSlotForItem(stack));
        if (!wasEmpty && stack.isEmpty() && onBroken != null) {
            onBroken.accept(entity);
        }
    }

    /** 1.20.1 {@code new ItemStack(item, count, tag)}. */
    public static ItemStack stack(Item item, int count, CompoundTag tag) {
        ItemStack stack = new ItemStack(item, count);
        if (tag != null) {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return stack;
    }

    /** 1.21.1 saves an item stack with a registry provider; this keeps the old (stack, tag) shape. */
    public static void save(ItemStack stack, net.minecraft.nbt.CompoundTag tag) {
        if (stack.isEmpty()) {
            return;
        }
        tag.put("Item", stack.saveOptional(net.minecraft.core.RegistryAccess.EMPTY));
    }
}
