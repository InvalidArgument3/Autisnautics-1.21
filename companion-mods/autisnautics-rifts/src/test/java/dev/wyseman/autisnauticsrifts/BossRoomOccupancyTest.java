package dev.wyseman.autisnauticsrifts;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossRoomOccupancyTest {
    private record Boss(String name, boolean partner, int age) {}

    private static final Boss ORIGINAL = new Boss("original", false, 10);
    private static final Boss PARTNER = new Boss("partner", true, 500);
    private static final Boss PARTNER_2 = new Boss("partner2", true, 20);

    private static List<Boss> surplus(List<Boss> room, Boss newcomer, boolean sealed, int cap, boolean altar) {
        return BossRoomOccupancy.surplus(room, newcomer, Boss::partner, Boss::age, sealed, cap, altar);
    }

    @Test void originalReplacesThePartnerWhicheverLoadsLast() {
        List<Boss> room = List.of(PARTNER, ORIGINAL);
        for (boolean altar : new boolean[]{false, true}) {
            assertEquals(List.of(PARTNER), surplus(room, ORIGINAL, true, 1, altar));
            assertEquals(List.of(PARTNER), surplus(room, PARTNER, true, 1, altar));
        }
    }

    @Test void lonePartnerIsNeverRemoved() {
        assertEquals(List.of(), surplus(List.of(PARTNER), PARTNER, true, 1, false));
        assertEquals(List.of(), surplus(List.of(PARTNER), PARTNER, true, 1, true));
    }

    @Test void partnersWithoutAnOriginalKeepExactlyOne() {
        assertEquals(List.of(PARTNER_2), surplus(List.of(PARTNER_2, PARTNER), PARTNER_2, true, 5, false));
        assertEquals(List.of(PARTNER_2), surplus(List.of(PARTNER_2, PARTNER), PARTNER, true, 5, false));
    }

    @Test void partnersAreRemovedEvenWhenTheOldCapAllowsThem() {
        assertEquals(List.of(PARTNER, PARTNER_2),
            surplus(List.of(PARTNER, ORIGINAL, PARTNER_2), ORIGINAL, true, 3, false));
    }

    @Test void openedRiftKeepsItsPartnersWithinTheCap() {
        assertEquals(List.of(), surplus(List.of(ORIGINAL, PARTNER), PARTNER, false, 2, false));
    }

    @Test void untaggedDuplicateStillLeavesAndAltarSummonStillWins() {
        Boss second = new Boss("second", false, 0);
        assertEquals(List.of(second), surplus(List.of(ORIGINAL, second), second, true, 1, false));
        assertEquals(List.of(ORIGINAL), surplus(List.of(ORIGINAL, second), second, true, 1, true));
    }

    @Test void repeatingTheCheckChangesNothing() {
        List<Boss> room = new ArrayList<>(List.of(PARTNER, PARTNER_2, ORIGINAL));
        room.removeAll(surplus(room, ORIGINAL, true, 1, false));
        assertEquals(List.of(ORIGINAL), room);
        assertEquals(List.of(), surplus(room, ORIGINAL, true, 1, false));
    }
}
