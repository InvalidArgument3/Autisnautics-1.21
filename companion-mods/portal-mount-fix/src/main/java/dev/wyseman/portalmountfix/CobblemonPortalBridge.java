package dev.wyseman.portalmountfix;

import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Reflection bridge for Cobblemon PokemonEntity dimension transfers through Immersive Portals.
 * <p>
 * When Immersive Portals clones a ridden vehicle across dimensions via
 * {@code EntityType.create + restoreFrom + oldVehicle.remove(CHANGED_DIMENSION)},
 * Cobblemon's {@code PokemonEntity.remove()} sees that {@code pokemon.state.entity == oldVehicle}
 * and resets the party Pokemon to {@code InactivePokemonState} (recalling it into its Pokeball).
 * <p>
 * Re-binding the live {@code Pokemon} instance onto {@code newVehicle} and updating
 * {@code SentOutState} to point at {@code newVehicle} BEFORE {@code oldVehicle.remove()} runs
 * keeps the party Pokemon alive, prevents Pokeball recall, and preserves the rider seamlessly.
 */
public final class CobblemonPortalBridge {
    private static volatile boolean initialized = false;
    private static Class<?> pokemonEntityClass;
    private static Class<?> pokemonClass;
    private static Class<?> activeStateClass;
    private static Class<?> sentOutStateClass;
    private static Method getPokemonMethod;
    private static Method setPokemonMethod;
    private static Method getStateMethod;
    private static Method setStateMethod;
    private static Method sentOutUpdateMethod;
    private static Constructor<?> sentOutCtor;

    private CobblemonPortalBridge() {}

    private static void ensureInit() {
        if (initialized) {
            return;
        }
        synchronized (CobblemonPortalBridge.class) {
            if (initialized) {
                return;
            }
            try {
                if (ModList.get().isLoaded("cobblemon")) {
                    pokemonEntityClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity");
                    pokemonClass = Class.forName("com.cobblemon.mod.common.pokemon.Pokemon");
                    activeStateClass = Class.forName("com.cobblemon.mod.common.pokemon.activestate.ActivePokemonState");
                    sentOutStateClass = Class.forName("com.cobblemon.mod.common.pokemon.activestate.SentOutState");
                    Class<?> pokemonStateClass = Class.forName("com.cobblemon.mod.common.pokemon.activestate.PokemonState");

                    getPokemonMethod = pokemonEntityClass.getMethod("getPokemon");
                    setPokemonMethod = pokemonEntityClass.getMethod("setPokemon", pokemonClass);
                    getStateMethod = pokemonClass.getMethod("getState");
                    setStateMethod = pokemonClass.getMethod("setState", pokemonStateClass);
                    sentOutUpdateMethod = sentOutStateClass.getMethod("update", pokemonEntityClass);
                    sentOutCtor = sentOutStateClass.getConstructor(pokemonEntityClass);
                }
            } catch (Throwable t) {
                PortalMountFixMod.LOGGER.warn("Failed initializing Cobblemon portal bridge: {}", t.toString());
                pokemonEntityClass = null;
            } finally {
                initialized = true;
            }
        }
    }

    public static void transferLivePokemon(Entity oldVehicle, Entity newVehicle) {
        ensureInit();
        if (pokemonEntityClass == null || oldVehicle == null || newVehicle == null) {
            return;
        }
        if (!pokemonEntityClass.isInstance(oldVehicle) || !pokemonEntityClass.isInstance(newVehicle)) {
            return;
        }
        try {
            Object livePokemon = getPokemonMethod.invoke(oldVehicle);
            if (livePokemon == null) {
                return;
            }
            setPokemonMethod.invoke(newVehicle, livePokemon);
            Object state = getStateMethod.invoke(livePokemon);
            if (sentOutStateClass.isInstance(state)) {
                sentOutUpdateMethod.invoke(state, newVehicle);
            } else if (activeStateClass.isInstance(state)) {
                Object newState = sentOutCtor.newInstance(newVehicle);
                setStateMethod.invoke(livePokemon, newState);
            }
        } catch (Throwable t) {
            PortalMountFixMod.LOGGER.warn("Failed transferring live Cobblemon Pokemon across portal: {}", t.toString());
        }
    }
}
