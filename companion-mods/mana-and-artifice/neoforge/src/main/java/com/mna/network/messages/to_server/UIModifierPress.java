package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class UIModifierPress extends BaseServerMessage {
    boolean pressed;

    public UIModifierPress(boolean pressed) {
        this.pressed = pressed;
        this.messageIsValid = true;
    }

    public UIModifierPress() {
        this.messageIsValid = false;
    }

    public boolean getPressed() {
        return this.pressed;
    }

    public static UIModifierPress decode(FriendlyByteBuf buf) {
        UIModifierPress msg = new UIModifierPress();

        try {
            msg.pressed = buf.readBoolean();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading UIModifierPress: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(UIModifierPress msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.getPressed());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> m.setModifierPressed(this.getPressed()));
    }
}
