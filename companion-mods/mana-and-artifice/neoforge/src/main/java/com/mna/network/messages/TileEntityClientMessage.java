package com.mna.network.messages;

import net.minecraft.core.BlockPos;

public abstract class TileEntityClientMessage extends BaseClientMessage {
    protected BlockPos pos;

    protected TileEntityClientMessage(BlockPos pos) {
        this.pos = pos;
    }

    public final BlockPos getPosition() {
        return this.pos;
    }
}
