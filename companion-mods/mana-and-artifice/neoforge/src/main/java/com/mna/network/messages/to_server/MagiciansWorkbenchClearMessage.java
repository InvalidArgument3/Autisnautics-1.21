package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.gui.containers.block.ContainerMagiciansWorkbench;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class MagiciansWorkbenchClearMessage extends BaseServerMessage {
    private boolean second;

    public MagiciansWorkbenchClearMessage(boolean second) {
        this.second = second;
        this.messageIsValid = true;
    }

    public MagiciansWorkbenchClearMessage() {
        this.messageIsValid = false;
    }

    public boolean isSecond() {
        return this.second;
    }

    public static MagiciansWorkbenchClearMessage decode(FriendlyByteBuf buf) {
        MagiciansWorkbenchClearMessage msg = new MagiciansWorkbenchClearMessage();

        try {
            msg.second = buf.readBoolean();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading EnderDiscIndexSetMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(MagiciansWorkbenchClearMessage msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.isSecond());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        if (player.containerMenu != null && player.containerMenu instanceof ContainerMagiciansWorkbench workbenchContainer) {
            workbenchContainer.tryClearGrid(this.isSecond());
        }
    }
}
