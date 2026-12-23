package com.murllo.beacon.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Sent server->client when opening or updating a beacon UI so the Warp tab displays
 * the authoritative beacon name, Dimensional Rift unlock state, warp eligibility,
 * connected same-dimension and interdimensional destinations, discovery state, and XP costs.
 */
public record BeaconWarpTargetsPayload(
    BlockPos originPos,
    String originName,
    boolean originDimensionalUnlocked,
    int originRiftHeight,
    boolean canWarpFromOrigin,
    String statusHint,
    List<WarpTarget> targets
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BeaconWarpTargetsPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "beacon_warp_targets"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BeaconWarpTargetsPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeBlockPos(payload.originPos());
            buf.writeUtf(payload.originName() != null ? payload.originName() : "", 64);
            buf.writeBoolean(payload.originDimensionalUnlocked());
            buf.writeVarInt(payload.originRiftHeight());
            buf.writeBoolean(payload.canWarpFromOrigin());
            buf.writeUtf(payload.statusHint() != null ? payload.statusHint() : "", 128);
            buf.writeVarInt(payload.targets().size());
            for (WarpTarget t : payload.targets()) {
                buf.writeUtf(t.dimensionId() != null ? t.dimensionId() : "", 256);
                buf.writeBlockPos(t.pos());
                buf.writeUtf(t.name() != null ? t.name() : "", 64);
                buf.writeInt(t.beamColor());
                buf.writeVarInt(t.distanceBlocks());
                buf.writeVarInt(t.xpCost());
                buf.writeBoolean(t.discovered());
                buf.writeBoolean(t.dimensional());
            }
        },
        buf -> {
            BlockPos originPos = buf.readBlockPos();
            String originName = buf.readUtf(64);
            boolean dimUnlocked = buf.readBoolean();
            int riftHeight = buf.readVarInt();
            boolean canWarp = buf.readBoolean();
            String hint = buf.readUtf(128);
            int count = buf.readVarInt();
            List<WarpTarget> list = new ArrayList<>(Math.min(count, 256));
            for (int i = 0; i < count; i++) {
                list.add(new WarpTarget(
                    buf.readUtf(256),
                    buf.readBlockPos(),
                    buf.readUtf(64),
                    buf.readInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readBoolean()
                ));
            }
            return new BeaconWarpTargetsPayload(originPos, originName, dimUnlocked, riftHeight, canWarp, hint, List.copyOf(list));
        }
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record WarpTarget(
        String dimensionId,
        BlockPos pos,
        String name,
        int beamColor,
        int distanceBlocks,
        int xpCost,
        boolean discovered,
        boolean dimensional
    ) {}
}
