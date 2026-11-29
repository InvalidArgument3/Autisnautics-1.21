package com.mna.entities.boss.effects;

import com.mna.ManaAndArtifice;
import com.mna.api.sound.SFX;
import com.mna.entities.UtilityEntityBase;
import com.mna.entities.boss.DemonLord;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class DemonReturnPortal extends UtilityEntityBase implements IEntityWithComplexSpawn {
    private DemonLord focus;

    public DemonReturnPortal(EntityType<?> entityTypeIn, Level worldIn) {
        super(entityTypeIn, worldIn);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.age >= 180 && !this.level().isClientSide()) {
            this.remove(RemovalReason.DISCARDED);
        }

        if (this.level().isClientSide()) {
            float bbWidth = this.getBbWidth() / 2.0F;
            float bbWidthHalf = -bbWidth / 2.0F;
            Vec3 pos = this.position()
                .add(bbWidthHalf, bbWidthHalf, bbWidthHalf)
                .add(bbWidth * Math.random(), bbWidth * Math.random(), bbWidth * Math.random());
            this.level()
                .addParticle(ParticleTypes.LAVA, pos.x, pos.y, pos.z, -0.5 + Math.random(), Math.random(), -0.5 + Math.random());
        }
    }

    public void setFocus(DemonLord focus) {
        this.focus = focus;
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (this.level().isClientSide()) {
            ManaAndArtifice.instance.proxy.playEntityAliveLoopingSound(SFX.Loops.DEMON_SUMMON, this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.level().isClientSide()) {
            ManaAndArtifice.instance.proxy.playEntityAliveLoopingSound(SFX.Loops.DEMON_SUMMON, this);
        }
    }

    protected void defineSynchedData() {
    }

    protected void readAdditionalSaveData(CompoundTag pCompound) {
    }

    protected void addAdditionalSaveData(CompoundTag pCompound) {
    }

        @Override
        public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        if (this.focus != null) {
            buffer.writeBoolean(true);
            buffer.writeInt(this.focus.getId());
        } else {
            buffer.writeBoolean(false);
        }
    }

        @Override
        public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        if (additionalData.readBoolean()) {
            int entityID = additionalData.readInt();
            Entity e = this.level().getEntity(entityID);
            if (e != null && e instanceof DemonLord) {
                this.focus = (DemonLord)e;
            }
        }
    }
}
