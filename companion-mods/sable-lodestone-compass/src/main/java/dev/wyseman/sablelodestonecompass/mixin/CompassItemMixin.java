package dev.wyseman.sablelodestonecompass.mixin;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.wyseman.sablelodestonecompass.SableLodestoneBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CompassItem.class)
public abstract class CompassItemMixin extends Item {
    protected CompassItemMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void sablelodestonecompass$bindToShipLodestone(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        BlockPos clickedPos = context.getClickedPos();
        Level level = context.getLevel();
        if (!level.getBlockState(clickedPos).is(Blocks.LODESTONE)) {
            return;
        }

        SubLevel sub = Sable.HELPER.getContaining(level, clickedPos);
        if (sub == null) {
            // Re-binding to a normal world lodestone — clear any previous ship binding.
            SableLodestoneBinding.clear(context.getItemInHand());
            return;
        }

        Vec3 soundVec = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(clickedPos));
        level.playSound(null, BlockPos.containing(soundVec), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.0F);

        Player player = context.getPlayer();
        ItemStack held = context.getItemInHand();
        boolean singleSurvival = player != null && !player.hasInfiniteMaterials() && held.getCount() == 1;

        if (singleSurvival) {
            SableLodestoneBinding.bind(held, level, sub, clickedPos);
        } else {
            ItemStack bound = held.transmuteCopy(Items.COMPASS, 1);
            if (player != null) {
                held.consume(1, player);
            }
            SableLodestoneBinding.bind(bound, level, sub, clickedPos);
            if (player != null && !player.getInventory().add(bound)) {
                player.drop(bound, false);
            }
        }

        cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
    }

    @Inject(method = "inventoryTick", at = @At("HEAD"))
    private void sablelodestonecompass$tickShipBinding(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel && (entity.tickCount % 10) == 0) {
            SableLodestoneBinding.tickServer(stack, serverLevel);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && SableLodestoneBinding.isSameBinding(oldStack, newStack)) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }
}
