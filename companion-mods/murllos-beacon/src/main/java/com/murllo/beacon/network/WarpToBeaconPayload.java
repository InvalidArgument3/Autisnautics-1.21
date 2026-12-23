package com.murllo.beacon.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent client->server when the player chooses a connected beacon waypoint to warp to. */
public record WarpToBeaconPayload(BlockPos targetPos) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WarpToBeaconPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "warp_to_beacon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WarpToBeaconPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> buf.writeBlockPos(payload.targetPos()),
        buf -> new WarpToBeaconPayload(buf.readBlockPos())
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
