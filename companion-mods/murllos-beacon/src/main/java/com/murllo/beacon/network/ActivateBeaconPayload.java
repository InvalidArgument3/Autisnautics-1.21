package com.murllo.beacon.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ActivateBeaconPayload(int effectId, int amplifier) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ActivateBeaconPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "activate_beacon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateBeaconPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.effectId());
            buf.writeVarInt(payload.amplifier());
        },
        buf -> new ActivateBeaconPayload(buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
