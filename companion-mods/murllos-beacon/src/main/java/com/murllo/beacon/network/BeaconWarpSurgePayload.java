package com.murllo.beacon.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Broadcast server->client whenever a player warps between two connected beacons,
 * triggering the crackling lightning/electric surge animation shooting across the sky bridge.
 */
public record BeaconWarpSurgePayload(
    String dimensionId,
    BlockPos fromPos,
    BlockPos toPos,
    int colorRgb,
    double fromX, double fromY, double fromZ,
    double fromUpX, double fromUpY, double fromUpZ,
    double toX, double toY, double toZ,
    double toUpX, double toUpY, double toUpZ
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BeaconWarpSurgePayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "beacon_warp_surge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BeaconWarpSurgePayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeUtf(p.dimensionId(), 256);
            buf.writeBlockPos(p.fromPos());
            buf.writeBlockPos(p.toPos());
            buf.writeInt(p.colorRgb());
            buf.writeDouble(p.fromX()); buf.writeDouble(p.fromY()); buf.writeDouble(p.fromZ());
            buf.writeDouble(p.fromUpX()); buf.writeDouble(p.fromUpY()); buf.writeDouble(p.fromUpZ());
            buf.writeDouble(p.toX()); buf.writeDouble(p.toY()); buf.writeDouble(p.toZ());
            buf.writeDouble(p.toUpX()); buf.writeDouble(p.toUpY()); buf.writeDouble(p.toUpZ());
        },
        buf -> new BeaconWarpSurgePayload(
            buf.readUtf(256),
            buf.readBlockPos(),
            buf.readBlockPos(),
            buf.readInt(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble()
        )
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
