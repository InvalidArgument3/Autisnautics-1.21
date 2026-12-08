package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits EnigmaticLegacyPlus's EnigmaticHandler.hasCurio(LivingEntity, ItemLike)
 * for non-Player entities. Several EnigmaticLegacy items (NightScroll, CursedRing,
 * DesolationRing, etc.) hook EntityTickEvent and call hasCurio() on every living mob
 * in the world every tick (~4% Server thread), even though only Players equip Curios.
 */
@Mixin(targets = "auviotre.enigmatic.legacy.handlers.EnigmaticHandler", remap = false)
public interface EnigmaticLegacyPlayerOnlyCurioMixin {
    @Inject(
        method = "hasCurio(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/ItemLike;)Z",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static void autisnautics$skipNonPlayerCurioLookup(
        LivingEntity entity,
        ItemLike item,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (!(entity instanceof Player)) {
            cir.setReturnValue(false);
        }
    }
}
