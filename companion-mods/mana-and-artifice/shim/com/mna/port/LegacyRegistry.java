package com.mna.port;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;

/**
 * Bridge for registry lookups that used to be {@code @ObjectHolder} fields.
 *
 * <p>NeoForge 1.21.1 dropped {@code @ObjectHolder} and made enchantments data-driven, so those
 * references cannot be resolved at class-init time any more. The mod's setup code installs the
 * resolvers here once the registries exist; until then lookups return null, matching the old
 * null-initialised fields.
 */
public final class LegacyRegistry {

    private static final Map<String, Function<ResourceLocation, Object>> RESOLVERS = new HashMap<>();
    private static Function<ResourceLocation, Object> enchantments = id -> null;

    private LegacyRegistry() {}

    /** Register the resolver for one of the mod's own registries (mna:shapes, mna:components, ...). */
    public static void bind(String registryName, Function<ResourceLocation, Object> resolver) {
        RESOLVERS.put(registryName, resolver);
    }

    /** Install the enchantment resolver, fed from a registry access once the server is up. */
    public static void bindEnchantments(Function<ResourceLocation, Object> resolver) {
        enchantments = resolver;
    }

    @SuppressWarnings("unchecked")
    public static <T> T mod(String registryName, String id) {
        Function<ResourceLocation, Object> resolver = RESOLVERS.get(registryName);
        return resolver == null ? null : (T) resolver.apply(ResourceLocation.parse(id));
    }

    @SuppressWarnings("unchecked")
    public static <T> T raw(String registryName, String id) {
        return (T) mod(registryName, id);
    }

    @SuppressWarnings("unchecked")
    public static <T> T enchantment(String id) {
        return (T) enchantments.apply(ResourceLocation.parse(id));
    }
}
