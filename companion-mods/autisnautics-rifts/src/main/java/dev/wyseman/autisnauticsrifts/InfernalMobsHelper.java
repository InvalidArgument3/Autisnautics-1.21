package dev.wyseman.autisnauticsrifts;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reflection helper to apply AtomicStryker's Infernal Mobs affixes and scaling
 * to Rift Bosses and the Ender Dragon at a given prestige level without requiring
 * a compile-time dependency on Infernal Mobs.
 */
public final class InfernalMobsHelper {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    public static final String TAG_PRESTIGE_LEVEL = "autisnautics_prestige_level";
    private static final ResourceLocation MOD_HEALTH_ID =
        ResourceLocation.fromNamespaceAndPath(AutisnauticsRifts.MOD_ID, "prestige_health");
    private static final ResourceLocation MOD_DAMAGE_ID =
        ResourceLocation.fromNamespaceAndPath(AutisnauticsRifts.MOD_ID, "prestige_damage");

    private static volatile boolean reflectionInit = false;
    private static Method instanceMethod;
    private static Method addModifiersByStringMethod;
    private static Method getModifiersMethod;
    private static Field mobModsField;

    private InfernalMobsHelper() {}

    private static void ensureInit() {
        if (reflectionInit) return;
        synchronized (InfernalMobsHelper.class) {
            if (reflectionInit) return;
            try {
                if (ModList.get().isLoaded("infernalmobs")) {
                    Class<?> coreClass = Class.forName("atomicstryker.infernalmobs.common.InfernalMobsCore");
                    instanceMethod = coreClass.getMethod("instance");
                    addModifiersByStringMethod = coreClass.getMethod("addEntityModifiersByString", LivingEntity.class, String.class);
                    getModifiersMethod = coreClass.getMethod("getMobModifiers", LivingEntity.class);
                    mobModsField = coreClass.getDeclaredField("mobMods");
                    mobModsField.setAccessible(true);
                }
            } catch (Throwable t) {
                LOGGER.warn("[RiftPrestige] Failed to initialize Infernal Mobs reflection: {}", t.toString());
            } finally {
                reflectionInit = true;
            }
        }
    }

    /**
     * Applies Infernal Mobs affixes and prestige stat scaling to a boss entity.
     * Idempotent per prestige level so reloaded entities are never double-buffed.
     */
    public static void applyBossPrestige(LivingEntity boss, int prestigeLevel) {
        if (boss == null || prestigeLevel <= 0 || boss.level().isClientSide()) return;
        int already = boss.getPersistentData().getInt(TAG_PRESTIGE_LEVEL);
        if (already >= prestigeLevel) return;
        boss.getPersistentData().putInt(TAG_PRESTIGE_LEVEL, prestigeLevel);

        // 1. Apply Infernal Mobs affixes scaling with prestigeLevel (3 affixes at lvl 1, +1 per kill)
        applyInfernalAffixes(boss, prestigeLevel);

        // 2. Apply bounded attribute scaling (+25% max health, +15% attack damage per dragon kill)
        AttributeInstance maxHp = boss.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.removeModifier(MOD_HEALTH_ID);
            maxHp.addPermanentModifier(new AttributeModifier(
                MOD_HEALTH_ID,
                0.25 * prestigeLevel,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
            boss.setHealth(boss.getMaxHealth());
        }

        AttributeInstance atk = boss.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.removeModifier(MOD_DAMAGE_ID);
            atk.addPermanentModifier(new AttributeModifier(
                MOD_DAMAGE_ID,
                0.15 * prestigeLevel,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private static void applyInfernalAffixes(LivingEntity boss, int prestigeLevel) {
        ensureInit();
        if (instanceMethod == null || addModifiersByStringMethod == null || mobModsField == null) {
            return;
        }
        try {
            Object core = instanceMethod.invoke(null);
            if (core == null) return;
            if (getModifiersMethod != null && getModifiersMethod.invoke(null, boss) != null) {
                return;
            }
            @SuppressWarnings("unchecked")
            List<Class<?>> rawMods = (List<Class<?>>) mobModsField.get(core);
            if (rawMods == null || rawMods.isEmpty()) return;

            List<String> names = new ArrayList<>();
            boolean isDragon = boss instanceof EnderDragon;
            for (Class<?> cls : rawMods) {
                try {
                    Object modObj = cls.getConstructor().newInstance();
                    Method getModName = cls.getMethod("getModName");
                    Object nameObj = getModName.invoke(modObj);
                    if (nameObj instanceof String name && !name.isBlank()) {
                        // Skip 1UP on EnderDragon to avoid phase/health desync edge cases.
                        if (isDragon && name.equalsIgnoreCase("1UP")) {
                            continue;
                        }
                        // Skip teleport/launch affixes on bosses (issue #352): Ender/Ninja
                        // negate damage and teleport the boss (toward attacker or up to
                        // +-32 blocks) out of its sealed rift arena, losing target and
                        // tripping the party-wipe reset into a heal loop; Blastoff (displayed
                        // "trolling") launches challengers away on the same 15s cadence.
                        // Bosses must stay in the room and take damage to be killable.
                        if (name.equalsIgnoreCase("Ender") || name.equalsIgnoreCase("Ninja")
                                || name.equalsIgnoreCase("Blastoff")) {
                            continue;
                        }
                        names.add(name.trim());
                    }
                } catch (Throwable ignored) {
                }
            }
            if (names.isEmpty()) return;

            RandomSource rng = boss.getRandom();
            for (int i = names.size() - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                Collections.swap(names, i, j);
            }

            int affixCount = Math.min(names.size(), 2 + prestigeLevel);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < affixCount; i++) {
                if (i > 0) sb.append(' ');
                sb.append(names.get(i));
            }
            addModifiersByStringMethod.invoke(core, boss, sb.toString());
            LOGGER.info("[RiftPrestige] Applied Infernal Tier {} ({} affixes: {}) to {}",
                prestigeLevel, affixCount, sb, boss.getName().getString());
        } catch (Throwable t) {
            LOGGER.warn("[RiftPrestige] Failed to apply Infernal affixes to {}: {}",
                boss.getName().getString(), t.toString());
        }
    }
}
