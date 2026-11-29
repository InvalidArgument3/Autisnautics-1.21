package com.mna.port.net;

import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Forge 1.20.1's {@code NetworkEvent.Context}, backed by a NeoForge {@link IPayloadContext}.
 *
 * <p>The mod's message handlers were written against {@code getDirection()},
 * {@code setPacketHandled(...)} and {@code enqueueWork(...)}; those three calls keep working here.
 */
public final class Context {

    private final IPayloadContext delegate;
    private final Direction direction;
    private boolean packetHandled;

    public Context(IPayloadContext delegate) {
        this.delegate = delegate;
        this.direction = delegate.flow().isClientbound() ? Direction.PLAY_TO_CLIENT : Direction.PLAY_TO_SERVER;
    }

    public Direction getDirection() {
        return this.direction;
    }

    public LogicalSide getReceptionSide() {
        return this.direction.getReceptionSide();
    }

    public void setPacketHandled(boolean handled) {
        this.packetHandled = handled;
    }

    public boolean isPacketHandled() {
        return this.packetHandled;
    }

    public void enqueueWork(Runnable runnable) {
        this.delegate.enqueueWork(runnable);
    }

    /** 1.20.1's {@code Context#getSender()}. */
    public net.minecraft.server.level.ServerPlayer getSender() {
        return this.delegate.player() instanceof net.minecraft.server.level.ServerPlayer serverPlayer ? serverPlayer : null;
    }

    public IPayloadContext unwrap() {
        return this.delegate;
    }
}
