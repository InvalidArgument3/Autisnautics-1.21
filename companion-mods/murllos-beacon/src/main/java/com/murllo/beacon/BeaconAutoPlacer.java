package com.murllo.beacon;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

public final class BeaconAutoPlacer {
    private BeaconAutoPlacer() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BeaconAutoPlacer::onRightClickBlock);
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        InteractionHand hand = event.getHand();
        BlockPos beaconPos = event.getPos();
        if (player.isSpectator() || !player.mayBuild()) {
            return;
        }
        if (!level.getBlockState(beaconPos).is(Blocks.BEACON)) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        Item item = stack.getItem();
        if (!(item instanceof BlockItem blockItem)) {
            return;
        }
        BlockState placeState = blockItem.getBlock().defaultBlockState();
        if (BeaconRules.getBlockId(placeState) == 0) {
            return;
        }
        BlockPos firstTarget = findNextPlacementPos(level, player, beaconPos, placeState);
        if (firstTarget == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (level.isClientSide()) {
            return;
        }
        int maxToPlace = player.isShiftKeyDown() ? (player.getAbilities().instabuild ? 64 : stack.getCount()) : 1;
        int placed = 0;
        BlockPos lastPlaced = firstTarget;
        BlockPos target = firstTarget;
        while (placed < maxToPlace && target != null) {
            level.setBlockAndUpdate(target, placeState);
            lastPlaced = target;
            placed++;
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    break;
                }
            }
            if (placed < maxToPlace) {
                target = findNextPlacementPos(level, player, beaconPos, placeState);
            }
        }
        if (placed > 0) {
            SoundType soundType = placeState.getSoundType(level, lastPlaced, player);
            level.playSound(
                null,
                lastPlaced,
                soundType.getPlaceSound(),
                SoundSource.BLOCKS,
                (soundType.getVolume() + 1.0f) / 2.0f,
                soundType.getPitch() * 0.8f
            );
            BlockEntity blockEntity = level.getBlockEntity(beaconPos);
            if (blockEntity instanceof MurlloBeaconEntityAccess beaconEntity) {
                beaconEntity.murllo$scanCurrentPyramid();
            }
        }
    }

    @Nullable
    private static BlockPos findNextPlacementPos(Level level, Player player, BlockPos beaconPos, BlockState placeState) {
        int x = beaconPos.getX();
        int y = beaconPos.getY();
        int z = beaconPos.getZ();
        for (int step = 1; step <= BeaconRules.MAX_PYRAMID_LEVELS; step++) {
            int ly = y - step;
            if (ly < level.getMinBuildHeight()) {
                return null;
            }
            boolean layerComplete = true;
            for (int lx = x - step; lx <= x + step; lx++) {
                for (int lz = z - step; lz <= z + step; lz++) {
                    BlockPos target = new BlockPos(lx, ly, lz);
                    if (!level.isLoaded(target)) {
                        return null;
                    }
                    BlockState current = level.getBlockState(target);
                    if (BeaconRules.getBlockId(current) != 0) {
                        continue;
                    }
                    layerComplete = false;
                    if (!current.canBeReplaced()
                        || !level.getWorldBorder().isWithinBounds(target)
                        || !level.mayInteract(player, target)
                        || !level.isUnobstructed(placeState, target, CollisionContext.of(player))) {
                        continue;
                    }
                    return target;
                }
            }
            if (!layerComplete) {
                return null;
            }
        }
        return null;
    }
}
