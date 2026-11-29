package com.mna.api.items;


import net.minecraft.world.item.Item;
import com.mna.api.ManaAndArtificeMod;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import com.mna.port.Nbt;

public class ManaBatteryItem extends ChargeableItem {
    static final String KEY_MODE = "mana_crystal_fragment_mode";
    static final String KEY_MANA = "mana_crystal_fragment_mana";
    static final int MODE_INFUSE = 0;
    static final int MODE_SUPPLEMENT = 1;

    public ManaBatteryItem(Properties properties, float maxMana) {
        super(properties, maxMana);
    }

    public int getMode(ItemStack stack) {
        return Nbt.hasTag(stack) && Nbt.getTag(stack).contains("mana_crystal_fragment_mode") ? Nbt.getTag(stack).getInt("mana_crystal_fragment_mode") : 0;
    }

    protected void setMode(ItemStack stack, int mode) {
        Nbt.getOrCreateTag(stack).putInt("mana_crystal_fragment_mode", mode);
    }

    @Override
    public void onUseTick(Level pLevel, LivingEntity living, ItemStack stack, int pRemainingUseDuration) {
        IPlayerMagic magic = (IPlayerMagic)com.mna.port.capabilities.Opt.of(living.getData(ManaAndArtificeMod.getMagicCapability())).orElse(null);
        if (magic != null && living instanceof Player) {
            int mana_shift_amount = 10;
            switch (this.getMode(stack)) {
                case 0:
                default:
                    if (living.level().isClientSide()) {
                        living.level()
                            .addParticle(
                                new MAParticleType(ParticleInit.BLUE_SPARKLE_GRAVITY.get()),
                                living.getX() - 0.5 + Math.random(),
                                living.getY() + Math.random(),
                                living.getZ() - 0.5 + Math.random(),
                                0.0,
                                0.1F,
                                0.0
                            );
                    } else {
                        if (!(magic.getCastingResource().getAmount() > mana_shift_amount)) {
                            living.stopUsingItem();
                            return;
                        }

                        if (!(this.refundMana(stack, mana_shift_amount, (Player)living) > 0.0F)) {
                            living.stopUsingItem();
                            return;
                        }

                        magic.getCastingResource().setAmount(magic.getCastingResource().getAmount() - mana_shift_amount);
                    }
                    break;
                case 1:
                    if (living.level().isClientSide()) {
                        living.level()
                            .addParticle(
                                new MAParticleType(ParticleInit.BLUE_SPARKLE_GRAVITY.get()),
                                living.getX() - 0.5 + Math.random(),
                                living.getY() + Math.random(),
                                living.getZ() - 0.5 + Math.random(),
                                0.0,
                                0.1F,
                                0.0
                            );
                    } else if (magic.getCastingResource().getAmount() < magic.getCastingResource().getMaxAmount()) {
                        if (this.consumeMana(stack, mana_shift_amount, null)) {
                            magic.getCastingResource().restore(mana_shift_amount);
                        } else {
                            living.stopUsingItem();
                        }
                    }
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack stack = playerIn.getItemInHand(handIn);
        if (playerIn.isShiftKeyDown()) {
            if (!worldIn.isClientSide) {
                if (this.getMode(stack) == 0) {
                    this.setMode(stack, 1);
                } else {
                    this.setMode(stack, 0);
                }
            }

            return InteractionResultHolder.success(stack);
        } else if (this.getMode(stack) == 1) {
            if (this.getMana(stack) > 0.0F) {
                com.mna.port.capabilities.Opt.of(playerIn.getData(ManaAndArtificeMod.getMagicCapability())).ifPresent(m -> {
                    if (m.getCastingResource().canRechargeFrom(stack) && m.getCastingResource().getAmount() < m.getCastingResource().getMaxAmount()) {
                        playerIn.startUsingItem(handIn);
                    }
                });
            }

            return InteractionResultHolder.sidedSuccess(stack, worldIn.isClientSide);
        } else {
            return super.use(worldIn, playerIn, handIn);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        switch (this.getMode(stack)) {
            case 0:
            default:
                tooltip.add(Component.translatable("item.mna.mana_battery.infusion").withStyle(ChatFormatting.AQUA));
                break;
            case 1:
                tooltip.add(Component.translatable("item.mna.mana_battery.supplement").withStyle(ChatFormatting.AQUA));
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            com.mna.port.capabilities.Opt.of(mc.player.getData(ManaAndArtificeMod.getMagicCapability())).ifPresent(m -> {
                if (!m.getCastingResource().canRechargeFrom(stack)) {
                    tooltip.add(Component.translatable("item.mna.mana_battery.no_supplement").withStyle(ChatFormatting.RED));
                }
            });
        }

        super.appendHoverText(stack, worldIn, tooltip, flagIn);
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        if (this.getMode(newStack) == 0) {
            if (this.getMana(newStack) < this.getMaxMana()) {
                return true;
            }
        } else if (this.getMode(newStack) == 1 && this.getMana(newStack) >= 0.0F) {
            return true;
        }

        return false;
    }

    @Override
    protected boolean tickCurio() {
        return false;
    }

    @Override
    protected boolean tickInventory() {
        return false;
    }

    @Override
    protected boolean tickEffect(ItemStack stack, Player player, Level world, int slot, float mana, boolean selected) {
        return false;
    }
}
