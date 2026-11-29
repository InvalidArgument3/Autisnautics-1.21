package com.mna.network.messages.to_server;

import com.mna.effects.EffectHelper;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class EndControlEffectEarlyMessage extends BaseServerMessage {
    public EndControlEffectEarlyMessage() {
        this.messageIsValid = true;
    }

    public static final EndControlEffectEarlyMessage decode(FriendlyByteBuf buf) {
        return new EndControlEffectEarlyMessage();
    }

    public static void encode(EndControlEffectEarlyMessage message, FriendlyByteBuf buf) {
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        EffectHelper.removeDoubleTapEvents(player);
    }
}
