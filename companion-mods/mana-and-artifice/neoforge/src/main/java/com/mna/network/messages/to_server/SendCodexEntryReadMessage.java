package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.mna.port.capabilities.Opt;

public class SendCodexEntryReadMessage extends BaseServerMessage {
    long hash;

    public SendCodexEntryReadMessage(long hash) {
        this.hash = hash;
        this.messageIsValid = true;
    }

    public SendCodexEntryReadMessage() {
        this.messageIsValid = false;
    }

    public static SendCodexEntryReadMessage decode(FriendlyByteBuf buf) {
        SendCodexEntryReadMessage msg = new SendCodexEntryReadMessage();

        try {
            msg.hash = buf.readLong();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading SendCodexEntryReadMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(SendCodexEntryReadMessage msg, FriendlyByteBuf buf) {
        buf.writeLong(msg.hash);
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> p.setCodexEntryRead(this.hash));
    }
}
