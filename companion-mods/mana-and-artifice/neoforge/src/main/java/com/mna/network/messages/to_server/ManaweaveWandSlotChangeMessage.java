package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.items.manaweaving.ItemManaweaverWand;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class ManaweaveWandSlotChangeMessage extends BaseServerMessage {
    private ResourceLocation selected;
    private boolean offhand;

    public ManaweaveWandSlotChangeMessage(ResourceLocation selected, boolean offhand) {
        this.selected = selected;
        this.offhand = offhand;
        this.messageIsValid = true;
    }

    public ManaweaveWandSlotChangeMessage() {
        this.messageIsValid = false;
    }

    public ResourceLocation getSelected() {
        return this.selected;
    }

    public boolean isOffhand() {
        return this.offhand;
    }

    public static ManaweaveWandSlotChangeMessage decode(FriendlyByteBuf buf) {
        ManaweaveWandSlotChangeMessage msg = new ManaweaveWandSlotChangeMessage();

        try {
            if (buf.readBoolean()) {
                msg.selected = buf.readResourceLocation();
            }

            msg.offhand = buf.readBoolean();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading ManaweaveWandSlotChangeMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(ManaweaveWandSlotChangeMessage msg, FriendlyByteBuf buf) {
        if (msg.getSelected() != null) {
            buf.writeBoolean(true);
            buf.writeResourceLocation(msg.getSelected());
        } else {
            buf.writeBoolean(false);
        }

        buf.writeBoolean(msg.isOffhand());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        ItemStack stack = this.isOffhand() ? player.getOffhandItem() : player.getMainHandItem();
        if (stack.getItem() instanceof ItemManaweaverWand) {
            ItemManaweaverWand.setStoredPattern(stack, this.getSelected());
        }
    }
}
