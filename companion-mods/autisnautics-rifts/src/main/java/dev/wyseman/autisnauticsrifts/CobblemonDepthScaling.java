package dev.wyseman.autisnauticsrifts;

import java.lang.reflect.Method;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Scales newly-spawned wild Cobblemon levels upward as players descend the
 * Autisnautics dimension stack (+10 levels on average per layer, with ±2 natural
 * variance, capped at level 100).
 *
 * <p>Uses cached reflection so {@code autisnautics-rifts} does not require Cobblemon
 * at compile time. Player-owned, NPC-owned, and already-loaded Pokémon are untouched.
 */
public final class CobblemonDepthScaling {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    private static final ResourceLocation COBBLEMON_ID = ResourceLocation.parse("cobblemon:pokemon");
    private static final String TAG_SCALED = "autisnautics_depth_scaled";
    private static final int MAX_COBBLEMON_LEVEL = 100;
    private static final int LEVEL_VARIANCE = 2;

    private static volatile boolean reflectionInit = false;
    private static Method getPokemonMethod;
    private static Method isWildMethod;
    private static Method isPlayerOwnedMethod;
    private static Method isNpcOwnedMethod;
    private static Method getOwnerUuidMethod;
    private static Method getLevelMethod;
    private static Method setLevelMethod;
    private static Method initMovesetMethod;
    private static Method healMethod;

    private CobblemonDepthScaling() {}

    private static void ensureInit() {
        if (reflectionInit) return;
        synchronized (CobblemonDepthScaling.class) {
            if (reflectionInit) return;
            try {
                if (ModList.get().isLoaded("cobblemon")) {
                    Class<?> entityCls = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity");
                    Class<?> pokemonCls = Class.forName("com.cobblemon.mod.common.pokemon.Pokemon");
                    getPokemonMethod = entityCls.getMethod("getPokemon");
                    isWildMethod = pokemonCls.getMethod("isWild");
                    isPlayerOwnedMethod = pokemonCls.getMethod("isPlayerOwned");
                    isNpcOwnedMethod = pokemonCls.getMethod("isNPCOwned");
                    getOwnerUuidMethod = pokemonCls.getMethod("getOwnerUUID");
                    getLevelMethod = pokemonCls.getMethod("getLevel");
                    setLevelMethod = pokemonCls.getMethod("setLevel", int.class);
                    initMovesetMethod = pokemonCls.getMethod("initializeMovesetFromDefault");
                    try {
                        healMethod = pokemonCls.getMethod("heal");
                    } catch (NoSuchMethodException ignored) {
                        healMethod = null;
                    }
                }
            } catch (Throwable t) {
                LOGGER.warn("[CobblemonDepthScaling] Failed to initialize Cobblemon reflection: {}", t.toString());
            } finally {
                reflectionInit = true;
            }
        }
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;

        int perLayer = RiftConfig.COBBLEMON_LEVELS_PER_DEPTH.get();
        if (perLayer <= 0) return;

        int depth = RiftDimensionDepth.of(event.getLevel());
        if (depth <= 0) return;

        Entity entity = event.getEntity();
        if (!COBBLEMON_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) return;
        if (entity.getPersistentData().getBoolean(TAG_SCALED)) return;

        ensureInit();
        if (getPokemonMethod == null || setLevelMethod == null) return;

        try {
            Object pokemon = getPokemonMethod.invoke(entity);
            if (pokemon == null) return;

            // Only scale wild Pokémon — never player-owned or NPC-owned Pokémon.
            if (!Boolean.TRUE.equals(isWildMethod.invoke(pokemon))) return;
            if (Boolean.TRUE.equals(isPlayerOwnedMethod.invoke(pokemon))) return;
            if (Boolean.TRUE.equals(isNpcOwnedMethod.invoke(pokemon))) return;
            if (getOwnerUuidMethod.invoke(pokemon) != null) return;

            int baseLevel = (Integer) getLevelMethod.invoke(pokemon);
            RandomSource rng = event.getLevel().getRandom();
            int jitter = rng.nextInt(-LEVEL_VARIANCE, LEVEL_VARIANCE + 1);
            int bonus = Math.max(0, depth * perLayer + jitter);
            int targetLevel = Math.min(MAX_COBBLEMON_LEVEL, Math.max(baseLevel, baseLevel + bonus));

            entity.getPersistentData().putBoolean(TAG_SCALED, true);
            if (targetLevel > baseLevel) {
                setLevelMethod.invoke(pokemon, targetLevel);
                if (initMovesetMethod != null) {
                    initMovesetMethod.invoke(pokemon);
                }
                if (healMethod != null) {
                    healMethod.invoke(pokemon);
                }
            }
        } catch (Throwable t) {
            LOGGER.debug("[CobblemonDepthScaling] Skipped scaling for {}: {}", entity.getUUID(), t.toString());
        }
    }
}
