package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.entities.constructs.animated.Construct;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class ConstructHornMessage extends BaseServerMessage {
    private int entityID;

    public ConstructHornMessage() {
        this.messageIsValid = false;
    }

    public ConstructHornMessage(int entityID) {
        this.entityID = entityID;
        this.messageIsValid = true;
    }

    public int getEntityId() {
        return this.entityID;
    }

    public static ConstructHornMessage decode(FriendlyByteBuf buf) {
        ConstructHornMessage msg = new ConstructHornMessage();

        try {
            msg.entityID = buf.readInt();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading ConstructHornMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(ConstructHornMessage msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.getEntityId());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        Entity e = player.level().getEntity(this.getEntityId());
        if (e != null && e instanceof Construct construct) {
            construct.soundHorn();
        }
    }
}
