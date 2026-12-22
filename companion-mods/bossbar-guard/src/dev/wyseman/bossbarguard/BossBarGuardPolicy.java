package dev.wyseman.bossbarguard;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pure policy for boss-bar UUID isolation and missing-entry update guards.
 *
 * <p>Infernal Mobs reflects {@code BossHealthOverlay.events} and stores its
 * crosshair health bar under {@code entity.getUUID()}, removing that key when
 * the crosshair moves away or the retain timer expires. Bosses whose server
 * {@code BossEvent} also uses {@code entity.getUUID()} (such as Iron's
 * Spellbooks {@code FireBossEntity} and {@code DeadKingBoss}) lose their entry
 * in {@code BossHealthOverlay.events}; the next server {@code UpdateProgress}
 * packet then throws {@code NullPointerException} at
 * {@code BossHealthOverlay$1.updateProgress} and disconnects the client.
 */
public final class BossBarGuardPolicy {
    private static final Logger LOGGER = LoggerFactory.getLogger("BossBarGuard");
    private static final long INFERNAL_MASK_MSB = 0x494E4645524E414CL; // "INFERNAL"
    private static final long INFERNAL_MASK_LSB = 0x424F535342415201L; // "BOSSBAR\1"
    static final int MAX_LOGGED_KEYS = 64;

    private static final Set<String> LOGGED_MISSING = ConcurrentHashMap.newKeySet();

    private BossBarGuardPolicy() {}

    /**
     * Derives a deterministic synthetic boss-bar UUID for Infernal Mobs so its
     * client-side overlay entry never collides with or deletes a server-owned
     * {@code BossEvent} keyed by {@code entity.getUUID()}.
     */
    public static UUID infernalBarKey(UUID entityUuid) {
        if (entityUuid == null) {
            return null;
        }
        return new UUID(
            entityUuid.getMostSignificantBits() ^ INFERNAL_MASK_MSB,
            entityUuid.getLeastSignificantBits() ^ INFERNAL_MASK_LSB
        );
    }

    /**
     * Returns {@code true} when {@code BossHealthOverlay$1} has no active entry
     * for {@code id} and should drop the update packet instead of throwing NPE.
     */
    public static boolean shouldSkipUpdate(Map<UUID, ?> events, UUID id, String operation) {
        return shouldSkipUpdate(events, id, operation, LOGGED_MISSING, LOGGER::warn);
    }

    static boolean shouldSkipUpdate(
        Map<UUID, ?> events,
        UUID id,
        String operation,
        Set<String> loggedKeys,
        Consumer<String> warnSink
    ) {
        if (events != null && id != null && events.get(id) != null) {
            return false;
        }
        String key = operation + ":" + id;
        if (loggedKeys.size() < MAX_LOGGED_KEYS && loggedKeys.add(key)) {
            warnSink.accept(
                "[BossBarGuard] Ignoring clientbound boss_event " + operation
                    + " for unknown boss bar UUID " + id
                    + " (prevented BossHealthOverlay NPE disconnect)"
            );
        }
        return true;
    }
}
