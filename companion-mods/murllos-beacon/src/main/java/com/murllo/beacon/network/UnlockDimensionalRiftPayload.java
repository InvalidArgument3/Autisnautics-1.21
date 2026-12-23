package com.murllo.beacon.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent client->server when the player pays an Eye of Ender in the Warp tab to unlock
 * a beacon's Dimensional Rift (enabling interdimensional warping and 64+ headroom cavern operation).
 */
public record UnlockDimensionalRiftPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UnlockDimensionalRiftPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "unlock_dimensional_rift"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UnlockDimensionalRiftPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {},
        buf -> new UnlockDimensionalRiftPayload()
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
