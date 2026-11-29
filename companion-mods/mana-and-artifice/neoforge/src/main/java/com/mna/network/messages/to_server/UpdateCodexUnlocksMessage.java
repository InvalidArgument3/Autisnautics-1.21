package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.mna.port.capabilities.Opt;

public class UpdateCodexUnlocksMessage extends BaseServerMessage {
    private long[] hashes;

    public UpdateCodexUnlocksMessage(long[] hashes) {
        this.hashes = hashes;
        this.messageIsValid = true;
    }

    public UpdateCodexUnlocksMessage() {
        this.messageIsValid = false;
    }

    public static UpdateCodexUnlocksMessage decode(FriendlyByteBuf buf) {
        UpdateCodexUnlocksMessage msg = new UpdateCodexUnlocksMessage();

        try {
            msg.hashes = buf.readLongArray();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading UpdateCodexUnlocksMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(UpdateCodexUnlocksMessage msg, FriendlyByteBuf buf) {
        buf.writeLongArray(msg.hashes);
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> p.setEntriesUnlocked(this.hashes));
    }
}
