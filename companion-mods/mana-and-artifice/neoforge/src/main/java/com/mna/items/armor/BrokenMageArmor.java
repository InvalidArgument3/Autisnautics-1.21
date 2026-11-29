package com.mna.items.armor;

import com.mna.api.items.ITieredItem;
import com.mna.items.ItemInit;
import com.mna.items.base.INoCreativeTab;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.Nbt;

public class BrokenMageArmor extends ArmorItem implements ITieredItem<BrokenMageArmor>, INoCreativeTab {
    private static final String NBT_RESTORE = "previous_item";
    private static final String NBT_OTHER_ID = "previous_item_id";
    private int _tier = -1;

    public BrokenMageArmor(Type slot) {
        super(MAArmorMaterial.BROKEN, slot, new Properties().stacksTo(1).setNoRepair());
    }

    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<net.minecraft.world.item.Item> onBroken) {
        return 0;
    }

    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        tooltip.add(Component.translatable("item.mna.broken_repair_prompt").withStyle(ChatFormatting.AQUA));
    }

    public static BrokenMageArmor getBySlot(EquipmentSlot slot) {
        if (slot == null) {
            return null;
        }

        switch (slot) {
            case CHEST:
                return ItemInit.BROKEN_ROBES.get();
            case FEET:
                return ItemInit.BROKEN_BOOTS.get();
            case HEAD:
                return ItemInit.BROKEN_HOOD.get();
            case LEGS:
                return ItemInit.BROKEN_LEGGINGS.get();
            case MAINHAND:
            case OFFHAND:
            default:
                return null;
        }
    }

    public ItemStack convertFrom(ItemStack other) {
        if (other.getItem() instanceof ArmorItem && ((ArmorItem)other.getItem()).getType() == this.getType()) {
            ItemStack outputStack = new ItemStack(this);
            if (other.has(net.minecraft.core.component.DataComponents.DYED_COLOR)) {
                outputStack.set(net.minecraft.core.component.DataComponents.DYED_COLOR, other.get(net.minecraft.core.component.DataComponents.DYED_COLOR));
            }

            CompoundTag tag = Nbt.getOrCreateTag(outputStack);
            if (Nbt.hasTag(other)) {
                tag.put("previous_item", Nbt.getTag(other));
            }

            tag.putString("previous_item_id", BuiltInRegistries.ITEM.getKey(other.getItem()).toString());
            return outputStack;
        } else {
            return ItemStack.EMPTY;
        }
    }

    public ItemStack restore(ItemStack me) {
        CompoundTag tag = Nbt.getTag(me);
        if (tag == null) {
            return ItemStack.EMPTY;
        }

        ResourceLocation restore = ResourceLocation.parse(tag.getString("previous_item_id"));
        Item item = BuiltInRegistries.ITEM.get(restore);
        if (item == null) {
            return ItemStack.EMPTY;
        }

        ItemStack outputStack = new ItemStack(item);
        if (tag.contains("previous_item")) {
            Nbt.setTag(outputStack, (CompoundTag)tag.get("previous_item"));
        }

        return outputStack;
    }

    public static boolean hasRestore(ItemStack stack) {
        if (stack.getItem() instanceof BrokenMageArmor
            && Nbt.hasTag(stack)
            && Nbt.getTag(stack).contains("previous_item")
            && Nbt.getTag(stack).contains("previous_item_id")) {
            ResourceLocation restore = ResourceLocation.parse(Nbt.getTag(stack).getString("previous_item_id"));
            Item item = BuiltInRegistries.ITEM.get(restore);
            if (item == null) {
                return false;
            }
        }

        return true;
    }

    @Override
    public void setCachedTier(int tier) {
        this._tier = tier;
    }

    @Override
    public int getCachedTier() {
        return this._tier;
    }
}
