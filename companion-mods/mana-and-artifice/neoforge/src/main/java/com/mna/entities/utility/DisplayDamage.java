package com.mna.entities.utility;

import com.mna.api.config.GeneralConfigValues;
import com.mna.entities.EntityInit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class DisplayDamage extends Entity implements IEntityWithComplexSpawn {
    public static final int AGE_TIME = 30;
    public static final int FADE_OUT_START = 10;
    public static final int FADE_OUT_DURATION = 20;
    public static final int DEFAULT_COLOR = 16777215;
    float amount = 0.0F;
    int textColor = 16777215;

    public DisplayDamage(EntityType<?> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    public DisplayDamage(Level pLevel, DamageSource source, float amount) {
        this(EntityInit.DAMAGE_NUMBERS.get(), pLevel);
        this.amount = amount;
        GeneralConfigValues.InsightDamageColors.stream().filter(s -> s.contains(source.getMsgId() + ":")).findFirst().ifPresent(s -> {
            String color = s.split(":")[1];

            try {
                this.textColor = Integer.decode(color.replace("0x", "#"));
            } catch (Throwable var4) {
            }
        });
    }

    public void tick() {
        if (++this.tickCount >= 30) {
            this.remove(RemovalReason.DISCARDED);
        }

        this.move(MoverType.SELF, new Vec3(0.0, 0.01F, 0.0));
    }

    public float getAmount() {
        return this.amount;
    }

    public int getColor() {
        return this.textColor | this.getTextAlpha() << 24;
    }

    public int getTextAlpha() {
        return this.tickCount < 10 ? 255 : 255 - 255 * (this.tickCount - 10) / 20;
    }

    protected void defineSynchedData() {
    }

    protected void readAdditionalSaveData(CompoundTag pCompound) {
    }

    protected void addAdditionalSaveData(CompoundTag pCompound) {
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

        @Override
        public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        buffer.writeFloat(this.amount);
        buffer.writeInt(this.textColor);
    }

        @Override
        public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        this.amount = additionalData.readFloat();
        this.textColor = additionalData.readInt();
    }
}
