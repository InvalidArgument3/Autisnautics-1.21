package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.network.messages.BaseClientMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class ClientboundPlayerFocusDistanceMessage extends BaseClientMessage {
    private float delta;
    private float maximum;

    public ClientboundPlayerFocusDistanceMessage() {
        this.messageIsValid = false;
    }

    public ClientboundPlayerFocusDistanceMessage(float delta, float maximum) {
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

    public static final ClientboundPlayerFocusDistanceMessage decode(FriendlyByteBuf buf) {
        ClientboundPlayerFocusDistanceMessage msg = new ClientboundPlayerFocusDistanceMessage();

        try {
            msg.delta = buf.readFloat();
            msg.maximum = buf.readFloat();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading ClientboundPlayerFocusDistanceMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(ClientboundPlayerFocusDistanceMessage message, FriendlyByteBuf buf) {
        buf.writeFloat(message.getDelta());
        buf.writeFloat(message.getMaximum());
    }

    @Override
    public void Handle(Level world, Player player) {
        Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> m.setFocusDistance(this.getDelta()));
    }
}
