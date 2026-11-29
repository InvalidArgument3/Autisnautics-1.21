package com.mna.items.ritual;


import net.minecraft.world.item.Item;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.items.TieredItem;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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

public class PlayerCharm extends TieredItem {
    private static final String KEY_PLAYER_TARGET_NAME = "player_target_name";
    private static final String KEY_PLAYER_TARGET_UUID = "player_target_uuid";
    private static final String KEY_PLAYER_TARGET_SALT = "player_target_salt";

    public PlayerCharm() {
        super(new Properties().stacksTo(1));
    }

    public boolean SetPlayerTarget(Player entity, ItemStack stack) {
        CompoundTag nbt = Nbt.getOrCreateTag(stack);
        Opt<IPlayerMagic> magic = Opt.of(PlayerMagicProvider.get(entity));
        if (magic.isPresent()) {
            nbt.putString("player_target_uuid", entity.getUUID().toString());
            nbt.putInt("player_target_salt", magic.orElse(null).getTeleportSalt());
            nbt.putString("player_target_name", entity.getGameProfile().getName());
            return true;
        } else {
            return false;
        }
    }

    @Nullable
    public UUID getPlayerUUID(ItemStack stack) {
        CompoundTag nbt = Nbt.getTag(stack);
        return nbt != null && nbt.contains("player_target_uuid") && nbt.contains("player_target_salt")
            ? UUID.fromString(nbt.getString("player_target_uuid"))
            : null;
    }

    @Nullable
    public Player GetPlayerTarget(ItemStack stack, Level world) {
        UUID uuid = this.getPlayerUUID(stack);
        if (uuid == null) {
            return null;
        }

        CompoundTag nbt = Nbt.getTag(stack);
        Player entity = world.getPlayerByUUID(uuid);
        if (entity != null) {
            Opt<IPlayerMagic> magic = Opt.of(PlayerMagicProvider.get(entity));
            if (magic.isPresent() && magic.orElse(null).getTeleportSalt() == nbt.getInt("player_target_salt")) {
                return entity;
            }
        }

        return null;
    }

    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack stack = playerIn.getItemInHand(handIn);
        if (!worldIn.isClientSide) {
            CompoundTag nbt = Nbt.getTag(stack);
            if (nbt == null) {
                nbt = new CompoundTag();
            }

            if (!nbt.contains("player_target_uuid") && !nbt.contains("player_target_salt")) {
                this.SetPlayerTarget(playerIn, stack);
                playerIn.sendSystemMessage(Component.translatable("item.mna.player_charm.attuned_success"));
            } else {
                playerIn.sendSystemMessage(Component.translatable("item.mna.player_charm.attuned_failure"));
            }
        }

        return InteractionResultHolder.success(stack);
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        CompoundTag nbt = Nbt.getTag(stack);
        if (nbt == null) {
            tooltip.add(Component.translatable("item.mna.player_charm.not_attuned"));
        } else {
            String playerName = nbt.getString("player_target_name");
            if (playerName != null) {
                tooltip.add(Component.translatable("item.mna.player_charm.attuned", new Object[]{playerName}));
            }
        }
    }
}
