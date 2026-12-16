package dev.wyseman.autisnauticsclientperf;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/** EMI 1.1.24 loads this helper with its mixin plugin, before ordinary mixins can target it. */
final class EmiTransformationCache {
    private EmiTransformationCache() {}

    // Common setup is serialized and precedes the first reload and ModernFix audit.
    @SuppressWarnings("unchecked")
    static void install() {
        try {
            var helper = Class.forName("dev.emi.emi.mixinsupport.EmiMixinTransformation");
            var field = helper.getDeclaredField("cache");
            field.setAccessible(true);
            var original = (Map<String, Set<String>>) field.get(null);
            var cache = new Cache();
            original.forEach((name, values) -> cache.computeIfAbsent(name, k -> values));
            field.set(null, cache);
            AutisnauticsClientPerfMod.LOGGER.info("Installed concurrent EMI transformation cache with {} entries", cache.size());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot protect EMI transformation cache during ModernFix audit", e);
        }
    }

    // exposeSinners populates each set after computeIfAbsent returns. Both the
    // outer map and these live sets can be traversed concurrently by preach.
    private static final class Cache extends ConcurrentHashMap<String, Set<String>> {
        @Override
        public Set<String> computeIfAbsent(String key, Function<? super String, ? extends Set<String>> factory) {
            return super.computeIfAbsent(key, k -> {
                Set<String> values = ConcurrentHashMap.newKeySet();
                values.addAll(factory.apply(k));
                return values;
            });
        }
    }
}
