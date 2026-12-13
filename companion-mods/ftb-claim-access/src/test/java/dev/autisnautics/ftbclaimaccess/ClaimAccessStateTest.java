package dev.autisnautics.ftbclaimaccess;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClaimAccessStateTest {
    @ParameterizedTest
    @CsvSource({"P, A", "A, P"})
    void togglesBetweenPartyAndAllies(String current, String next) {
        assertEquals(next, new ClaimAccessState(current, true).nextValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"P", "A", "E", "N", "trusted_players"})
    void leavesLockedSettingsAlone(String current) {
        assertNull(new ClaimAccessState(current, false).nextValue());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"E", "N", "trusted_players"})
    void leavesOtherGroupsAndUnsyncedValuesAlone(String current) {
        assertNull(new ClaimAccessState(current, true).nextValue());
    }
}
