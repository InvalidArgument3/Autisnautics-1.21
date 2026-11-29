package com.mna.port;

import java.util.Collection;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;

/**
 * Stand-in for Forge 1.20.1's {@code DeferredRegister}, delegating to NeoForge's and handing back
 * {@link RegistryObject}s so the mod's 1.20.1-shaped registration code keeps compiling.
 */
public final class DeferredRegister<T> {

    private final net.neoforged.neoforge.registries.DeferredRegister<T> delegate;

    private DeferredRegister(net.neoforged.neoforge.registries.DeferredRegister<T> delegate) {
        this.delegate = delegate;
    }

    public static <B> DeferredRegister<B> create(Registry<B> registry, String modid) {
        return new DeferredRegister<>(net.neoforged.neoforge.registries.DeferredRegister.create(registry, modid));
    }

    public static <B> DeferredRegister<B> create(ResourceKey<? extends Registry<B>> key, String modid) {
        return new DeferredRegister<>(net.neoforged.neoforge.registries.DeferredRegister.create(key, modid));
    }

    public static <B> DeferredRegister<B> create(ResourceLocation registryName, String modid) {
        return new DeferredRegister<>(net.neoforged.neoforge.registries.DeferredRegister.create(
                ResourceKey.createRegistryKey(registryName), modid));
    }

    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier) {
        return RegistryObject.of(delegate.register(name, supplier));
    }

    public RegistryObject<T> register(String name, Function<ResourceLocation, ? extends T> factory) {
        return RegistryObject.of(delegate.register(name, factory));
    }

    /** 1.20.1 Forge's way of attaching the register to an event bus. */
    public void register(IEventBus bus) {
        delegate.register(bus);
    }

    public Collection<RegistryObject<T>> getEntries() {
        Collection<RegistryObject<T>> out = new java.util.ArrayList<>();
        for (net.neoforged.neoforge.registries.DeferredHolder<?, ?> holder : delegate.getEntries()) {
            out.add(RegistryObject.of(holder));
        }
        return out;
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return delegate.getRegistryKey();
    }

    /** The live registry once the register ran (NeoForge creates custom registries on demand). */
    public Registry<T> getRegistry() {
        return delegate.getRegistry().get();
    }

    public MnaRegistry<T> asMnaRegistry(java.util.function.Function<ResourceLocation, T> missingFactory) {
        return new MnaRegistry<>(this::getRegistry, missingFactory);
    }

    public net.neoforged.neoforge.registries.DeferredRegister<T> unwrap() {
        return delegate;
    }
}
