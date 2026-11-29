package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.blocks.tileentities.wizard_lab.InscriptionTableTile;
import com.mna.network.messages.TileEntityServerMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class InscriptionTableRequestStartCraftingMessage extends TileEntityServerMessage {
    public InscriptionTableRequestStartCraftingMessage() {
        super(null);
        this.messageIsValid = false;
    }

    public InscriptionTableRequestStartCraftingMessage(BlockPos position) {
        super(position);
        this.messageIsValid = true;
    }

    public static final InscriptionTableRequestStartCraftingMessage decode(FriendlyByteBuf buf) {
        InscriptionTableRequestStartCraftingMessage msg = new InscriptionTableRequestStartCraftingMessage();

        try {
            msg.pos = buf.readBlockPos();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading MagicSyncMessageToClient: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static final void encode(InscriptionTableRequestStartCraftingMessage msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
    }

    public static final InscriptionTableRequestStartCraftingMessage fromInscriptionTable(InscriptionTableTile te) {
        return new InscriptionTableRequestStartCraftingMessage(te.getBlockPos());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        InscriptionTableTile.handleRequestStartCrafting(player, this);
    }
}
