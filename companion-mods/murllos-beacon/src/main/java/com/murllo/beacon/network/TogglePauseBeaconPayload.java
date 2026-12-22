package com.murllo.beacon.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TogglePauseBeaconPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TogglePauseBeaconPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "toggle_pause_beacon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TogglePauseBeaconPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {},
        buf -> new TogglePauseBeaconPayload()
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
