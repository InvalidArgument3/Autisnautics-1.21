package com.murllo.beacon.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BeaconActivateSoundPayload(
    BlockPos pos,
    int radius,
    int soundType,
    double worldX,
    double worldY,
    double worldZ,
    String ownerGridId
) implements CustomPacketPayload {
    public static final int SOUND_ACTIVATE = 0;
    public static final int SOUND_THUNDER = 1;
    public static final int SOUND_DEACTIVATE = 2;

    public static final CustomPacketPayload.Type<BeaconActivateSoundPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "beacon_activate_sound"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BeaconActivateSoundPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.pos().getX());
            buf.writeVarInt(payload.pos().getY());
            buf.writeVarInt(payload.pos().getZ());
            buf.writeVarInt(payload.radius());
            buf.writeVarInt(payload.soundType());
            buf.writeDouble(payload.worldX());
            buf.writeDouble(payload.worldY());
            buf.writeDouble(payload.worldZ());
            buf.writeUtf(payload.ownerGridId() != null ? payload.ownerGridId() : "", 128);
        },
        buf -> new BeaconActivateSoundPayload(
            new BlockPos(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readUtf(128)
        )
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
