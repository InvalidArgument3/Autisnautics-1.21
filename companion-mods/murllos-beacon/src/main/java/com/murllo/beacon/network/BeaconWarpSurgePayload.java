package com.murllo.beacon.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Broadcast server->client whenever a player warps between connected beacons,
 * triggering either the sky-bridge lightning surge ({@link #MODE_BRIDGE}) or the
 * Dimensional Rift departure/arrival lightning burst ({@link #MODE_RIFT_DEPART},
 * {@link #MODE_RIFT_ARRIVE}, {@link #MODE_RIFT_BOTH}).
 */
public record BeaconWarpSurgePayload(
    String dimensionId,
    int mode,
    BlockPos fromPos,
    BlockPos toPos,
    int colorRgb,
    double fromX, double fromY, double fromZ,
    double fromUpX, double fromUpY, double fromUpZ,
    double fromRiftHeight,
    double toX, double toY, double toZ,
    double toUpX, double toUpY, double toUpZ,
    double toRiftHeight
) implements CustomPacketPayload {
    public static final int MODE_BRIDGE = 0;
    public static final int MODE_RIFT_DEPART = 1;
    public static final int MODE_RIFT_ARRIVE = 2;
    public static final int MODE_RIFT_BOTH = 3;

    public static final CustomPacketPayload.Type<BeaconWarpSurgePayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "beacon_warp_surge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BeaconWarpSurgePayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeUtf(p.dimensionId(), 256);
            buf.writeVarInt(p.mode());
            buf.writeBlockPos(p.fromPos());
            buf.writeBlockPos(p.toPos());
            buf.writeInt(p.colorRgb());
            buf.writeDouble(p.fromX()); buf.writeDouble(p.fromY()); buf.writeDouble(p.fromZ());
            buf.writeDouble(p.fromUpX()); buf.writeDouble(p.fromUpY()); buf.writeDouble(p.fromUpZ());
            buf.writeDouble(p.fromRiftHeight());
            buf.writeDouble(p.toX()); buf.writeDouble(p.toY()); buf.writeDouble(p.toZ());
            buf.writeDouble(p.toUpX()); buf.writeDouble(p.toUpY()); buf.writeDouble(p.toUpZ());
            buf.writeDouble(p.toRiftHeight());
        },
        buf -> new BeaconWarpSurgePayload(
            buf.readUtf(256),
            buf.readVarInt(),
            buf.readBlockPos(),
            buf.readBlockPos(),
            buf.readInt(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble()
        )
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
