package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.network.messages.BaseClientMessage;
import com.mna.spells.components.ComponentTrueInvisibility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class PlayerGreaterInvisibilityDisabledMessage extends BaseClientMessage {
    private int duration;
    private int entityID;

    public PlayerGreaterInvisibilityDisabledMessage(int entityID, int duration) {
        this.entityID = entityID;
        this.duration = duration;
        this.messageIsValid = true;
    }

    public PlayerGreaterInvisibilityDisabledMessage() {
        this.messageIsValid = false;
    }

    public int getDuration() {
        return this.duration;
    }

    public int getEntityID() {
        return this.entityID;
    }

    public static PlayerGreaterInvisibilityDisabledMessage decode(FriendlyByteBuf buf) {
        PlayerGreaterInvisibilityDisabledMessage msg = new PlayerGreaterInvisibilityDisabledMessage();

        try {
            msg.duration = buf.readInt();
            msg.entityID = buf.readInt();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading PlayerGreaterInvisibilityDisabledMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(PlayerGreaterInvisibilityDisabledMessage msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.getDuration());
        buf.writeInt(msg.getEntityID());
    }

    @Override
    public void Handle(Level world, Player player) {
        Entity e = world.getEntity(this.getEntityID());
        if (e != null && e instanceof Player locatedPlayer) {
            ComponentTrueInvisibility.DisableForSeconds(locatedPlayer, this.duration);
        }
    }
}
