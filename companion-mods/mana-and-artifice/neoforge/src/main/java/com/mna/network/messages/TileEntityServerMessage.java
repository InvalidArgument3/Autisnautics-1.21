package com.mna.network.messages;

import net.minecraft.core.BlockPos;

public abstract class TileEntityServerMessage extends BaseServerMessage {
    protected BlockPos pos;

    protected TileEntityServerMessage(BlockPos pos) {
        this.pos = pos;
    }

    public final BlockPos getPosition() {
        return this.pos;
    }
}
