package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.network.messages.BaseClientMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class SetLiftSpeedMessage extends BaseClientMessage {
    private int entityID;
    private float liftSpeed;

    public SetLiftSpeedMessage(int entityID, float liftSpeed) {
        this.entityID = entityID;
        this.liftSpeed = liftSpeed;
        this.messageIsValid = true;
    }

    public SetLiftSpeedMessage() {
        this.messageIsValid = false;
    }

    public static SetLiftSpeedMessage decode(FriendlyByteBuf buf) {
        SetLiftSpeedMessage msg = new SetLiftSpeedMessage();

        try {
            msg.entityID = buf.readInt();
            msg.liftSpeed = buf.readFloat();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading CloudstepJumpMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(SetLiftSpeedMessage msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityID);
        buf.writeFloat(msg.liftSpeed);
    }

    @Override
    public void Handle(Level world, Player player) {
        Entity e = world.getEntity(this.entityID);
        if (e != null) {
            e.getPersistentData().putFloat("lift_speed", this.liftSpeed);
        }
    }
}
