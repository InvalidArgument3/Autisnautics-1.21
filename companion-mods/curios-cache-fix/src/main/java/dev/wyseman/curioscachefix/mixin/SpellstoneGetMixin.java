package dev.wyseman.curioscachefix.mixin;

import auviotre.enigmatic.legacy.api.item.ISpellstone;
import dev.wyseman.curioscachefix.cache.SpellstoneCache;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EnigmaticLegacyPlus calls {@code ISpellstone.get} from its overlay and fog
 * render handlers every frame. Each call goes through
 * {@code CuriosApi.getCuriosInventory}, which constructs a
 * {@code CurioInventoryCapability} and hammers Guava's LocalCache.
 *
 * <p>Cache the result per entity for at most 10 game ticks (0.5s at 20 TPS,
 * see {@link SpellstoneCache}). Equipment changes are picked up within that
 * bound; the overlay/fog effect itself is continuous while equipped, so the
 * bounded staleness is not observable in normal play. Weak keys drop entries
 * when entities unload/despawn.
 *
 * <p>This is an interface mixin because the target is an interface; interface
 * mixins may not declare fields, hence the separate cache class.
 */
@Mixin(value = ISpellstone.class, remap = false)
public interface SpellstoneGetMixin {

    @Inject(method = "get", at = @At("HEAD"), cancellable = true, remap = false)
    private static void curioscachefix$hit(LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack cached = SpellstoneCache.hit(entity);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "get", at = @At("RETURN"), remap = false)
    private static void curioscachefix$store(LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        SpellstoneCache.store(entity, cir.getReturnValue());
    }
}
