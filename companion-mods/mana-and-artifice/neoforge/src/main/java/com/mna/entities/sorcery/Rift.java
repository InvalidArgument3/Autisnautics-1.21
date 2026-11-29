package com.mna.entities.sorcery;

import com.mna.gui.containers.providers.NamedRift;
import com.mna.tools.GuiTools;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import com.mna.port.Menus;

public class Rift extends Entity implements IEntityWithComplexSpawn {
    private static final String KEY_AGE = "age";
    private static final String KEY_IS_ENDERCHEST = "isEnderchest";
    private int age = 0;
    private boolean isEnderChest = false;

    public Rift(EntityType<?> entityTypeIn, Level worldIn) {
        super(entityTypeIn, worldIn);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    public void tick() {
        this.setAge(this.getAge() + 1);
        if (this.getAge() >= 200 && !this.level().isClientSide()) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    public InteractionResult interactAt(Player player, Vec3 vec, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            if (this.isEnderChest) {
                GuiTools.openEnderChest(player);
            } else {
                Menus.openScreen((ServerPlayer)player, new NamedRift());
            }
        }

        return InteractionResult.SUCCESS;
    }

    public void baseTick() {
    }

    protected void defineSynchedData() {
    }

    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("age")) {
            this.setAge(compound.getInt("age"));
        }

        if (compound.contains("isEnderchest")) {
            this.setEnderChest(compound.getBoolean("isEnderchest"));
        }
    }

    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("age", this.getAge());
        compound.putBoolean("isEnderchest", this.isEnderChest);
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public boolean isAttackable() {
        return false;
    }

    public boolean isPickable() {
        return true;
    }

    public int getAge() {
        return this.age;
    }

    public boolean getIsEnderChest() {
        return this.isEnderChest;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public void setEnderChest(boolean enderChest) {
        this.isEnderChest = enderChest;
    }

        @Override
        public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(this.age);
        buffer.writeBoolean(this.isEnderChest);
    }

        @Override
        public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        this.age = additionalData.readInt();
        this.isEnderChest = additionalData.readBoolean();
    }
}
