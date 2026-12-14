package dev.wyseman.sablelodestonecompass.mixin;

import dev.wyseman.sablelodestonecompass.SableLodestoneBinding;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CompassItemPropertyFunction.class)
public abstract class CompassItemPropertyFunctionMixin {
    @Redirect(
        method = "getCompassRotation",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/CompassItemPropertyFunction$CompassTarget;getPos(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/core/GlobalPos;"
        )
    )
    private GlobalPos sablelodestonecompass$resolveLiveShipPos(
        CompassItemPropertyFunction.CompassTarget compassTarget,
        ClientLevel clientLevel,
        ItemStack stack,
        Entity entity
    ) {
        GlobalPos live = SableLodestoneBinding.resolveClientTarget(clientLevel, stack);
        if (live != null) {
            return live;
        }
        return compassTarget.getPos(clientLevel, stack, entity);
    }
}
