package com.mna.network.messages.to_server;

import com.mna.gui.containers.providers.NamedSpellCustomization;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.mna.port.Menus;

public class OpenSpellRenameMessage extends BaseServerMessage {
    public OpenSpellRenameMessage() {
        this.messageIsValid = true;
    }

    public static OpenSpellRenameMessage decode(FriendlyByteBuf buf) {
        return new OpenSpellRenameMessage();
    }

    public static void encode(OpenSpellRenameMessage msg, FriendlyByteBuf buf) {
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        Menus.openScreen(player, new NamedSpellCustomization());
    }
}
