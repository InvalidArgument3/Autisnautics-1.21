package com.mna.port;

import java.util.Collection;
import java.util.Iterator;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Stand-in for Forge 1.20.1's {@code IForgeRegistry}, over a NeoForge {@link Registry}.
 *
 * <p>The registry is resolved lazily: the mod looks its own registries up during {@code RegisterEvent}
 * (e.g. registering construct tasks), which is before the backing {@code Registry} instance exists.
 */
public class MnaRegistry<T> implements Iterable<T> {

    private final Supplier<Registry<T>> registry;

    private final Function<ResourceLocation, T> missingFactory;

    public MnaRegistry(Supplier<Registry<T>> registry, Function<ResourceLocation, T> missingFactory) {
        this.registry = registry;
        this.missingFactory = missingFactory;
    }

    public T getValue(ResourceLocation id) {
        Registry<T> backing = this.registry.get();
        if (backing == null) {
            return this.missingFactory == null ? null : this.missingFactory.apply(id);
        }
        T value = backing.get(id);
        if (value == null && this.missingFactory != null) {
            value = this.missingFactory.apply(id);
            if (value != null && backing instanceof net.minecraft.core.WritableRegistry<T> writable) {
                writable.register(net.minecraft.resources.ResourceKey.create(backing.key(), id), value,
                        net.minecraft.core.RegistrationInfo.BUILT_IN);
            }
        }
        return value;
    }

    public ResourceLocation getKey(T value) {
        Registry<T> backing = this.registry.get();
        return backing == null ? null : backing.getKey(value);
    }

    public Set<ResourceLocation> getKeys() {
        Registry<T> backing = this.registry.get();
        return backing == null ? Set.of() : backing.keySet();
    }

    public Collection<T> getValues() {
        Registry<T> backing = this.registry.get();
        return backing == null ? java.util.List.of() : backing.stream().toList();
    }

    public boolean containsKey(ResourceLocation id) {
        Registry<T> backing = this.registry.get();
        return backing != null && backing.containsKey(id);
    }

    /** The registry's own key, needed by RegisterEvent based custom-registry setup. */
    public ResourceKey<? extends Registry<T>> key() {
        Registry<T> backing = this.registry.get();
        return backing == null ? null : backing.key();
    }

    /** id -> value view, used by the faction and construct-task iterators. */
    public java.util.Set<java.util.Map.Entry<ResourceKey<T>, T>> entrySet() {
        Registry<T> backing = this.registry.get();
        if (backing == null) {
            return java.util.Set.of();
        }
        return backing.entrySet();
    }

    public Registry<T> unwrap() {
        return this.registry.get();
    }

    @Override
    public Iterator<T> iterator() {
        Registry<T> backing = this.registry.get();
        return backing == null ? java.util.Collections.emptyIterator() : backing.iterator();
    }
}
