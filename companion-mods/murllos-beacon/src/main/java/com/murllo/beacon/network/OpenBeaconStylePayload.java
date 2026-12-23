package com.murllo.beacon.network;

import com.murllo.beacon.BeaconVisualStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent server->client when a player opens a beacon UI so even inactive beacons display their saved visual style. */
public record OpenBeaconStylePayload(BlockPos pos, BeaconVisualStyle style) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenBeaconStylePayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "open_beacon_style"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBeaconStylePayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeBlockPos(payload.pos());
            BeaconVisualStyle.encode(buf, payload.style());
        },
        buf -> new OpenBeaconStylePayload(buf.readBlockPos(), BeaconVisualStyle.decode(buf))
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
