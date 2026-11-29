package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.network.messages.BaseClientMessage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.mna.port.capabilities.Opt;

public class WellspringSyncMessage extends BaseClientMessage {
    CompoundTag wellspringData;

    public WellspringSyncMessage(CompoundTag nbt) {
        this.wellspringData = nbt;
        this.messageIsValid = true;
    }

    private WellspringSyncMessage() {
        this.messageIsValid = false;
    }

    public static WellspringSyncMessage decode(FriendlyByteBuf buf) {
        WellspringSyncMessage msg = new WellspringSyncMessage();

        try {
            msg.wellspringData = buf.readNbt();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading WellspringSyncMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(WellspringSyncMessage msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.wellspringData);
    }

    @Override
    public void Handle(Level world, Player player) {
        Opt.of(WorldMagicProvider.get(world)).ifPresent(m -> m.getWellspringRegistry().readFromNBT(this.wellspringData));
    }
}
