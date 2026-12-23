package net.autisnautics.shipclaims.network;

import java.util.UUID;
import net.autisnautics.shipclaims.ShipClaims;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ConsoleActionPayload(
        BlockPos consolePos,
        int actionType,
        int intValue,
        String textValue,
        UUID targetUuid
) implements CustomPacketPayload {

    public static final int ACTION_TOGGLE_CLAIM = 0;
    public static final int ACTION_SET_MODE = 1;
    public static final int ACTION_TOGGLE_PLOT_LOAD = 2;
    public static final int ACTION_TOGGLE_PHYSICS = 3;
    public static final int ACTION_CHECK_COVERAGE = 4;
    public static final int ACTION_SET_NAME = 5;
    public static final int ACTION_ADD_TRUSTED = 6;
    public static final int ACTION_REMOVE_TRUSTED = 7;
    public static final int ACTION_TOGGLE_OPAC_ALLY = 8;
    public static final int ACTION_REFRESH = 9;

    public static final Type<ConsoleActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ShipClaims.MOD_ID, "console_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleActionPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public ConsoleActionPayload decode(RegistryFriendlyByteBuf buf) {
                    return new ConsoleActionPayload(
                            buf.readBlockPos(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readUtf(64),
                            buf.readUUID());
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, ConsoleActionPayload p) {
                    buf.writeBlockPos(p.consolePos);
                    buf.writeVarInt(p.actionType);
                    buf.writeVarInt(p.intValue);
                    buf.writeUtf(p.textValue == null ? "" : p.textValue, 64);
                    buf.writeUUID(p.targetUuid == null ? Util.NIL_UUID : p.targetUuid);
                }
            };

    public static ConsoleActionPayload simple(BlockPos pos, int actionType) {
        return new ConsoleActionPayload(pos, actionType, 0, "", Util.NIL_UUID);
    }

    public static ConsoleActionPayload withInt(BlockPos pos, int actionType, int value) {
        return new ConsoleActionPayload(pos, actionType, value, "", Util.NIL_UUID);
    }

    public static ConsoleActionPayload withText(BlockPos pos, int actionType, String text) {
        return new ConsoleActionPayload(pos, actionType, 0, text == null ? "" : text, Util.NIL_UUID);
    }

    public static ConsoleActionPayload withUuid(BlockPos pos, int actionType, UUID target) {
        return new ConsoleActionPayload(pos, actionType, 0, "", target == null ? Util.NIL_UUID : target);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
