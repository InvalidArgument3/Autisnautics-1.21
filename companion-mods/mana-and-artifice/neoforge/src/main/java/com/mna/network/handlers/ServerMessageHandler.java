package com.mna.network.handlers;

import com.mna.ManaAndArtifice;
import com.mna.network.messages.BaseServerMessage;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.LogicalSide;
import com.mna.port.net.Context;

public class ServerMessageHandler {
    public static void HandleServerMessage(BaseServerMessage message, Supplier<Context> ctxSupplier) {
        Context ctx = ctxSupplier.get();
        LogicalSide sideReceived = ctx.getDirection().getReceptionSide();
        ctx.setPacketHandled(true);
        if (sideReceived != LogicalSide.SERVER) {
            ManaAndArtifice.LOGGER.error(message.getClass().getName() + " received on wrong side: " + sideReceived);
        } else if (!message.isMessageValid()) {
            ManaAndArtifice.LOGGER.error(message.getClass().getName() + " was invalid: " + message);
        } else {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                ManaAndArtifice.LOGGER.error("EntityPlayerMP was null when LodestarLogicSetMessage was received");
            } else {
                if (player.level() instanceof ServerLevel serverLevel) {
                    ctx.enqueueWork(() -> message.Handle(serverLevel, player));
                } else {
                    ManaAndArtifice.LOGGER.error("Player was a ServerPlayer but their level was not a ServerLevel.  M&A packet unable to handle.  Skipping.");
                }
            }
        }
    }
}
