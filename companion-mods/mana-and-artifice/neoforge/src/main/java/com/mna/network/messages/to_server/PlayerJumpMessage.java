package com.mna.network.messages.to_server;

import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.enchantments.framework.EnchantmentInit;
import com.mna.network.ServerMessageDispatcher;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class PlayerJumpMessage extends BaseServerMessage {
    public PlayerJumpMessage() {
        this.messageIsValid = true;
    }

    public static final PlayerJumpMessage decode(FriendlyByteBuf buf) {
        PlayerJumpMessage msg = new PlayerJumpMessage();
        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(PlayerJumpMessage message, FriendlyByteBuf buf) {
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        if (!player.isInWater()) {
            int enchLevel = player.getItemBySlot(EquipmentSlot.FEET).getEnchantmentLevel(EnchantmentInit.CLOUDSTEP.asHolder());
            Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
                if (m.getAirJumps() < enchLevel) {
                    m.incrementAirJumps(player);
                    player.jumpFromGround();
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                    ServerMessageDispatcher.sendCloudstepJumpMessage(player);
                }
            });
        }
    }
}
