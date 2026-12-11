package dev.wyseman.curioscachefix.mixin;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.Curios;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * {@code Curios.itemCacheKey} stringifies every data component of a stack
 * (stream + reduce + Optional.toString) on every call, and
 * {@code findFirstCurio} calls it for every equipped stack of every entity
 * that Xaero radar, Iron's Spellbooks invisibility checks, etc. ask about.
 *
 * <p>The result is a pure function of (item, component-map identity):
 * ItemStack component mutations replace the component map instance, so
 * validating against the exact map reference keeps the cache correct when
 * equipment changes, while repeat calls on unchanged stacks cost one
 * WeakHashMap lookup. Entries vanish with the stack (weak keys).
 */
@Mixin(value = Curios.class, remap = false)
public abstract class CuriosItemCacheKeyMixin {

    @Unique
    private static final Map<ItemStack, Object[]> curioscachefix$cache =
            Collections.synchronizedMap(new WeakHashMap<>());

    @Inject(method = "itemCacheKey", at = @At("HEAD"), cancellable = true, remap = false)
    private static void curioscachefix$hit(ItemStack stack, CallbackInfoReturnable<String> cir) {
        Object[] entry = curioscachefix$cache.get(stack);
        if (entry != null && entry[0] == stack.getItem() && entry[1] == stack.getComponents()) {
            cir.setReturnValue((String) entry[2]);
        }
    }

    @Inject(method = "itemCacheKey", at = @At("RETURN"), remap = false)
    private static void curioscachefix$store(ItemStack stack, CallbackInfoReturnable<String> cir) {
        DataComponentMap components = stack.getComponents();
        curioscachefix$cache.put(stack, new Object[]{stack.getItem(), components, cir.getReturnValue()});
    }
}
