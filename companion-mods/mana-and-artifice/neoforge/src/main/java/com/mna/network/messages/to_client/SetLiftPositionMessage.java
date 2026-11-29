package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.network.messages.BaseClientMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class SetLiftPositionMessage extends BaseClientMessage {
    Vec3 position;

    public SetLiftPositionMessage(double x, double y, double z) {
        this.position = new Vec3(x, y, z);
        this.messageIsValid = true;
    }

    public SetLiftPositionMessage() {
        this.messageIsValid = false;
    }

    public Vec3 getPosition() {
        return this.position;
    }

    public static SetLiftPositionMessage decode(FriendlyByteBuf buf) {
        SetLiftPositionMessage msg = new SetLiftPositionMessage();

        try {
            msg.position = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading ManaweavePatternDrawnMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(SetLiftPositionMessage message, FriendlyByteBuf buf) {
        buf.writeDouble(message.getPosition().x);
        buf.writeDouble(message.getPosition().y);
        buf.writeDouble(message.getPosition().z);
    }

    @Override
    public void Handle(Level world, Player player) {
        Player clientPlayer = ManaAndArtifice.instance.proxy.getClientPlayer();
        Opt<IPlayerMagic> magicCap = Opt.of(PlayerMagicProvider.get(clientPlayer));
        if (magicCap.isPresent()) {
            IPlayerMagic magicProperties = magicCap.orElse(null);
            if (magicProperties != null) {
                magicProperties.setLiftPosition(this.getPosition());
            }
        }
    }
}
