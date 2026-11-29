package com.mna.items.artifice;


import net.minecraft.world.item.Item;
import com.mna.api.blocks.DirectionalPoint;
import com.mna.api.capabilities.WellspringNode;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.items.IPositionalItem;
import com.mna.api.items.TieredItem;
import com.mna.api.sound.SFX;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.items.ItemInit;
import com.mna.items.ritual.PlayerCharm;
import com.mna.sound.ItemInUseLoopingSound;
import com.mna.tools.math.MathUtils;
import java.util.HashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableDouble;
import org.apache.commons.lang3.mutable.MutableObject;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class DowsingRod extends TieredItem {
    private static final float MANA_PER_TICK_WELLSPRING = 5.0F;
    private static final float MANA_PER_TICK_BED = 2.0F;
    private static final float MANA_PER_TICK_PLAYER = 20.0F;
    private static final String KEY_STORED_POINT = "stored_point";
    private static final String KEY_MODE = "mode";

    public DowsingRod() {
        super(new Properties());
    }

    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return 999999;
    }

    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int ticks) {
        if (user instanceof Player) {
            DowsingRod.Modes mode = this.getMode(stack);
            float manaCost = 2.0F;
            switch (mode) {
                case Wellspring:
                    manaCost = 5.0F;
                    break;
                case Player:
                    manaCost = 20.0F;
                    break;
                case Bed:
                case Point:
                    manaCost = 2.0F;
            }

            Player player = (Player)user;
            boolean manaConsumed = this.consumeMana(player, manaCost);
            if (!manaConsumed) {
                player.releaseUsingItem();
            } else {
                BlockPos trackPos = null;
                ItemStack offhand = user.getUsedItemHand() == InteractionHand.MAIN_HAND
                    ? user.getItemInHand(InteractionHand.OFF_HAND)
                    : user.getItemInHand(InteractionHand.MAIN_HAND);
                switch (mode) {
                    case Wellspring:
                        trackPos = this.trackWellspring(player, world, stack);
                        break;
                    case Player:
                        trackPos = this.trackPlayer(player, world, stack, offhand);
                        break;
                    case Bed:
                    case Point:
                        trackPos = this.trackCachedPoint(player, world, stack);
                }

                if (trackPos != null) {
                    Vec3 closestPos = new Vec3(trackPos.getX() + 0.5, player.getY() + player.getEyeHeight(), trackPos.getZ() + 0.5);
                    if (world.isClientSide) {
                        MathUtils.rotateEntityLookTowards(Anchor.EYES, player, closestPos, 5.0F);
                    }
                } else if (!world.isClientSide) {
                    player.sendSystemMessage(Component.translatable("item.mna.dowsing_rod.no_target"));
                    player.releaseUsingItem();
                }
            }
        }
    }

    private boolean consumeMana(Player player, float amount) {
        MutableBoolean consumeSuccess = new MutableBoolean(true);
        Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
            if (m.isMagicUnlocked() && m.getCastingResource().hasEnoughAbsolute(player, amount)) {
                m.getCastingResource().consume(player, amount);
            } else {
                consumeSuccess.setFalse();
            }
        });
        return consumeSuccess.booleanValue();
    }

    @Nullable
    private BlockPos trackWellspring(Player player, Level level, ItemStack stack) {
        MutableObject<BlockPos> closestPos = new MutableObject(null);
        Opt.of(WorldMagicProvider.get(level))
            .ifPresent(
                wm -> {
                    if (Nbt.hasTag(stack) && Nbt.getTag(stack).contains("stored_point")) {
                        closestPos.setValue(BlockPos.of(Nbt.getTag(stack).getLong("stored_point")));
                    } else {
                        HashMap<BlockPos, WellspringNode> nodes = wm.getWellspringRegistry()
                            .getNearbyNodes(player.blockPosition(), 0, (int)(GeneralConfigValues.WellspringDistance * 1.5));
                        MutableDouble closestDist = new MutableDouble();
                        nodes.keySet().forEach(bp -> {
                            double dist = bp.distSqr(player.blockPosition());
                            if (closestPos.getValue() == null || dist < closestDist.getValue()) {
                                closestPos.setValue(bp);
                                closestDist.setValue(dist);
                            }
                        });
                        if (closestPos.getValue() != null) {
                            Nbt.getOrCreateTag(stack).putLong("stored_point", ((BlockPos)closestPos.getValue()).asLong());
                        }
                    }
                }
            );
        return (BlockPos)closestPos.getValue();
    }

    @Nullable
    private BlockPos trackPlayer(Player player, Level level, ItemStack stack, ItemStack offhand) {
        if (level.getGameTime() % 20L != 0L && Nbt.hasTag(stack) && Nbt.getTag(stack).contains("stored_point")) {
            if (Nbt.hasTag(stack) && Nbt.getTag(stack).contains("stored_point")) {
                return BlockPos.of(Nbt.getTag(stack).getLong("stored_point"));
            }
        } else if (offhand.getItem() instanceof PlayerCharm) {
            PlayerCharm charm = (PlayerCharm)offhand.getItem();
            Player target = charm.GetPlayerTarget(offhand, level);
            if (target != null) {
                Nbt.getOrCreateTag(stack).putLong("stored_point", target.blockPosition().asLong());
                return target.blockPosition();
            }
        }

        return null;
    }

    private BlockPos trackCachedPoint(Player player, Level level, ItemStack stack) {
        return Nbt.hasTag(stack) && Nbt.getTag(stack).contains("stored_point") ? BlockPos.of(Nbt.getTag(stack).getLong("stored_point")) : null;
    }

    private DowsingRod.Modes getMode(ItemStack stack) {
        if (Nbt.hasTag(stack)) {
            int mode = Nbt.getTag(stack).getInt("mode");
            return DowsingRod.Modes.values()[mode % DowsingRod.Modes.values().length];
        } else {
            return DowsingRod.Modes.Bed;
        }
    }

    private void setMode(ItemStack stack, DowsingRod.Modes mode) {
        Nbt.getOrCreateTag(stack).putInt("mode", mode.ordinal());
    }

    public void releaseUsing(ItemStack stack, Level world, LivingEntity user, int ticks) {
        if (Nbt.hasTag(stack)) {
            Nbt.getTag(stack).remove("stored_point");
            Nbt.getTag(stack).remove("mode");
        }

        if (user instanceof Player) {
            ((Player)user).getCooldowns().addCooldown(this, 20);
        }
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        MutableBoolean magicUnlocked = new MutableBoolean(true);
        Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
            if (!m.isMagicUnlocked()) {
                if (world.isClientSide) {
                    player.sendSystemMessage(Component.translatable("item.mna.dowsing_rod.confusion"));
                }

                player.getCooldowns().addCooldown(this, 100);
                magicUnlocked.setFalse();
            }
        });
        ItemStack itemstack = player.getItemInHand(hand);
        if (magicUnlocked.getValue()) {
            DowsingRod.Modes mode = null;
            if (world.isClientSide) {
                mode = DowsingRod.Modes.Bed;
                this.PlayLoopingSound(SFX.Loops.MANAWEAVING, player);
            } else {
                ItemStack offhandStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                if (offhandStack.getItem() instanceof IPositionalItem) {
                    IPositionalItem<?> markItem = (IPositionalItem<?>)offhandStack.getItem();
                    DirectionalPoint point = markItem.getDirectionalPoint(offhandStack);
                    if (point != null && point.getPosition() != null) {
                        mode = DowsingRod.Modes.Point;
                        Nbt.getOrCreateTag(itemstack).putLong("stored_point", point.getPosition().asLong());
                    } else {
                        player.sendSystemMessage(Component.translatable("item.mna.rune_marking.noPosition"));
                    }
                } else if (offhandStack.getItem() instanceof PlayerCharm) {
                    PlayerCharm charm = (PlayerCharm)offhandStack.getItem();
                    if (charm.GetPlayerTarget(offhandStack, world) != null) {
                        mode = DowsingRod.Modes.Player;
                    } else if (charm.getPlayerUUID(offhandStack) == null) {
                        player.sendSystemMessage(Component.translatable("mna:rituals/summon.not_found"));
                    } else {
                        player.sendSystemMessage(Component.translatable("mna:rituals/summon.wrong_dimension"));
                    }
                } else if (offhandStack.getItem() == ItemInit.CHIMERITE_GEM.get()) {
                    mode = DowsingRod.Modes.Wellspring;
                } else if (!world.dimension().equals(((ServerPlayer)player).getRespawnDimension())) {
                    player.sendSystemMessage(Component.translatable("item.mna.bed_charm.dimension-wrong"));
                } else {
                    BlockPos bedPos = ((ServerPlayer)player).getRespawnPosition();
                    if (bedPos == null) {
                        player.sendSystemMessage(Component.translatable("item.mna.bed_charm.no-bed"));
                    } else {
                        mode = DowsingRod.Modes.Bed;
                        Nbt.getOrCreateTag(itemstack).putLong("stored_point", bedPos.asLong());
                    }
                }
            }

            if (mode != null) {
                if (!world.isClientSide) {
                    this.setMode(itemstack, mode);
                    player.startUsingItem(hand);
                }

                return InteractionResultHolder.consume(itemstack);
            }

            if (!world.isClientSide) {
                player.sendSystemMessage(Component.translatable("item.mna.dowsing_rod.no_target"));
            }
        }

        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.fail(itemstack);
    }

    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    private void PlayLoopingSound(SoundEvent soundID, Player player) {
        Minecraft.getInstance().getSoundManager().play(new ItemInUseLoopingSound(soundID, player));
    }

    private enum Modes {
        Bed,
        Wellspring,
        Player,
        Point;
    }
}
