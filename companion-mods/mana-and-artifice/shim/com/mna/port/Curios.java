package com.mna.port;

import com.mna.port.capabilities.Opt;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/**
 * curios 9 dropped {@code CuriosApi.getCuriosHelper()} (and the {@code LazyOptional} returns that came
 * with it). This reproduces the helper surface the mod uses, on top of the curios 9 API.
 */
public final class Curios {

    private Curios() {}

    public static Opt<ICuriosItemHandler> getCuriosHandler(LivingEntity entity) {
        return Opt.of(CuriosApi.getCuriosInventory(entity).orElse(null));
    }

    public static Opt<ICuriosItemHandler> getEquippedCurios(LivingEntity entity) {
        return getCuriosHandler(entity);
    }

    public static Opt<SlotResult> findFirstCurio(LivingEntity entity, Item item) {
        return Opt.of(CuriosApi.getCuriosInventory(entity).flatMap(inv -> inv.findFirstCurio(item)).orElse(null));
    }

    public static Opt<SlotResult> findFirstCurio(LivingEntity entity, Predicate<ItemStack> predicate) {
        return Opt.of(CuriosApi.getCuriosInventory(entity).flatMap(inv -> inv.findFirstCurio(predicate)).orElse(null));
    }

    public static List<SlotResult> findCurios(LivingEntity entity, Item item) {
        return CuriosApi.getCuriosInventory(entity).map(inv -> inv.findCurios(item)).orElse(List.of());
    }

    public static List<SlotResult> findCurios(LivingEntity entity, Predicate<ItemStack> predicate) {
        return CuriosApi.getCuriosInventory(entity).map(inv -> inv.findCurios(predicate)).orElse(List.of());
    }

    public static Opt<ICurio> getCurio(ItemStack stack) {
        return Opt.of(CuriosApi.getCurio(stack).orElse(null));
    }

    /** curios 9 handles broken-curio handling inside the capability; kept so call sites compile. */
    public static void onBrokenCurio(SlotContext context) {
    }
}
