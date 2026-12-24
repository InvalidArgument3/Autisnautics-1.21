package com.murllo.beacon.mixin;

import com.murllo.beacon.BeaconRegionData;
import com.murllo.beacon.BeaconRules;
import com.murllo.beacon.BeaconVisualStyle;
import com.murllo.beacon.MurlloBeaconEntityAccess;
import com.murllo.beacon.MurlloBeaconMenuAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(BeaconMenu.class)
public abstract class BeaconMenuMixin extends AbstractContainerMenu implements MurlloBeaconMenuAccess {
    @Shadow
    @Final
    @Mutable
    private Container beacon;
    @Shadow
    @Final
    private ContainerLevelAccess access;
    @Unique
    private static final int MURLLO_SLOT_X_OFFSET = 13;
    @Unique
    private ContainerData murllo$extraData;
    @Unique
    private boolean murllo$slotsActive = true;

    protected BeaconMenuMixin(@Nullable MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    @Inject(
        method = "<init>(ILnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
        at = @At("TAIL")
    )
    private void murllo$init(int containerId, Container inventory, ContainerData beaconData, ContainerLevelAccess access, CallbackInfo ci) {
        SimpleContainer customContainer = new SimpleContainer(1) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack itemStack) {
                return BeaconRules.isAnyPaymentCurrency(itemStack);
            }

            @Override
            public int getMaxStackSize() {
                return 64;
            }
        };
        this.beacon = customContainer;
        Slot customSlot = new Slot(customContainer, 0, 136 + MURLLO_SLOT_X_OFFSET, 110) {
            @Override
            public boolean mayPlace(ItemStack itemStack) {
                return BeaconRules.isAnyPaymentCurrency(itemStack);
            }

            @Override
            public int getMaxStackSize() {
                return 64;
            }

            @Override
            public boolean isActive() {
                return murllo$slotsActive;
            }
        };
        customSlot.index = 0;
        this.slots.set(0, customSlot);

        // Shift and gate player inventory + hotbar slots cleanly so visual customization tabs hide them without closing the container.
        for (int idx = 1; idx < this.slots.size(); idx++) {
            Slot orig = this.slots.get(idx);
            Slot gated = new Slot(orig.container, orig.getContainerSlot(), orig.x + MURLLO_SLOT_X_OFFSET, orig.y) {
                @Override
                public boolean isActive() {
                    return murllo$slotsActive;
                }
            };
            gated.index = idx;
            this.slots.set(idx, gated);
        }
        ContainerData[] resolved = new ContainerData[]{null};
        access.execute((level, pos) -> {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MurlloBeaconEntityAccess beaconEntity) {
                resolved[0] = beaconEntity.murllo$getExtraData();
            }
        });
        this.murllo$extraData = resolved[0] != null ? resolved[0] : new SimpleContainerData(11);
        this.addDataSlots(this.murllo$extraData);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void murllo$returnPaymentOnClose(Player player, CallbackInfo ci) {
        if (!player.level().isClientSide()) {
            this.clearContainer(player, this.beacon);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void murllo$quickMoveStack(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack clicked = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            clicked = stack.copy();
            Slot payment = this.slots.get(0);
            if (slotIndex == 0) {
                if (!this.moveItemStackTo(stack, 1, 37, true)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
                slot.onQuickCraft(stack, clicked);
            } else if (payment.mayPlace(stack)) {
                if (!this.moveItemStackTo(stack, 0, 1, false)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
            } else if (slotIndex >= 1 && slotIndex < 28) {
                if (!this.moveItemStackTo(stack, 28, 37, false)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
            } else if (slotIndex >= 28 && slotIndex < 37) {
                if (!this.moveItemStackTo(stack, 1, 28, false)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
            } else if (!this.moveItemStackTo(stack, 1, 37, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == clicked.getCount()) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            slot.onTake(player, stack);
        }
        cir.setReturnValue(clicked);
    }

    @Inject(method = "updateEffects", at = @At("HEAD"), cancellable = true)
    private void murllo$blockVanillaUpdate(Optional<Holder<MobEffect>> primary, Optional<Holder<MobEffect>> secondary, CallbackInfo ci) {
        ci.cancel();
    }

    @Override
    public boolean murllo$activateBeacon(int effectId, int amplifier) {
        Holder<MobEffect> effect = BeaconMenu.decodeEffect(effectId);
        int requiredTier = BeaconRules.getRequiredTier(effect, amplifier);
        if (effect == null || requiredTier < 1 || requiredTier > BeaconRules.MAX_PYRAMID_LEVELS) {
            return false;
        }
        Slot paymentSlot = this.slots.get(0);
        ItemStack stack = paymentSlot.getItem();
        boolean[] activated = new boolean[]{false};
        this.access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(pos) instanceof MurlloBeaconEntityAccess beaconEntity) {
                int paidTier = beaconEntity.murllo$getPaidTier();
                int requiredCount = BeaconRules.getUpgradePaymentCount(paidTier, requiredTier, stack);
                if (requiredCount < 0 || (requiredCount > 0 && stack.getCount() < requiredCount)) {
                    return;
                }
                if (beaconEntity.murllo$tryActivate(serverLevel, effect, amplifier, requiredTier)) {
                    if (requiredCount > 0) {
                        paymentSlot.remove(requiredCount);
                    }
                    activated[0] = true;
                }
            }
        });
        if (activated[0]) {
            this.broadcastChanges();
        }
        return activated[0];
    }

    @Override
    public boolean murllo$togglePause() {
        boolean[] toggled = new boolean[]{false};
        this.access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(pos) instanceof MurlloBeaconEntityAccess beaconEntity) {
                toggled[0] = beaconEntity.murllo$togglePause(serverLevel);
            }
        });
        if (toggled[0]) {
            this.broadcastChanges();
        }
        return toggled[0];
    }

    @Override
    public boolean murllo$updateVisualStyle(BeaconVisualStyle style, boolean replayIgnition) {
        boolean[] updated = new boolean[]{false};
        this.access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(pos) instanceof MurlloBeaconEntityAccess beaconEntity) {
                updated[0] = beaconEntity.murllo$setVisualStyle(serverLevel, style, replayIgnition);
            }
        });
        return updated[0];
    }

    @Override
    public void murllo$renameBeacon(ServerPlayer player, String name) {
        this.access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(pos) instanceof MurlloBeaconEntityAccess beaconEntity) {
                beaconEntity.murllo$setWaypointName(serverLevel, name);
                if (player.connection != null) {
                    PacketDistributor.sendToPlayer(
                        player,
                        BeaconRegionData.get(serverLevel).createWarpTargetsPayload(
                            serverLevel, pos, beaconEntity.murllo$getWaypointName(),
                            beaconEntity.murllo$isDimensionalUnlocked(), player.getUUID()
                        )
                    );
                }
            }
        });
    }

    @Override
    public boolean murllo$warpToBeacon(ServerPlayer player, String targetDimensionId, BlockPos targetPos) {
        boolean[] started = new boolean[]{false};
        this.access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel) {
                started[0] = BeaconRegionData.get(serverLevel).beginWarp(serverLevel, player, pos, targetDimensionId, targetPos);
            }
        });
        return started[0];
    }

    @Override
    public boolean murllo$unlockDimensionalRift(ServerPlayer player) {
        boolean[] unlocked = new boolean[]{false};
        this.access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel serverLevel)
                || !(serverLevel.getBlockEntity(pos) instanceof MurlloBeaconEntityAccess beaconEntity)) {
                return;
            }
            if (beaconEntity.murllo$isDimensionalUnlocked()) {
                return;
            }
            boolean creative = player.getAbilities().instabuild;
            if (!creative && !murllo$consumeEnderEye(player)) {
                player.displayClientMessage(
                    Component.literal("Requires 1 Eye of Ender to unlock the Dimensional Rift").withStyle(ChatFormatting.RED),
                    true
                );
                return;
            }
            if (beaconEntity.murllo$unlockDimensionalRift(serverLevel)) {
                unlocked[0] = true;
                serverLevel.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0f, 0.9f);
                serverLevel.playSound(null, pos, SoundEvents.ENDER_EYE_DEATH, SoundSource.BLOCKS, 1.0f, 0.85f);
                player.displayClientMessage(
                    Component.literal("Dimensional Rift unlocked!").withStyle(ChatFormatting.LIGHT_PURPLE),
                    true
                );
            }
        });
        if (unlocked[0]) {
            this.broadcastChanges();
            this.murllo$sendWarpTargets(player);
        }
        return unlocked[0];
    }

    @Unique
    private static boolean murllo$consumeEnderEye(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(Items.ENDER_EYE)) {
                stack.shrink(1);
                inv.setChanged();
                return true;
            }
        }
        return false;
    }

    @Override
    public void murllo$sendWarpTargets(ServerPlayer player) {
        if (player == null || player.connection == null) return;
        this.access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(pos) instanceof MurlloBeaconEntityAccess beaconEntity) {
                PacketDistributor.sendToPlayer(
                    player,
                    BeaconRegionData.get(serverLevel).createWarpTargetsPayload(
                        serverLevel, pos, beaconEntity.murllo$getWaypointName(),
                        beaconEntity.murllo$isDimensionalUnlocked(), player.getUUID()
                    )
                );
            }
        });
    }

    @Override
    public void murllo$setSlotsActive(boolean active) {
        this.murllo$slotsActive = active;
    }

    @Override public int murllo$getAmplifier() { return this.murllo$extraData.get(0); }
    @Override public boolean murllo$isActivated() { return this.murllo$extraData.get(1) != 0; }
    @Override public boolean murllo$isPaused() { return this.murllo$extraData.get(2) != 0; }
    @Override public int murllo$getIronCount() { return this.murllo$extraData.get(3); }
    @Override public int murllo$getGoldCount() { return this.murllo$extraData.get(4); }
    @Override public int murllo$getEmeraldCount() { return this.murllo$extraData.get(5); }
    @Override public int murllo$getDiamondCount() { return this.murllo$extraData.get(6); }
    @Override public int murllo$getNetheriteCount() { return this.murllo$extraData.get(7); }
    @Override public int murllo$getModdedCount() { return this.murllo$extraData.get(8); }
    @Override public boolean murllo$isDimensionalUnlocked() { return this.murllo$extraData.get(9) != 0; }
    @Override public int murllo$getPaidTier() { return this.murllo$extraData.get(10); }
    @Override public ItemStack murllo$getPaymentStack() { return this.slots.get(0).getItem(); }
}
