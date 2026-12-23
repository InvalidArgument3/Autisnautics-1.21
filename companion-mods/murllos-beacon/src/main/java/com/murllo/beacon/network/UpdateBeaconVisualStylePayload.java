package com.murllo.beacon.network;

import com.murllo.beacon.BeaconVisualStyle;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent client->server from the upgraded beacon UI to persist and broadcast per-beacon visual settings. */
public record UpdateBeaconVisualStylePayload(BeaconVisualStyle style, boolean replayIgnition) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UpdateBeaconVisualStylePayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "update_beacon_visual_style"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateBeaconVisualStylePayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            BeaconVisualStyle.encode(buf, payload.style());
            buf.writeBoolean(payload.replayIgnition());
        },
        buf -> new UpdateBeaconVisualStylePayload(BeaconVisualStyle.decode(buf), buf.readBoolean())
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
