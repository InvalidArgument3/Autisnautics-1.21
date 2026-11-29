package com.mna.port;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Holds both the 1.21.1 data-driven {@link ResourceKey<Enchantment>} and the mod's behavior
 * descriptor instance (e.g. Aura, TransitoryStep) that used to subclass {@code Enchantment}.
 */
public final class EnchantmentHolder<T> {
    private final ResourceKey<Enchantment> key;
    private final T value;

    public EnchantmentHolder(String name, T value) {
        this.key = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath("mna", name));
        this.value = value;
    }

    public T get() {
        return this.value;
    }

    public ResourceKey<Enchantment> getKey() {
        return this.key;
    }

    public Holder<Enchantment> asHolder() {
        return Enchants.holder(this.key);
    }
}
