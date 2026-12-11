package dev.wyseman.curioscachefix.cache;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Per-entity TTL cache for {@code ISpellstone.get}; see SpellstoneGetMixin. */
public final class SpellstoneCache {

    static final long TTL_TICKS = 10L;

    private static final Map<LivingEntity, Object[]> CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    private SpellstoneCache() {
    }

    public static ItemStack hit(LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        Object[] entry = CACHE.get(entity);
        if (entry != null && entity.level().getGameTime() - (Long) entry[1] < TTL_TICKS) {
            return (ItemStack) entry[0];
        }
        return null;
    }

    public static void store(LivingEntity entity, ItemStack stack) {
        if (entity != null) {
            CACHE.put(entity, new Object[]{stack, entity.level().getGameTime()});
        }
    }
}
