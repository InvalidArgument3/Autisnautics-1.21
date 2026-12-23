package com.murllo.beacon.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent client->server from the Warp tab to rename the currently open beacon waypoint. */
public record RenameBeaconPayload(String name) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RenameBeaconPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "rename_beacon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RenameBeaconPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> buf.writeUtf(payload.name() != null ? payload.name() : "", 64),
        buf -> new RenameBeaconPayload(buf.readUtf(64))
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
