package dev.wyseman.bossbarguard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Unit tests for {@link BossBarGuardPolicy}. */
public final class BossBarGuardPolicyTest {
    public static void main(String[] args) {
        testSyntheticKeyDistinctAndDeterministic();
        testSyntheticKeyNullSafe();
        testShouldSkipUpdatePresentVsMissing();
        testShouldSkipUpdateLogsOnceAndCaps();
        System.out.println("BossBarGuardPolicyTest ok");
    }

    private static void testSyntheticKeyDistinctAndDeterministic() {
        UUID entityUuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        UUID key1 = BossBarGuardPolicy.infernalBarKey(entityUuid);
        UUID key2 = BossBarGuardPolicy.infernalBarKey(entityUuid);
        assertTrue(key1 != null, "synthetic key must not be null");
        assertTrue(!entityUuid.equals(key1), "synthetic key must differ from entity UUID");
        assertTrue(key1.equals(key2), "synthetic key must be deterministic");

        UUID other = UUID.fromString("123e4567-e89b-12d3-a456-426614174001");
        assertTrue(!key1.equals(BossBarGuardPolicy.infernalBarKey(other)), "distinct entity UUIDs must map distinctly");
    }

    private static void testSyntheticKeyNullSafe() {
        assertTrue(BossBarGuardPolicy.infernalBarKey(null) == null, "null input must return null");
    }

    private static void testShouldSkipUpdatePresentVsMissing() {
        UUID present = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        Map<UUID, Object> events = new HashMap<>();
        events.put(present, new Object());

        Set<String> logged = new HashSet<>();
        List<String> warnings = new ArrayList<>();

        assertTrue(
            !BossBarGuardPolicy.shouldSkipUpdate(events, present, "updateProgress", logged, warnings::add),
            "present UUID must not be skipped"
        );
        assertTrue(warnings.isEmpty(), "present UUID must not log warning");

        assertTrue(
            BossBarGuardPolicy.shouldSkipUpdate(events, missing, "updateProgress", logged, warnings::add),
            "missing UUID must be skipped"
        );
        assertTrue(warnings.size() == 1, "missing UUID must log once");

        assertTrue(
            BossBarGuardPolicy.shouldSkipUpdate(null, missing, "updateName", logged, warnings::add),
            "null map must be skipped"
        );
        assertTrue(
            BossBarGuardPolicy.shouldSkipUpdate(events, null, "updateStyle", logged, warnings::add),
            "null UUID must be skipped"
        );
    }

    private static void testShouldSkipUpdateLogsOnceAndCaps() {
        Map<UUID, Object> empty = new HashMap<>();
        Set<String> logged = new HashSet<>();
        List<String> warnings = new ArrayList<>();

        UUID repeated = UUID.randomUUID();
        for (int i = 0; i < 10; i++) {
            assertTrue(
                BossBarGuardPolicy.shouldSkipUpdate(empty, repeated, "updateProgress", logged, warnings::add),
                "repeated missing update must be skipped"
            );
        }
        assertTrue(warnings.size() == 1, "repeated missing UUID+op must log only once");

        for (int i = 0; i < BossBarGuardPolicy.MAX_LOGGED_KEYS + 20; i++) {
            BossBarGuardPolicy.shouldSkipUpdate(empty, UUID.randomUUID(), "updateProgress", logged, warnings::add);
        }
        assertTrue(
            warnings.size() == BossBarGuardPolicy.MAX_LOGGED_KEYS,
            "warnings must be capped at MAX_LOGGED_KEYS, got " + warnings.size()
        );
    }

    private static void assertTrue(boolean cond, String message) {
        if (!cond) {
            throw new AssertionError(message);
        }
    }
}
