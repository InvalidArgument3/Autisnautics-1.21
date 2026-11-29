package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.blocks.tileentities.ParticleEmitterTile;
import com.mna.capabilities.particles.ParticleAura;
import com.mna.capabilities.particles.ParticleAuraProvider;
import com.mna.network.ServerMessageDispatcher;
import com.mna.network.messages.BaseServerMessage;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.mna.port.capabilities.Opt;
import com.mna.port.Nbt;

public class AuraSyncMessageToServer extends BaseServerMessage {
    private int entityID;
    private CompoundTag tag;
    private BlockPos pos;

    private AuraSyncMessageToServer() {
        this.messageIsValid = false;
    }

    private AuraSyncMessageToServer(int entityID, CompoundTag tag) {
        this();
        this.entityID = entityID;
        this.tag = tag;
        this.messageIsValid = true;
    }

    public AuraSyncMessageToServer(BlockPos pos, CompoundTag tag) {
        this();
        this.tag = tag;
        this.pos = pos;
        this.messageIsValid = true;
    }

    public int getEntityID() {
        return this.entityID;
    }

    public CompoundTag getTag() {
        return this.tag;
    }

    @Nullable
    public BlockPos getBlockPos() {
        return this.pos;
    }

    public boolean isBlock() {
        return this.pos != null;
    }

    public static AuraSyncMessageToServer decode(FriendlyByteBuf buf) {
        AuraSyncMessageToServer msg = new AuraSyncMessageToServer();

        try {
            if (buf.readBoolean()) {
                msg.entityID = buf.readInt();
            } else {
                msg.pos = BlockPos.of(buf.readLong());
            }

            msg.tag = ((net.minecraft.nbt.CompoundTag) buf.readNbt(net.minecraft.nbt.NbtAccounter.unlimitedHeap()));
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading MAPFXSyncRequestMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(AuraSyncMessageToServer msg, FriendlyByteBuf buf) {
        if (msg.pos == null) {
            buf.writeBoolean(true);
            buf.writeInt(msg.getEntityID());
        } else {
            buf.writeBoolean(false);
            buf.writeLong(msg.pos.asLong());
        }

        buf.writeNbt(msg.tag);
    }

    public static AuraSyncMessageToServer fromPlayer(Player player) {
        Opt<ParticleAura> aura = Opt.of(ParticleAuraProvider.get(player));
        CompoundTag tag = aura.isPresent() ? aura.resolve().get().save() : new CompoundTag();
        return new AuraSyncMessageToServer(player.getId(), tag);
    }

    public static AuraSyncMessageToServer fromTile(ParticleEmitterTile tile) {
        return new AuraSyncMessageToServer(tile.getBlockPos(), tile.getData().getTag());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        if (this.isBlock()) {
            BlockEntity be = player.level().getBlockEntity(this.getBlockPos());
            if (be != null && be instanceof ParticleEmitterTile pEmitter) {
                pEmitter.setData(this.tag);
                ServerMessageDispatcher.sendAuraSyncMessage(pEmitter);
            }
        } else if (player.getGameProfile() != null
            && player.getGameProfile().getId() != null
            && (ManaAndArtifice.instance.isDebug || ManaAndArtifice.instance.enabled_auras.contains(player.getGameProfile().getId()))) {
            Opt.of(ParticleAuraProvider.get(player)).ifPresent(a -> {
                a.load(this.tag);
                ServerMessageDispatcher.sendAuraSyncMessage(player);
            });
        }
    }
}
