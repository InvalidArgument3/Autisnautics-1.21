package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.gui.containers.entity.ContainerWanderingWizard;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class TradeSelectedMessage extends BaseServerMessage {
    private int index;

    public TradeSelectedMessage() {
        this.messageIsValid = false;
    }

    public TradeSelectedMessage(int index) {
        this.index = index;
        this.messageIsValid = true;
    }

    public static final TradeSelectedMessage decode(FriendlyByteBuf buf) {
        TradeSelectedMessage msg = new TradeSelectedMessage();

        try {
            msg.index = buf.readInt();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading TradeSelectedMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static final void encode(TradeSelectedMessage msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.getIndex());
    }

    public int getIndex() {
        return this.index;
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        int i = this.getIndex();
        if (player.containerMenu instanceof ContainerWanderingWizard merchantcontainer) {
            merchantcontainer.setCurrentRecipeIndex(i);
            merchantcontainer.setCurrentTradeRecipeItems(i);
        }
    }
}
