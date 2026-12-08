package dev.wyseman.modernfoundryvestfix.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "modernmods.modernfoundry.tools.logic.InteractionHandler", remap = false)
abstract class InteractionHandlerMixin {
    @Unique
    private static final ResourceLocation AUTIS_TRAVELERS_VEST =
        ResourceLocation.fromNamespaceAndPath("modernfoundry", "travelers_chestplate");

    @Redirect(
        method = "chestplateInteractWithBlock(Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$RightClickBlock;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;useWithoutItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;")
    )
    private static InteractionResult autis$restoreBlockUse(
        BlockState state, Level level, Player player, BlockHitResult hit, RightClickBlock event
    ) {
        if (!AUTIS_TRAVELERS_VEST.equals(BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.CHEST).getItem()))) {
            return state.useWithoutItem(level, player, hit);
        }

        // NeoForge gives the block the actual hand stack first, including an empty one.
        // Keep this between Foundry's before- and after-block modifier hooks.
        InteractionHand hand = event.getHand();
        ItemInteractionResult result = state.useItemOn(event.getItemStack(), level, player, hand, hit);
        if (result.consumesAction()) {
            return result.result();
        }
        if (result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION && hand == InteractionHand.MAIN_HAND) {
            return state.useWithoutItem(level, player, hit);
        }
        return InteractionResult.PASS;
    }
}
