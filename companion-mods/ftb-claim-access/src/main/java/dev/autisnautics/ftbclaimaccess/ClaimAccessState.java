package dev.autisnautics.ftbclaimaccess;

import static xaero.pac.common.player.config.PlayerConfigConstants.ALLIES_EXCEPTION_ID;
import static xaero.pac.common.player.config.PlayerConfigConstants.PARTY_EXCEPTION_ID;

record ClaimAccessState(String value, boolean editable) {
    String nextValue() {
        if (!editable) {
            return null;
        }
        if (PARTY_EXCEPTION_ID.equals(value)) {
            return ALLIES_EXCEPTION_ID;
        }
        if (ALLIES_EXCEPTION_ID.equals(value)) {
            return PARTY_EXCEPTION_ID;
        }
        return null;
    }
}
