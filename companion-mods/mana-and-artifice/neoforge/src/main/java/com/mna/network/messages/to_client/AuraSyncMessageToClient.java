package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.blocks.tileentities.ParticleEmitterTile;
import com.mna.capabilities.particles.ParticleAura;
import com.mna.capabilities.particles.ParticleAuraProvider;
import com.mna.network.messages.BaseClientMessage;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.mna.port.capabilities.Opt;
import com.mna.port.Nbt;

public class AuraSyncMessageToClient extends BaseClientMessage {
    private int entityID;
    private CompoundTag tag;
    private BlockPos pos;

    private AuraSyncMessageToClient() {
        this.messageIsValid = false;
    }

    private AuraSyncMessageToClient(int entityID, CompoundTag tag) {
        this();
        this.entityID = entityID;
        this.tag = tag;
        this.messageIsValid = true;
    }

    public AuraSyncMessageToClient(BlockPos pos, CompoundTag tag) {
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

    public static AuraSyncMessageToClient decode(FriendlyByteBuf buf) {
        AuraSyncMessageToClient msg = new AuraSyncMessageToClient();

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

    public static void encode(AuraSyncMessageToClient msg, FriendlyByteBuf buf) {
        if (msg.pos == null) {
            buf.writeBoolean(true);
            buf.writeInt(msg.getEntityID());
        } else {
            buf.writeBoolean(false);
            buf.writeLong(msg.pos.asLong());
        }

        buf.writeNbt(msg.tag);
    }

    public static AuraSyncMessageToClient fromPlayer(Player player) {
        Opt<ParticleAura> aura = Opt.of(ParticleAuraProvider.get(player));
        CompoundTag tag = aura.isPresent() ? aura.resolve().get().save() : new CompoundTag();
        return new AuraSyncMessageToClient(player.getId(), tag);
    }

    public static AuraSyncMessageToClient fromTile(ParticleEmitterTile tile) {
        return new AuraSyncMessageToClient(tile.getBlockPos(), tile.getData().getTag());
    }

    @Override
    public void Handle(Level world, Player player) {
        if (this.isBlock() && world.isLoaded(this.getBlockPos())) {
            BlockEntity be = world.getBlockEntity(this.getBlockPos());
            if (be != null && be instanceof ParticleEmitterTile peTile) {
                peTile.setData(this.tag);
            }
        } else {
            Entity entity = world.getEntity(this.getEntityID());
            if (entity != null && entity instanceof Player resolvedPlayer) {
                Opt.of(ParticleAuraProvider.get(resolvedPlayer)).ifPresent(a -> a.load(this.tag));
            }
        }
    }
}
