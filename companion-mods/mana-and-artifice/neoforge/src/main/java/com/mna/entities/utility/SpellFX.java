package com.mna.entities.utility;

import com.mna.api.spells.base.ISpellDefinition;
import com.mna.spells.crafting.SpellRecipe;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;

public class SpellFX extends Entity {
    private static final EntityDataAccessor<CompoundTag> SPELL_RECIPE = SynchedEntityData.defineId(SpellFX.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> SFX = SynchedEntityData.defineId(SpellFX.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CASTER_ID = SynchedEntityData.defineId(SpellFX.class, EntityDataSerializers.INT);
    private SpellRecipe _cachedRecipe;
    private int age = 0;
    private boolean playedSound = false;

    public SpellFX(EntityType<?> entityTypeIn, Level worldIn) {
        super(entityTypeIn, worldIn);
    }

    public void tick() {
        if (!this.playedSound) {
            this.getRecipe()
                .iterateComponents(
                    c -> {
                        if (c.getPart().SoundEffect() != null) {
                            this.level()
                                .playSound(
                                    this.getCaster(this.level()),
                                    this.blockPosition(),
                                    c.getPart().SoundEffect(),
                                    SoundSource.PLAYERS,
                                    c.getPart().getSoundVolume(),
                                    (float)(0.9F + Math.random() * 0.1F)
                                );
                        }
                    }
                );
            this.playedSound = true;
        }

        if (this.level().isClientSide() && this.getRecipe() != null) {
            this.getRecipe()
                .iterateComponents(
                    c -> c.getPart()
                        .SpawnParticles(this.level(), this.position(), this.getDeltaMovement(), this.age, this.getCaster(this.level()), this.getRecipe())
                );
        }

        this.age++;
        if (this.age >= 100) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    public boolean isAttackable() {
        return false;
    }

    public boolean isPushable() {
        return false;
    }

    public boolean isPickable() {
        return false;
    }

    public boolean canBeCollidedWith() {
        return false;
    }

    public void push(double x, double y, double z) {
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(SFX, -1);
        builder.define(CASTER_ID, -1);
        builder.define(SPELL_RECIPE, new CompoundTag());
    }

    public void setRecipe(ISpellDefinition recipe) {
        CompoundTag nbt = new CompoundTag();
        recipe.writeToNBT(nbt);
        this.entityData.set(SPELL_RECIPE, nbt);
    }

    @Nullable
    private SpellRecipe getRecipe() {
        if (this._cachedRecipe == null) {
            CompoundTag nbt = (CompoundTag)this.entityData.get(SPELL_RECIPE);
            this._cachedRecipe = SpellRecipe.fromNBT(nbt);
        }

        return this._cachedRecipe;
    }

    public void setCaster(@Nullable LivingEntity caster) {
        if (caster != null) {
            this.entityData.set(CASTER_ID, caster.getId());
        }
    }

    @Nullable
    public LivingEntity getCaster(Level world) {
        int id = (Integer)this.entityData.get(CASTER_ID);

        try {
            Entity e = world.getEntity(id);
            if (e instanceof LivingEntity) {
                return (LivingEntity)e;
            }
        } catch (Exception var4) {
        }

        return null;
    }

    protected void readAdditionalSaveData(CompoundTag compound) {
    }

    protected void addAdditionalSaveData(CompoundTag compound) {
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }
}
