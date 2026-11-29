package com.mna.port;

import java.util.function.Supplier;
import net.neoforged.neoforge.common.util.Lazy;

/**
 * Forge 1.20.1's {@code NonNullLazy} is {@code net.neoforged.neoforge.common.util.Lazy} in 1.21.1.
 * Same contract: a supplier that is evaluated at most once.
 */
public final class NonNullLazy<T> implements Supplier<T> {

    private final Lazy<T> delegate;

    private NonNullLazy(Supplier<? extends T> supplier) {
        @SuppressWarnings("unchecked")
        Lazy<T> l = Lazy.of((Supplier<T>) supplier);
        this.delegate = l;
    }

    public static <T> NonNullLazy<T> of(Supplier<? extends T> supplier) {
        return new NonNullLazy<>(supplier);
    }

    public static <T> NonNullLazy<T> of(T value) {
        return new NonNullLazy<>(() -> value);
    }

    @Override
    public T get() {
        return delegate.get();
    }
}
