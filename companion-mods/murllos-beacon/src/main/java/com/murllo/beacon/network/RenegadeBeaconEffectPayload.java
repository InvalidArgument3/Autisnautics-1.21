package com.murllo.beacon.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RenegadeBeaconEffectPayload(int effectId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RenegadeBeaconEffectPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "renegade_beacon_effect"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RenegadeBeaconEffectPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> buf.writeVarInt(payload.effectId()),
        buf -> new RenegadeBeaconEffectPayload(buf.readVarInt())
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
