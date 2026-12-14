package dev.wyseman.sablelodestonecompass.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.wyseman.sablelodestonecompass.SableLodestoneBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CompassItem.class, priority = 1200)
public abstract class CompassItemMixin extends Item {
    protected CompassItemMixin(Properties properties) {
        super(properties);
    }

    @WrapOperation(
        method = "useOn",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;set(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"
        )
    )
    private <T> T sablelodestonecompass$bindAfterVanillaAndSimulated(
        ItemStack stack,
        DataComponentType<? super T> component,
        T value,
        Operation<T> original,
        @Local(argsOnly = true) UseOnContext context
    ) {
        T result = original.call(stack, component, value);
        if (component == DataComponents.LODESTONE_TRACKER && context != null) {
            Level level = context.getLevel();
            BlockPos clickedPos = context.getClickedPos();
            SubLevel sub = Sable.HELPER.getContaining(level, clickedPos);
            if (sub != null) {
                SableLodestoneBinding.bind(stack, level, sub, clickedPos);
            } else {
                SableLodestoneBinding.clear(stack);
            }
        }
        return result;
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
