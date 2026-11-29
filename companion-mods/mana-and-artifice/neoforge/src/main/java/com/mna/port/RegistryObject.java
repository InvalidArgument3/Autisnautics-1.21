package com.mna.port;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Stand-in for Forge 1.20.1's {@code RegistryObject}, backed by a NeoForge {@link DeferredHolder}.
 *
 * <p>The mod uses {@code RegistryObject} in ~1350 places and only ever through get/getId/isPresent/
 * getKey/ifPresent/map/stream, so keeping that API on a thin wrapper avoids rewriting the whole
 * registration surface into {@code DeferredHolder} generics.
 */
public class RegistryObject<T> implements Supplier<T> {

    private final DeferredHolder<?, ?> holder;

    private RegistryObject(DeferredHolder<?, ?> holder) {
        this.holder = holder;
    }

    public static <T> RegistryObject<T> of(DeferredHolder<?, ?> holder) {
        return new RegistryObject<>(holder);
    }

    @Override
    @SuppressWarnings("unchecked")
    public T get() {
        return (T) holder.get();
    }

    public boolean isPresent() {
        return holder.isBound();
    }

    public ResourceLocation getId() {
        return holder.getKey().location();
    }

    @SuppressWarnings("unchecked")
    public ResourceKey<T> getKey() {
        return (ResourceKey<T>) holder.getKey();
    }

    @SuppressWarnings("unchecked")
    public Holder<T> asHolder() {
        return (Holder<T>) holder;
    }

    public void ifPresent(Consumer<? super T> consumer) {
        if (isPresent()) {
            consumer.accept(get());
        }
    }

    public <U> Optional<U> map(Function<? super T, ? extends U> mapper) {
        return isPresent() ? Optional.ofNullable(mapper.apply(get())) : Optional.empty();
    }

    public Stream<T> stream() {
        return isPresent() ? Stream.of(get()) : Stream.empty();
    }

    /** For code that needs the underlying NeoForge holder. */
    public DeferredHolder<?, ?> unwrap() {
        return holder;
    }

    @Override
    public String toString() {
        return "RegistryObject[" + (isPresent() ? getId() : "unbound") + "]";
    }
}
