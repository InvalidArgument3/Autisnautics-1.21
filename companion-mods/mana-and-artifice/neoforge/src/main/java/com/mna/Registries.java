package com.mna;

import com.mna.api.entities.construct.ai.ConstructTask;
import com.mna.api.faction.IFaction;
import com.mna.api.rituals.RitualEffect;
import com.mna.api.spells.parts.Modifier;
import com.mna.api.spells.parts.Shape;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.api.tools.RLoc;
import com.mna.factions.NoneFaction;
import com.mna.port.DeferredRegister;
import com.mna.port.LegacyRegistry;
import com.mna.port.MnaRegistry;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;

/**
 * M&A's own registries (spell shapes, components, modifiers, rituals, construct tasks, factions).
 *
 * <p>1.20.1 built them with {@code RegistryBuilder}/{@code NewRegistryEvent}/{@code IForgeRegistry}.
 * In NeoForge 1.21.1 a custom registry has to be created explicitly through
 * {@code DeferredRegister#makeRegistry} (which hooks {@code NewRegistryEvent} itself) before its
 * entries are registered, so {@link #register(IEventBus)} does both, in that order.
 */
public final class Registries {

    public static final DeferredRegister<Shape> SHAPES =
            DeferredRegister.create(ResourceKey.createRegistryKey(RLoc.create("shapes")), "mna");
    public static final DeferredRegister<SpellEffect> COMPONENTS =
            DeferredRegister.create(ResourceKey.createRegistryKey(RLoc.create("components")), "mna");
    public static final DeferredRegister<Modifier> MODIFIERS =
            DeferredRegister.create(ResourceKey.createRegistryKey(RLoc.create("modifiers")), "mna");
    public static final DeferredRegister<RitualEffect> RITUAL_EFFECTS =
            DeferredRegister.create(ResourceKey.createRegistryKey(RLoc.create("ritual-effects")), "mna");
    public static final DeferredRegister<ConstructTask> CONSTRUCT_TASKS =
            DeferredRegister.create(ResourceKey.createRegistryKey(RLoc.create("construct_task")), "mna");
    public static final DeferredRegister<IFaction> FACTIONS =
            DeferredRegister.create(ResourceKey.createRegistryKey(RLoc.create("factions")), "mna");

    public static final Supplier<MnaRegistry<Shape>> Shape =
            bind("mna:shapes", SHAPES, id -> new com.mna.api.spells.parts.Shape.PhantomShape());
    public static final Supplier<MnaRegistry<SpellEffect>> SpellEffect =
            bind("mna:components", COMPONENTS, id -> new com.mna.api.spells.parts.SpellEffect.PhantomComponent());
    public static final Supplier<MnaRegistry<Modifier>> Modifier =
            bind("mna:modifiers", MODIFIERS, id -> new com.mna.api.spells.parts.Modifier.PhantomModifier());
    public static final Supplier<MnaRegistry<RitualEffect>> RitualEffect =
            bind("mna:ritual-effects", RITUAL_EFFECTS, id -> new com.mna.api.rituals.RitualEffect.PhantomRitualEffect(id));
    public static final Supplier<MnaRegistry<ConstructTask>> ConstructTasks =
            bind("mna:construct_task", CONSTRUCT_TASKS, id -> new com.mna.api.entities.construct.ai.ConstructTask.PhantomTask());
    public static final Supplier<MnaRegistry<IFaction>> Factions =
            bind("mna:factions", FACTIONS, id -> new NoneFaction(id));

    private Registries() {}

    public static void register(IEventBus modBus) {
        // create the registries first (makeRegistry hooks NewRegistryEvent on the mod bus) ...
        SHAPES.unwrap().makeRegistry(builder -> builder.sync(false));
        COMPONENTS.unwrap().makeRegistry(builder -> builder.sync(false));
        MODIFIERS.unwrap().makeRegistry(builder -> builder.sync(false));
        RITUAL_EFFECTS.unwrap().makeRegistry(builder -> builder.sync(false));
        CONSTRUCT_TASKS.unwrap().makeRegistry(builder -> builder.sync(false));
        FACTIONS.unwrap().makeRegistry(builder -> builder.sync(false));
        // ... then the entries
        SHAPES.register(modBus);
        COMPONENTS.register(modBus);
        MODIFIERS.register(modBus);
        RITUAL_EFFECTS.register(modBus);
        CONSTRUCT_TASKS.register(modBus);
        FACTIONS.register(modBus);
        ManaAndArtifice.LOGGER.info("Finished registering registries!");
    }

    private static <T> Supplier<MnaRegistry<T>> bind(String registryName, DeferredRegister<T> register,
                                                     Function<ResourceLocation, T> missingFactory) {
        // LegacyRegistry is what the @ObjectHolder-derived static fields resolve through; the lookup
        // runs at call time, so binding before the registry exists is fine.
        LegacyRegistry.bind(registryName, id -> register.getRegistry().get(id));
        return () -> register.asMnaRegistry(missingFactory);
    }
}
