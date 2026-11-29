package com.mna.port.net;

import net.neoforged.fml.LogicalSide;

/**
 * Forge 1.20.1's {@code NetworkDirection}. NeoForge 1.21.1 has no direction type on the wire, so the
 * handlers' two uses - "which side received this" and "which way is this going" - are answered here.
 */
public enum Direction {

    PLAY_TO_CLIENT(LogicalSide.CLIENT),
    PLAY_TO_SERVER(LogicalSide.SERVER);

    private final LogicalSide receptionSide;

    Direction(LogicalSide receptionSide) {
        this.receptionSide = receptionSide;
    }

    public LogicalSide getReceptionSide() {
        return this.receptionSide;
    }

    public boolean isClientbound() {
        return this == PLAY_TO_CLIENT;
    }
}
