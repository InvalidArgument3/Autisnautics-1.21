package com.mna.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

public class ConstructCommandInventory extends SimpleContainer {
    public ConstructCommandInventory(int size) {
        super(size);
    }

    public void fromTag(ListTag list) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag nbt = (CompoundTag)list.get(i);
            if (nbt.contains("item") && nbt.contains("index")) {
                ItemStack itemstack = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, nbt.getCompound("item"));
                int index = nbt.getInt("index");
                this.setItem(index, itemstack);
            }
        }
    }

    public ListTag createTag() {
        ListTag listtag = new ListTag();

        for (int i = 0; i < this.getContainerSize(); i++) {
            ItemStack itemstack = this.getItem(i);
            if (!itemstack.isEmpty()) {
                CompoundTag item = (CompoundTag) itemstack.saveOptional(net.minecraft.core.RegistryAccess.EMPTY);
                CompoundTag tag = new CompoundTag();
                tag.put("item", item);
                tag.putInt("index", i);
                listtag.add(tag);
            }
        }

        return listtag;
    }
}
