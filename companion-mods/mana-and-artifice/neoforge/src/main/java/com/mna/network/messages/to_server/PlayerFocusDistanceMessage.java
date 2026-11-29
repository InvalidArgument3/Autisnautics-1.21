package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class PlayerFocusDistanceMessage extends BaseServerMessage {
    private float delta;
    private float maximum;

    public PlayerFocusDistanceMessage() {
        this.messageIsValid = false;
    }

    public PlayerFocusDistanceMessage(float delta, float maximum) {
        this.messageIsValid = true;
        this.delta = delta;
        this.maximum = maximum;
    }

    public float getDelta() {
        return this.delta;
    }

    public float getMaximum() {
        return this.maximum;
    }

    public static final PlayerFocusDistanceMessage decode(FriendlyByteBuf buf) {
        PlayerFocusDistanceMessage msg = new PlayerFocusDistanceMessage();

        try {
            msg.delta = buf.readFloat();
            msg.maximum = buf.readFloat();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading PlayerBouncePacket: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(PlayerFocusDistanceMessage message, FriendlyByteBuf buf) {
        buf.writeFloat(message.getDelta());
        buf.writeFloat(message.getMaximum());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> m.offsetFocusDistance(this.getDelta(), this.getMaximum()));
    }
}
