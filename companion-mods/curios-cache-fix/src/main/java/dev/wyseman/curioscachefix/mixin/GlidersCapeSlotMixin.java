package dev.wyseman.curioscachefix.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.venturecraft.gliders.common.compat.trinket.CuriosTrinketsUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Issue #183: gliders work in the Curios {@code back} slot but not {@code cape}.
 *
 * <p>vc_gliders 1.2.1's {@code CuriosTrinketsUtil.Slot.CAPE} is built with the
 * Curios identifier {@code "back"} (copied from BACK_NATIVE) instead of
 * {@code "cape"}, so {@code getFirstFoundGlider} searches
 * {@code [glider, back, back]} and never the cape slot — even though the mod
 * ships the correct {@code curios:cape} tag for paragliders. On NeoForge the
 * fabric identifier ({@code chest/cape}) is unused, so replacing the duplicate
 * {@code back} entry with {@code cape} is the whole fix.
 */
@Mixin(value = CuriosTrinketsUtil.class, remap = false)
public abstract class GlidersCapeSlotMixin {

    @Redirect(
            method = "getFirstFoundGlider",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/venturecraft/gliders/common/compat/trinket/CuriosTrinketsUtil;findGliders(Lnet/minecraft/world/entity/LivingEntity;[Ljava/lang/String;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false)
    private ItemStack curioscachefix$searchCape(CuriosTrinketsUtil self, LivingEntity entity, String[] ids) {
        if (ids.length > 2 && ids[1].equals(ids[2])) {
            ids = ids.clone();
            ids[1] = "cape";
        }
        return self.findGliders(entity, ids);
    }
}
