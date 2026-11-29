package com.mna.items.ritual;


import net.minecraft.world.item.Item;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.items.TieredItem;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import com.mna.port.capabilities.Opt;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;

public class WorldCharm extends TieredItem {
    private static final String KEY_WORLD_TARGET_REGISTRY_NAME = "world_key_type";
    private static final String KEY_WORLD_TARGET_LOCATION = "world_key_value";

    public WorldCharm() {
        super(new Properties().stacksTo(1));
    }

    public boolean SetWorldTarget(Player entity, ItemStack stack) {
        CompoundTag nbt = Nbt.getOrCreateTag(stack);
        Opt<IPlayerMagic> magic = Opt.of(PlayerMagicProvider.get(entity));
        if (magic.isPresent()) {
            nbt.putString("world_key_type", entity.level().dimension().registry().toString());
            nbt.putString("world_key_value", entity.level().dimension().location().toString());
            return true;
        } else {
            return false;
        }
    }

    @Nullable
    public ResourceKey<Level> GetWorldTarget(ItemStack stack) {
        CompoundTag nbt = Nbt.getTag(stack);
        if (nbt != null && nbt.contains("world_key_type") && nbt.contains("world_key_value")) {
            ResourceLocation location = ResourceLocation.parse(nbt.getString("world_key_value"));
            return ResourceKey.create(Registries.DIMENSION, location);
        } else {
            return null;
        }
    }

    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack stack = playerIn.getItemInHand(handIn);
        if (!worldIn.isClientSide) {
            CompoundTag nbt = Nbt.getTag(stack);
            if (nbt == null) {
                nbt = new CompoundTag();
            }

            if (!nbt.contains("world_key_type") && !nbt.contains("world_key_value")) {
                this.SetWorldTarget(playerIn, stack);
                playerIn.sendSystemMessage(Component.translatable("item.mna.world_charm.attuned_success"));
            } else {
                playerIn.sendSystemMessage(Component.translatable("item.mna.world_charm.attuned_failure"));
            }
        }

        return InteractionResultHolder.success(stack);
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        CompoundTag nbt = Nbt.getTag(stack);
        if (nbt != null && nbt.contains("world_key_value")) {
            ResourceLocation worldLocation = ResourceLocation.parse(nbt.getString("world_key_value"));
            tooltip.add(Component.translatable("item.mna.world_charm.attuned", new Object[]{worldLocation.toString()}));
        } else {
            tooltip.add(Component.translatable("item.mna.world_charm.not_attuned"));
        }
    }
}
