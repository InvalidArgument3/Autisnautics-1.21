package com.mna.network.handlers;

import com.mna.ManaAndArtifice;
import com.mna.network.messages.BaseClientMessage;
import java.util.function.Supplier;
import net.minecraft.world.level.Level;
import net.neoforged.fml.LogicalSide;
import com.mna.port.net.Context;

public class ClientMessageHandler {
    public static void HandleClientMessage(BaseClientMessage message, Supplier<Context> ctxSupplier) {
        Context ctx = ctxSupplier.get();
        LogicalSide sideReceived = ctx.getDirection().getReceptionSide();
        ctx.setPacketHandled(true);
        if (sideReceived != LogicalSide.CLIENT) {
            ManaAndArtifice.LOGGER.error(message.getClass().getName() + " received on wrong side: " + sideReceived);
        } else if (!message.isMessageValid()) {
            ManaAndArtifice.LOGGER.error(message.getClass().getName() + " was invalid: " + message);
        } else {
            java.util.Optional<Level> clientWorld = java.util.Optional.ofNullable(net.minecraft.client.Minecraft.getInstance().level);
            if (!clientWorld.isPresent()) {
                ManaAndArtifice.LOGGER.error("MagicSyncMessageToClient context could not provide a ClientWorld");
            } else {
                ctx.enqueueWork(() -> message.Handle(clientWorld.get(), ManaAndArtifice.instance.proxy.getClientPlayer()));
            }
        }
    }
}
