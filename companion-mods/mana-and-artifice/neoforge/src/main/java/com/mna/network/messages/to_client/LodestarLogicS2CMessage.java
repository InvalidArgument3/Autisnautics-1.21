package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.blocks.tileentities.LodestarTile;
import com.mna.network.messages.TileEntityClientMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class LodestarLogicS2CMessage extends TileEntityClientMessage {
    private int index;
    private int numMessages;
    private int totalDataSize;
    private byte[] buffer;

    public LodestarLogicS2CMessage(BlockPos pos, int index, int numMessages, int totalDataSize, byte[] buffer) {
        super(pos);
        this.index = index;
        this.numMessages = numMessages;
        this.totalDataSize = totalDataSize;
        this.buffer = buffer;
        this.messageIsValid = true;
    }

    public LodestarLogicS2CMessage() {
        super(null);
        this.messageIsValid = false;
    }

    public static LodestarLogicS2CMessage decode(FriendlyByteBuf buf) {
        LodestarLogicS2CMessage msg = new LodestarLogicS2CMessage();

        try {
            msg.pos = buf.readBlockPos();
            msg.index = buf.readInt();
            msg.numMessages = buf.readInt();
            msg.totalDataSize = buf.readInt();
            msg.buffer = buf.readByteArray();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading LodestarLogicSetMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(LodestarLogicS2CMessage msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.getPosition());
        buf.writeInt(msg.index);
        buf.writeInt(msg.numMessages);
        buf.writeInt(msg.totalDataSize);
        buf.writeByteArray(msg.buffer);
    }

    @Override
    public void Handle(Level world, Player player) {
        if (world.isLoaded(this.pos) && world.getBlockEntity(this.pos) instanceof LodestarTile tile) {
            tile.setLogicPartial(this.index, this.numMessages, this.totalDataSize, this.buffer, false);
        }
    }
}
