package com.mna.entities.constructs;

import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.entities.EntityInit;
import com.mna.items.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Boat.Status;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.common.NeoForgeMod;

public class BubbleBoat extends Boat {
    private static final EntityDataAccessor<Byte> UPGRADE = SynchedEntityData.defineId(BubbleBoat.class, EntityDataSerializers.BYTE);
    private float boatRotation = 0.0F;
    private float prevBoatRotation = 0.0F;

    public BubbleBoat(EntityType<? extends BubbleBoat> p_i50129_1_, Level p_i50129_2_) {
        super(p_i50129_1_, p_i50129_2_);
        this.blocksBuilding = true;
    }

    public float getBoatRotation(float partialTicks) {
        return Mth.lerp(partialTicks, this.prevBoatRotation, this.boatRotation);
    }

    public BubbleBoat(Level worldIn, double x, double y, double z) {
        this(EntityInit.BUBBLE_BOAT.get(), worldIn);
        this.setPos(x, y, z);
        this.setDeltaMovement(Vec3.ZERO);
        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    public BubbleBoat setBrimstone() {
        this.entityData.set(UPGRADE, (byte)1);
        return this;
    }

    public boolean isBrimstone() {
        return (Byte)this.entityData.get(UPGRADE) == 1;
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(UPGRADE, (byte)0);
    }

    public void tick() {
        this.underwaterControl();
        this.handleSpecialLavaProperties();
        super.tick();
        if (this.level().isClientSide() && this.getPassengers().size() > 0 && this.status != Status.IN_AIR && this.status != Status.ON_LAND) {
            float RADIUS = 3.0F;
            Vec3 OFFSET = new Vec3(-1.0, -0.25, -1.0);
            Vec3 VELOCITY = new Vec3(-0.01F + Math.random() * 0.02F, -0.01F + Math.random() * 0.02F, -0.01F + Math.random() * 0.02F);
            int amount = (int)Math.ceil(this.getDeltaMovement().length() * 25.0);

            for (int i = 0; i < amount; i++) {
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.WATER.get()),
                        OFFSET.x + this.getX() + Math.random() * RADIUS,
                        OFFSET.y + this.getY() + Math.random() * RADIUS,
                        OFFSET.z + this.getZ() + Math.random() * RADIUS,
                        VELOCITY.x,
                        VELOCITY.y,
                        VELOCITY.z
                    );
            }
        }

        this.prevBoatRotation = this.boatRotation;
        if (this.getPassengers().size() > 0) {
            double motionMagnitude = this.getDeltaMovement().length() * 0.25;
            if (motionMagnitude > 0.001) {
                this.boatRotation = (float)(this.boatRotation - motionMagnitude);
                this.boatRotation = (float)(this.boatRotation % (Math.PI * 2));
            }
        } else {
            double halfPi = Math.PI / 2;
            this.boatRotation -= 0.1F;
            if (Math.abs(this.boatRotation) % halfPi <= 0.1F) {
                this.boatRotation = 0.0F;
                this.prevBoatRotation = 0.0F;
            }
        }
    }

    public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
        if (type == NeoForgeMod.WATER_TYPE.value()) {
            return true;
        } else {
            return type == NeoForgeMod.LAVA_TYPE.value() ? this.isBrimstone() : false;
        }
    }

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) {
        return this.isBrimstone() ? true : super.ignoreExplosion(explosion);
    }

    public boolean fireImmune() {
        return this.isBrimstone() ? true : super.fireImmune();
    }

    public boolean displayFireAnimation() {
        return this.isBrimstone() ? false : super.displayFireAnimation();
    }

    protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
        if (this.isInLava() && this.isBrimstone()) {
            this.fallDistance = 0.0F;
        }

        super.checkFallDamage(y, onGroundIn, state, pos);
    }

    private void underwaterControl() {
        this.outOfControlTicks = 0.0F;
        if ((this.status == Status.UNDER_WATER || this.status == Status.UNDER_FLOWING_WATER) && this.getPassengers().size() > 0) {
            double yVel = Math.min(this.getDeltaMovement().y + 0.2F, 2.0);
            this.setDeltaMovement(new Vec3(this.getDeltaMovement().x, yVel, this.getDeltaMovement().z));
        }
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public Item getDropItem() {
        return this.entityData.get(UPGRADE) == 0 ? ItemInit.BUBBLE_BOAT.get() : ItemInit.BRIMSTONE_BOAT.get();
    }

    private void handleSpecialLavaProperties() {
        if (this.isInLava()) {
            this.getPassengers()
                .forEach(
                    e -> {
                        if (e instanceof LivingEntity
                            && (((LivingEntity)e).getEffect(MobEffects.FIRE_RESISTANCE) == null || ((LivingEntity)e).getEffect(MobEffects.FIRE_RESISTANCE).getDuration() < 20)) {
                            ((LivingEntity)e).addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
                        }
                    }
                );
            this.setOnGround(false);
            CollisionContext iselectioncontext = CollisionContext.of(this);
            if (iselectioncontext.isAbove(LiquidBlock.STABLE_SHAPE, this.blockPosition(), true)
                && !this.level().getFluidState(this.blockPosition().above()).is(FluidTags.LAVA)) {
                this.setOnGround(true);
            } else {
                this.setDeltaMovement(this.getDeltaMovement().x, this.getDeltaMovement().y * 0.5 + 0.05, this.getDeltaMovement().z);
            }
        }
    }

    public float maxUpStep() {
        return this.isInLava() ? 2.0F : 1.0F;
    }

    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 1;
    }

    public boolean shouldRiderSit() {
        return false;
    }

    public double getPassengersRidingOffset() {
        return 0.3;
    }
}
