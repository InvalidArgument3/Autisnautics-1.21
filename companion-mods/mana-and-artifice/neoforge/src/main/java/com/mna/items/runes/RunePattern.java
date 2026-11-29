package com.mna.items.runes;


import net.minecraft.world.item.Item;
import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.items.TieredItem;
import com.mna.entities.utility.ThrownRunescribingPattern;
import com.mna.items.ItemInit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import com.mna.port.Nbt;

public class RunePattern extends TieredItem {
    private static final String NBT_KEY_HMUTEX = "hmutex";
    private static final String NBT_KEY_VMUTEX = "vmutex";
    private static final String NBT_KEY_USES = "uses";
    private static final int max_uses = 4;

    public RunePattern() {
        super(new Properties());
    }

    public RunePattern(Properties properties) {
        super(properties);
    }

    public long getHMutex(ItemStack stack) {
        if (!Nbt.hasTag(stack)) {
            return 0L;
        }

        CompoundTag tag = Nbt.getOrCreateTag(stack);
        return tag.getLong("hmutex");
    }

    public void setHMutex(ItemStack stack, long hMutex) {
        CompoundTag tag = Nbt.getOrCreateTag(stack);
        tag.putLong("hmutex", hMutex);
    }

    public long getVMutex(ItemStack stack) {
        if (!Nbt.hasTag(stack)) {
            return 0L;
        }

        CompoundTag tag = Nbt.getOrCreateTag(stack);
        return tag.getLong("vmutex");
    }

    public void setVMutex(ItemStack stack, long vMutex) {
        CompoundTag tag = Nbt.getOrCreateTag(stack);
        tag.putLong("vmutex", vMutex);
    }

    public int getBarWidth(ItemStack stack) {
        return Nbt.hasTag(stack) && Nbt.getTag(stack).contains("uses") ? 13 - Math.round(13.0F * (Nbt.getTag(stack).getInt("uses") / 4.0F)) : 0;
    }

    public int getBarColor(ItemStack stack) {
        if (Nbt.hasTag(stack) && Nbt.getTag(stack).contains("uses")) {
            float f = Math.max(0.0F, (4.0F - Nbt.getTag(stack).getInt("uses")) / 4.0F);
            return Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
        } else {
            return Mth.hsvToRgb(0.0F, 1.0F, 1.0F);
        }
    }

    public boolean isBarVisible(ItemStack stack) {
        return this.getBarWidth(stack) > 0;
    }

    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack itemstack = playerIn.getItemInHand(handIn);
        if (itemstack.getItem() == ItemInit.RUNE_PATTERN.get() && (this.getHMutex(itemstack) != 0L || this.getVMutex(itemstack) != 0L)) {
            worldIn.playSound(
                (Player)null,
                playerIn.getX(),
                playerIn.getY(),
                playerIn.getZ(),
                SoundEvents.SNOWBALL_THROW,
                SoundSource.NEUTRAL,
                0.5F,
                0.4F / (worldIn.random.nextFloat() * 0.4F + 0.8F)
            );
            if (!worldIn.isClientSide) {
                ThrownRunescribingPattern dangit = new ThrownRunescribingPattern(worldIn, playerIn);
                dangit.setItem(itemstack);
                dangit.shootFromRotation(playerIn, playerIn.getXRot(), playerIn.getYRot(), 0.0F, 1.5F, 1.0F);
                worldIn.addFreshEntity(dangit);
                CustomAdvancementTriggers.THROWN_RUNESCRIBE_PATTERN.trigger((ServerPlayer)playerIn);
            }

            playerIn.awardStat(Stats.ITEM_USED.get(this));
            if (!playerIn.getAbilities().instabuild) {
                itemstack.shrink(1);
            }

            return InteractionResultHolder.sidedSuccess(itemstack, worldIn.isClientSide());
        } else {
            return InteractionResultHolder.fail(itemstack);
        }
    }

    public static boolean incrementDamage(ItemStack stack) {
        CompoundTag nbt = Nbt.getOrCreateTag(stack);
        int uses = nbt.getInt("uses") + 1;
        nbt.putInt("uses", uses);
        return uses == 4;
    }
}
