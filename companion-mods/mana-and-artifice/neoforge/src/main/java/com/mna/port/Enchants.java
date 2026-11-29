package com.mna.port;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Enchantments are a data-driven registry in 1.21.1, so there is no {@code ForgeRegistries.ENCHANTMENTS}
 * to look them up in. These helpers read the running server's registry access (the only place the
 * enchantment registry exists) and fall back to an empty access outside a server.
 */
public final class Enchants {

    private Enchants() {}

    private static RegistryAccess access() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? RegistryAccess.EMPTY : server.registryAccess();
    }

    public static Registry<Enchantment> registry() {
        return access().registryOrThrow(Registries.ENCHANTMENT);
    }

    public static Enchantment getValue(ResourceLocation id) {
        return registry().get(id);
    }

    public static ResourceKey<Enchantment> getKey(Enchantment enchantment) {
        return registry().getResourceKey(enchantment).orElse(null);
    }

    public static Holder<Enchantment> getHolder(ResourceLocation id) {
        return holder(ResourceKey.create(Registries.ENCHANTMENT, id));
    }

    public static Holder<Enchantment> getHolder(ResourceKey<Enchantment> key) {
        return holder(key);
    }

    public static Holder<Enchantment> holder(ResourceKey<Enchantment> key) {
        return registry().getHolder(key).orElse(null);
    }

    /** Convenience: resolve a key to the enchantment instance, or null. */
    public static Enchantment value(ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = holder(key);
        return holder == null ? null : holder.value();
    }

    /** Enchantment level on a stack, by key. */
    public static int level(net.minecraft.world.item.ItemStack stack, ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = holder(key);
        return holder == null ? 0 : stack.getEnchantmentLevel(holder);
    }
}
