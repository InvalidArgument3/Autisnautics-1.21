package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.gui.containers.block.ContainerMagiciansWorkbench;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class MagiciansWorkbenchRecipeSetMessage extends BaseServerMessage {
    private int recipeIndex;

    public MagiciansWorkbenchRecipeSetMessage(int recipeIndex) {
        this.recipeIndex = recipeIndex;
        this.messageIsValid = true;
    }

    public MagiciansWorkbenchRecipeSetMessage() {
        this.messageIsValid = false;
    }

    public int getIndex() {
        return this.recipeIndex;
    }

    public static MagiciansWorkbenchRecipeSetMessage decode(FriendlyByteBuf buf) {
        MagiciansWorkbenchRecipeSetMessage msg = new MagiciansWorkbenchRecipeSetMessage();

        try {
            msg.recipeIndex = buf.readInt();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading EnderDiscIndexSetMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(MagiciansWorkbenchRecipeSetMessage msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.getIndex());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        if (player.containerMenu != null && player.containerMenu instanceof ContainerMagiciansWorkbench workbenchContainer) {
            workbenchContainer.moveRecipeToCraftingGrid(this.getIndex());
        }
    }
}
