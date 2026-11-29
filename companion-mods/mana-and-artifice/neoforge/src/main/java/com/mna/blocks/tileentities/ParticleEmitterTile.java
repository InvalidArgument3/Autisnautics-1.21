package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.gui.containers.particle.ParticleEmissionContainer;
import com.mna.particles.emitter.EmitterData;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import com.mna.port.Nbt;

public class ParticleEmitterTile extends BlockEntity implements MenuProvider, Consumer<FriendlyByteBuf> {
    private EmitterData _data = new EmitterData();

    public ParticleEmitterTile(BlockPos pos, BlockState state) {
        super(TileEntityInit.PARTICLE_EMITTER.get(), pos, state);
    }

    public static void ClientTick(Level level, BlockPos pos, BlockState state, ParticleEmitterTile tile) {
        if (!level.hasNeighborSignal(pos)) {
            tile._data.spawn(level, Vec3.atCenterOf(pos), new Vec3(1.0, 0.0, 0.0));
        }
    }

    public EmitterData getData() {
        return this._data;
    }

    public void setData(CompoundTag data) {
        this._data = EmitterData.fromTag(data);
        this.setChanged();
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag base = super.getUpdateTag(pRegistries);
        base.put("data", this._data.getTag());
        return base;
    }

    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        this._data = EmitterData.fromTag(tag.getCompound("data"));
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag data = pkt.getTag();
        this._data = EmitterData.fromTag(data.getCompound("data"));
    }

    public void saveAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        compound.put("data", this._data.getTag());
    }

    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        if (compound.contains("data")) {
            this._data = EmitterData.fromTag(compound.getCompound("data"));
        }

        super.loadAdditional(compound, pRegistries);
    }

    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        return new ParticleEmissionContainer(i, inventory, this._data, this.getBlockPos());
    }

    public Component getDisplayName() {
        return Component.literal("");
    }

    public void accept(FriendlyByteBuf t) {
        t.writeNbt(this._data.getTag());
        t.writeLong(this.getBlockPos().asLong());
    }
}
