package com.mna.items.artifice.charms;

import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.events.EnderfeatherCharmUsedEvent;
import com.mna.items.ItemInit;
import com.mna.tools.TeleportHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

public class EnderfeatherCharm extends CharmBaseItem {
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        if (world.isClientSide) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }

        ServerPlayer spe = (ServerPlayer)player;
        ItemStack stack = player.getItemInHand(hand);
        if (!world.dimension().equals(spe.getRespawnDimension())) {
            player.sendSystemMessage(Component.translatable("item.mna.bed_charm.dimension-wrong"));
            return InteractionResultHolder.fail(stack);
        }

        BlockPos bedPos = spe.getRespawnPosition();
        if (bedPos == null) {
            player.sendSystemMessage(Component.translatable("item.mna.bed_charm.no-bed"));
            return InteractionResultHolder.fail(stack);
        }

        if (this.consume(spe, hand)) {
            EnderfeatherCharmUsedEvent event = new EnderfeatherCharmUsedEvent(spe);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                spe.addItem(new ItemStack(this));
                return InteractionResultHolder.fail(stack);
            }

            double dist = spe.position().distanceTo(new Vec3(bedPos.getX(), bedPos.getY(), bedPos.getZ()));
            if (dist >= 9999.0) {
                CustomAdvancementTriggers.USE_CHARM.trigger((ServerPlayer)player, new ItemStack(this));
            }

            player.awardStat(Stats.ITEM_USED.get(ItemInit.BED_CHARM.get()));
            CustomAdvancementTriggers.SHAMAN.trigger((ServerPlayer)player);
            world.broadcastEntityEvent(spe, (byte)46);
            world.playSound(
                null, spe.getX(), spe.getY(), spe.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.9F + (float)Math.random() * 0.2F
            );
            TeleportHelper.teleportEntity(spe, world.dimension(), new Vec3(bedPos.getX() + 0.5, bedPos.getY(), bedPos.getZ() + 0.5));
            world.playSound(
                null,
                bedPos.getX(),
                bedPos.getY(),
                bedPos.getZ(),
                SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS,
                1.0F,
                0.9F + (float)Math.random() * 0.2F
            );
            world.broadcastEntityEvent(spe, (byte)46);
            return InteractionResultHolder.success(stack);
        } else {
            player.sendSystemMessage(Component.translatable("item.mna.bed_charm.consume-failed"));
            return InteractionResultHolder.fail(stack);
        }
    }
}
