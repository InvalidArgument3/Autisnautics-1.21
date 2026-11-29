package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.gui.containers.item.ContainerEnderDisc;
import com.mna.network.messages.BaseClientMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;

public class EnderDiscGuiDimensionCycle extends BaseClientMessage {
    private ResourceLocation dimID;

    public EnderDiscGuiDimensionCycle(ResourceLocation dimID) {
        this.dimID = dimID;
        this.messageIsValid = true;
    }

    public EnderDiscGuiDimensionCycle() {
        this.messageIsValid = false;
    }

    public ResourceLocation getDimensionID() {
        return this.dimID;
    }

    public static EnderDiscGuiDimensionCycle decode(FriendlyByteBuf buf) {
        EnderDiscGuiDimensionCycle msg = new EnderDiscGuiDimensionCycle();

        try {
            msg.dimID = buf.readResourceLocation();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading EnderDiscGuiDimensionCycle: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(EnderDiscGuiDimensionCycle msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.getDimensionID());
    }

    @Override
    public void Handle(Level world, Player player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu != null && menu instanceof ContainerEnderDisc) {
            ((ContainerEnderDisc)menu).setDimension(this.getDimensionID());
        }
    }
}
