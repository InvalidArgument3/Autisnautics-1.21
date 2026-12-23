package net.autisnautics.shipclaims;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.autisnautics.shipclaims.network.ShipClaimsNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

public final class ConsoleBlock extends Block {
    public ConsoleBlock() {
        super(Properties.of().strength(4.0F, 1200.0F).pushReaction(PushReaction.BLOCK));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (ctx.getLevel() instanceof ServerLevel level) {
            ServerSubLevel sub = ShipClaims.ship(level, ctx.getClickedPos());
            if (sub == null) {
                if (ctx.getPlayer() != null) {
                    ctx.getPlayer().displayClientMessage(
                            Component.literal("Place this console on an assembled Sable ship."), true);
                }
                return null;
            }
            if (ShipClaims.api == null || !(ctx.getPlayer() instanceof ServerPlayer)) {
                return null;
            }
            FleetSavedData fleet = ShipClaims.attach(level);
            if (fleet == null || fleet.ships.containsKey(sub.getUniqueId())) {
                ctx.getPlayer().displayClientMessage(
                        Component.literal("This ship already has a claim console."), true);
                return null;
            }
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity who, ItemStack stack) {
        if (level instanceof ServerLevel serverLevel
                && who instanceof ServerPlayer player
                && ShipClaims.ship(serverLevel, pos) instanceof ServerSubLevel sub) {
            FleetSavedData fleet = ShipClaims.attach(serverLevel);
            if (fleet != null) {
                ShipRecord record = new ShipRecord(player.getUUID(), pos.subtract(sub.getPlot().getCenterBlock()));
                String existingName = sub.getName();
                if (existingName != null && !existingName.isBlank()) {
                    record.name = ShipRecord.sanitizeName(existingName);
                }
                fleet.ships.putIfAbsent(sub.getUniqueId(), record);
                fleet.setDirty();
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            ServerSubLevel sub = ShipClaims.ship(serverLevel, pos);
            ShipRecord record = ShipClaims.find(serverLevel, pos);
            if (sub == null || record == null) {
                serverPlayer.displayClientMessage(
                        Component.literal("Replace this console on an assembled ship."), true);
                return InteractionResult.SUCCESS;
            }
            if (!record.admin(serverPlayer)) {
                String ownerName = PartyAccessBridge.resolveUsername(serverLevel.getServer(), record.owner);
                String status = record.claimed
                        ? "Claimed (" + ShipRecord.MODE_LABELS[ShipRecord.clampMode(record.mode)] + ")"
                        : "Unclaimed";
                serverPlayer.displayClientMessage(
                        Component.literal(record.displayName(sub.getUniqueId()) + " • Owner: " + ownerName + " • " + status),
                        true);
                return InteractionResult.SUCCESS;
            }
            ShipClaimsNetwork.sendConsoleState(serverPlayer, serverLevel, pos.immutable(), sub, record, "", false);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && level instanceof ServerLevel serverLevel && ShipClaims.find(serverLevel, pos) != null) {
            FleetSavedData fleet = ShipClaims.attach(serverLevel);
            if (fleet != null) {
                fleet.remove(ShipClaims.ship(serverLevel, pos), true);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
