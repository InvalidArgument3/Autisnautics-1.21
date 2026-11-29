package com.mna.port.capabilities;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * LazyOptional-shaped view over a nullable value.
 *
 * <p>NeoForge 1.21.1 replaced the Forge capability plumbing with nullable capability instances
 * (see docs/neoforge-1.21.1/inventories-capabilities.md), so {@code getCapability} calls now return
 * the capability itself or null. M&A reads these through ~500 {@code .orElse/.ifPresent/.map}
 * chains; this adapter keeps those call sites intact while the provider layer moves to attachments.
 * It never invokes a consumer for a null value, matching LazyOptional's contract.
 */
public final class Opt<T> {

    private static final Opt<?> EMPTY = new Opt<>(null);

    private final T value;

    private Opt(T value) {
        this.value = value;
    }

    public static <T> Opt<T> of(T value) {
        return value == null ? empty() : new Opt<>(value);
    }

    public static <T> Opt<T> ofNullable(T value) {
        return of(value);
    }

    @SuppressWarnings("unchecked")
    public static <T> Opt<T> empty() {
        return (Opt<T>) EMPTY;
    }

    public T orElse(T other) {
        return value != null ? value : other;
    }

    public T orElseGet(Supplier<? extends T> other) {
        return value != null ? value : other.get();
    }

    public <X extends Throwable> T orElseThrow(Supplier<? extends X> exceptionSupplier) throws X {
        if (value == null) {
            throw exceptionSupplier.get();
        }
        return value;
    }

    public void ifPresent(Consumer<? super T> consumer) {
        if (value != null) {
            consumer.accept(value);
        }
    }

    public boolean isEmpty() {
        return value == null;
    }

    public boolean isPresent() {
        return value != null;
    }

    /** LazyOptional#resolve: return a non-empty Opt, or blow up if absent. */
    public Opt<T> resolve() {
        if (value == null) {
            throw new IllegalStateException("capability not present");
        }
        return this;
    }

    public static <T> Opt<T> lazyEmpty() {
        return empty();
    }

    /** Some 1.20.1 call sites did {@code opt.resolve().get()}. */
    public T get() {
        if (value == null) {
            throw new IllegalStateException("capability not present");
        }
        return value;
    }

    public Optional<T> asOptional() {
        return Optional.ofNullable(value);
    }

    public Stream<T> stream() {
        return value == null ? Stream.empty() : Stream.of(value);
    }

    /** LazyOptional#map returns a LazyOptional; callers chain on it, so mirror that. */
    public <U> Opt<U> map(Function<? super T, ? extends U> mapper) {
        return value == null ? empty() : Opt.of(mapper.apply(value));
    }

    @SuppressWarnings("unchecked")
    public <U> Opt<U> cast() {
        return (Opt<U>) this;
    }

    public Opt<T> filter(java.util.function.Predicate<? super T> predicate) {
        return value != null && predicate.test(value) ? this : empty();
    }
}
