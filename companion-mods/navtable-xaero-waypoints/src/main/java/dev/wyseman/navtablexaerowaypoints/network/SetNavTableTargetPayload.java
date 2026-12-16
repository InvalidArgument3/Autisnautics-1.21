package dev.wyseman.navtablexaerowaypoints.network;

import dev.ryanhcode.sable.Sable;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.wyseman.navtablexaerowaypoints.NavTableWaypointAccess;
import dev.wyseman.navtablexaerowaypoints.NavTableXaeroWaypointsMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetNavTableTargetPayload(
    BlockPos pos,
    boolean enabled,
    double x,
    double y,
    double z,
    String name
) implements CustomPacketPayload {

    public static final Type<SetNavTableTargetPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(NavTableXaeroWaypointsMod.MOD_ID, "set_target")
    );

    public static final StreamCodec<ByteBuf, SetNavTableTargetPayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, SetNavTableTargetPayload::pos,
        ByteBufCodecs.BOOL, SetNavTableTargetPayload::enabled,
        ByteBufCodecs.DOUBLE, SetNavTableTargetPayload::x,
        ByteBufCodecs.DOUBLE, SetNavTableTargetPayload::y,
        ByteBufCodecs.DOUBLE, SetNavTableTargetPayload::z,
        ByteBufCodecs.stringUtf8(128), SetNavTableTargetPayload::name,
        SetNavTableTargetPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(SetNavTableTargetPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.level() instanceof ServerLevel level)) {
                return;
            }
            if (!level.isLoaded(payload.pos())) {
                return;
            }
            // Project through Sable sublevels so reach check works on moving ships.
            Vec3 tableWorldPos = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(payload.pos()));
            if (player.position().distanceToSqr(tableWorldPos) > 16.0 * 16.0) {
                return;
            }

            BlockEntity be = level.getBlockEntity(payload.pos());
            if (!(be instanceof NavTableBlockEntity navTable) || !(be instanceof NavTableWaypointAccess access)) {
                return;
            }

            if (payload.enabled()) {
                if (!Double.isFinite(payload.x()) || !Double.isFinite(payload.y()) || !Double.isFinite(payload.z())) {
                    return;
                }
                double cx = Math.max(-30_000_000.0, Math.min(30_000_000.0, payload.x()));
                double cy = Math.max(-4096.0, Math.min(4096.0, payload.y()));
                double cz = Math.max(-30_000_000.0, Math.min(30_000_000.0, payload.z()));
                String cleanName = payload.name() == null ? "" : payload.name().trim();
                if (cleanName.length() > 64) {
                    cleanName = cleanName.substring(0, 64);
                }
                access.navtablexaero$setCustomTarget(true, cx, cy, cz, cleanName);
                String label = cleanName.isEmpty() ? "Waypoint" : cleanName;
                player.displayClientMessage(
                    Component.literal(String.format("Nav Table -> %s (%d, %d, %d)", label, Math.round(cx), Math.round(cy), Math.round(cz))),
                    true
                );
            } else {
                access.navtablexaero$setCustomTarget(false, 0.0, 0.0, 0.0, "");
                player.displayClientMessage(Component.literal("Nav Table waypoint target cleared"), true);
            }
        });
    }
}
