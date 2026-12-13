package dev.wyseman.autisnauticsrifts.mixin;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * #214: createaeronauticscurios's CuriosUtils.getEquippedLinkedTypewriter only checks
 * slot 0 of the "linked_typewriter" Curios handler. Under Accessories compat, if the
 * typewriter is equipped in a different slot/index, fall back to scanning all Curios slots.
 */
@Mixin(targets = "com.titammods.aeronautics_curios_compat.util.CuriosUtils", remap = false)
public class TypewriterCuriosFallbackMixin {
    @Inject(method = "getEquippedLinkedTypewriter", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void autisnautics$scanAllCurioSlotsForTypewriter(Player player, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack current = cir.getReturnValue();
        if (player == null || (current != null && !current.isEmpty())) {
            return;
        }
        try {
            Class<?> curiosApi = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Method getInv = curiosApi.getMethod("getCuriosInventory", LivingEntity.class);
            Optional<?> optInv = (Optional<?>) getInv.invoke(null, player);
            if (optInv == null || optInv.isEmpty()) {
                return;
            }
            Object inv = optInv.get();
            Predicate<ItemStack> isTypewriter = stack -> !stack.isEmpty()
                && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("linked_typewriter");
            Method findFirst = inv.getClass().getMethod("findFirstCurio", Predicate.class);
            Optional<?> slotResult = (Optional<?>) findFirst.invoke(inv, isTypewriter);
            if (slotResult != null && slotResult.isPresent()) {
                Object sr = slotResult.get();
                Method stackMethod = sr.getClass().getMethod("stack");
                ItemStack found = (ItemStack) stackMethod.invoke(sr);
                if (found != null && !found.isEmpty()) {
                    cir.setReturnValue(found);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
