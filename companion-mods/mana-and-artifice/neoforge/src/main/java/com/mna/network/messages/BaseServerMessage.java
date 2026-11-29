package com.mna.network.messages;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public abstract class BaseServerMessage implements IMAMessage {
    protected boolean messageIsValid = false;

    @Override
    public final boolean isMessageValid() {
        return this.messageIsValid;
    }

    public abstract void Handle(ServerLevel var1, ServerPlayer var2);
}
