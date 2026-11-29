package com.mna.network.messages;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public abstract class BaseClientMessage implements IMAMessage {
    protected boolean messageIsValid = false;

    @Override
    public final boolean isMessageValid() {
        return this.messageIsValid;
    }

    public abstract void Handle(Level var1, Player var2);
}
