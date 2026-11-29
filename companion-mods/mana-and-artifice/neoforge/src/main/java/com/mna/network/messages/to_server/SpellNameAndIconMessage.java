package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.items.ItemInit;
import com.mna.items.sorcery.BookOfRote;
import com.mna.items.sorcery.ItemSpell;
import com.mna.items.sorcery.MagicStaff;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class SpellNameAndIconMessage extends BaseServerMessage {
    private int iconIndex;
    private String name;
    private int itemIndex = -1;
    private InteractionHand hand;

    public SpellNameAndIconMessage(String name, int iconIndex, InteractionHand hand) {
        this.name = name;
        this.iconIndex = iconIndex;
        this.hand = hand;
        this.messageIsValid = true;
    }

    public SpellNameAndIconMessage() {
        this.messageIsValid = false;
    }

    public void setItemIndex(int index) {
        this.itemIndex = index;
    }

    public int getItemIndex() {
        return this.itemIndex;
    }

    public int getIconIndex() {
        return this.iconIndex;
    }

    public String getName() {
        return this.name;
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    public static SpellNameAndIconMessage decode(FriendlyByteBuf buf) {
        SpellNameAndIconMessage msg = new SpellNameAndIconMessage();

        try {
            msg.iconIndex = buf.readInt();
            msg.name = buf.readUtf(32767);
            msg.hand = InteractionHand.values()[buf.readByte()];
            msg.itemIndex = buf.readBoolean() ? buf.readInt() : -1;
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading ManaweavePatternDrawnMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(SpellNameAndIconMessage msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.iconIndex);
        buf.writeUtf(msg.name);
        buf.writeByte(msg.hand.ordinal());
        if (msg.itemIndex > -1) {
            buf.writeBoolean(true);
            buf.writeInt(msg.itemIndex);
        } else {
            buf.writeBoolean(false);
        }
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        ItemStack stack = player.getItemInHand(this.getHand());
        if (stack.getItem() == ItemInit.SPELL.get() || stack.getItem() instanceof MagicStaff) {
            Nbt.setHoverName(stack, Component.literal(this.getName()));
            ItemSpell.setCustomIcon(stack, this.getIconIndex());
        } else if (stack.getItem() instanceof BookOfRote) {
            Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
                ItemStack roteStack = m.getRoteInventory().getItem(this.getItemIndex());
                Nbt.setHoverName(roteStack, Component.literal(this.getName()));
                ItemSpell.setCustomIcon(roteStack, this.getIconIndex());
            });
        }
    }
}
