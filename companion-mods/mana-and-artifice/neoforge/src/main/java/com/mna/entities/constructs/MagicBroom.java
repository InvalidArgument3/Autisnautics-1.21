package com.mna.entities.constructs;

import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.entities.EntityInit;
import com.mna.items.ItemInit;
import com.mna.tools.InventoryUtilities;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import com.mna.port.capabilities.Opt;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.Caps;

public class MagicBroom extends AbstractGolem {
    private static final float detection_radius = 16.0F;
    private static final float detection_height = 4.0F;
    private static final float max_distance_from_container = 48.0F;
    private static final float movement_speed = 0.4F;
    public static final int BROOM_TYPE_NORMAL = 0;
    public static final int BROOM_TYPE_VORTEX = 1;
    private static final Predicate<ItemEntity> ITEM_SELECTOR = e -> e.getPersistentData().contains("PreventRemoteMovement")
        ? false
        : !e.hasPickUpDelay() && e.isAlive();
    private int deposit_counter = 0;
    private boolean depositing = false;
    private static final EntityDataAccessor<BlockPos> CONTAINER_POSITION = SynchedEntityData.defineId(MagicBroom.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> BROOM_TYPE = SynchedEntityData.defineId(MagicBroom.class, EntityDataSerializers.INT);
    private static final String KEY_TARGETPOS = "magic_broom_targetPosition";
    private static final String KEY_BROOM_TYPE = "magic_broom_type";
    private float moveCounter = 0.0F;
    private float moveRotation = 0.0F;

    public MagicBroom(EntityType<? extends AbstractGolem> type, Level worldIn) {
        super(type, worldIn);
        this.setCanPickUpLoot(true);
    }

    public float maxUpStep() {
        return 1.8F;
    }

    public static Builder getGlobalAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(NeoForgeMod.SWIM_SPEED, 2.0);
    }

    private void updateRotations() {
        if (Math.abs(this.getDeltaMovement().length()) > 0.1F) {
            this.moveCounter += 0.3F;
            this.moveRotation = (float)Math.sin(this.moveCounter) - (float)Math.sin(this.moveCounter - 1.0F);
            if ((int)this.moveCounter % 3 == 0 && this.level().isClientSide()) {
                this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.GRASS_STEP, SoundSource.NEUTRAL, 0.25F, 1.0F, false);
            }
        } else {
            this.moveCounter = 1.57F;
            if (this.moveRotation > 0.0F) {
                this.moveRotation -= 0.1F;
                if (this.moveRotation < 0.0F) {
                    this.moveRotation = 0.0F;
                }
            } else if (this.moveRotation < 0.0F) {
                this.moveRotation += 0.1F;
                if (this.moveRotation > 0.0F) {
                    this.moveRotation = 0.0F;
                }
            }
        }
    }

    public float getRotation() {
        return this.moveRotation;
    }

    public MagicBroom(Level worldIn) {
        super(EntityInit.MAGIC_BROOM.get(), worldIn);
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MagicBroom.FindItemsGoal());
        this.goalSelector.addGoal(2, new MagicBroom.DepositItemsGoal());
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CONTAINER_POSITION, BlockPos.ZERO);
        builder.define(BROOM_TYPE, 0);
    }

    public int getBroomType() {
        return (Integer)this.entityData.get(BROOM_TYPE);
    }

    public void setBroomType(int type) {
        this.entityData.set(BROOM_TYPE, type);
    }

    public void tick() {
        super.tick();
        if (this.getBroomType() == 1) {
            if (this.level().isClientSide()) {
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.AIR_ORBIT.get()).setScale(0.2F).setColor(10, 10, 10),
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        0.3F,
                        0.05F,
                        0.5
                    );
            }

            this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(16.0)).forEach(e -> {
                if (e != null && e.isAlive() && this.getSensing().hasLineOfSight(e)) {
                    Vec3 tPos = e.position();
                    Vec3 cPos = this.position();
                    Vec3 delta = cPos.subtract(tPos).normalize();
                    e.setDeltaMovement(delta.scale(0.15F));
                }
            });
        }
    }

    public InteractionResult interactAt(Player player, Vec3 vec, InteractionHand hand) {
        if (player.isShiftKeyDown() && !this.level().isClientSide() && this.isAlive()) {
            this.setCanPickUpLoot(false);
            this.remove(RemovalReason.DISCARDED);
            ItemEntity entity = new ItemEntity(
                this.level(),
                this.getX(),
                this.getY(),
                this.getZ(),
                new ItemStack(this.getBroomType() == 0 ? ItemInit.MAGIC_BROOM.get() : ItemInit.VORTEX_BROOM.get())
            );
            entity.setPickUpDelay(20);
            this.level().addFreshEntity(entity);
            this.dropAllDeathLoot(this.getLastDamageSource());
            return InteractionResult.SUCCESS;
        } else {
            return super.interactAt(player, vec, hand);
        }
    }

    public BlockPos getContainerPosition() {
        return (BlockPos)this.entityData.get(CONTAINER_POSITION);
    }

    public void setContainerPosition(BlockPos pos) {
        this.entityData.set(CONTAINER_POSITION, pos);
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    protected void playStepSound(BlockPos p_20135_, BlockState p_20136_) {
    }

    public boolean causeFallDamage(float distance, float damageMultiplier, DamageSource source) {
        return false;
    }

    public boolean isCustomNameVisible() {
        return false;
    }

    public boolean canHoldItem(ItemStack stack) {
        ItemStack curStack = this.getItemBySlot(EquipmentSlot.MAINHAND);
        return curStack.isEmpty() ? true : curStack.getItem() == stack.getItem() && curStack.getCount() <= curStack.getMaxStackSize() - stack.getCount();
    }

    public void aiStep() {
        super.aiStep();
        this.updateRotations();
        if (this.level().isClientSide() && Math.abs(this.getDeltaMovement().length()) > 0.1F) {
            float particle_spread = 0.05F;
            Vec3 velocity = new Vec3(-0.05F + Math.random() * 0.1F, 0.025F, -0.05F + Math.random() * 0.1F);
            this.level()
                .addParticle(
                    new MAParticleType(ParticleInit.DUST.get()),
                    this.getX() + (-particle_spread + Math.random() * particle_spread * 2.0),
                    this.getY() + (-particle_spread + Math.random() * particle_spread * 2.0),
                    this.getZ() + (-particle_spread + Math.random() * particle_spread * 2.0),
                    velocity.x,
                    velocity.y,
                    velocity.z
                );
        }

        if (this.isAlive()) {
            for (ItemEntity itementity : this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(3.0, 0.25, 3.0))) {
                if (itementity.isAlive() && !itementity.getItem().isEmpty() && !itementity.hasPickUpDelay()) {
                    this.pickUpItem(itementity);
                }
            }
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypes.IN_WALL) ? false : super.hurt(source, amount);
    }

    protected void pickUpItem(ItemEntity itemEntity) {
        if (!itemEntity.hasPickUpDelay() && !itemEntity.level().isClientSide()) {
            ItemStack mhStack = this.getItemBySlot(EquipmentSlot.MAINHAND);
            ItemStack groundStack = itemEntity.getItem();
            if (mhStack.isEmpty()) {
                this.setItemSlot(EquipmentSlot.MAINHAND, groundStack);
                this.take(itemEntity, mhStack.getCount());
                itemEntity.remove(RemovalReason.DISCARDED);
            } else if (ItemStack.matches(groundStack, mhStack)) {
                int space = mhStack.getMaxStackSize() - mhStack.getCount();
                int qtyCollected = Math.min(space, groundStack.getCount());
                ItemStack pickupStack = groundStack.split(qtyCollected);
                mhStack.setCount(mhStack.getCount() + pickupStack.getCount());
                this.setItemSlot(EquipmentSlot.MAINHAND, mhStack);
                if (groundStack.getCount() <= 0) {
                    itemEntity.remove(RemovalReason.DISCARDED);
                } else {
                    itemEntity.setItem(groundStack);
                }
            }
        }
    }

    protected void dropAllDeathLoot(DamageSource damageSourceIn) {
        ItemStack itemstack = this.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!itemstack.isEmpty()) {
            this.spawnAtLocation(itemstack);
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        BlockPos target = this.getContainerPosition();
        CompoundTag targetPos = new CompoundTag();
        targetPos.putInt("x", target.getX());
        targetPos.putInt("y", target.getY());
        targetPos.putInt("z", target.getZ());
        compound.put("magic_broom_targetPosition", targetPos);
        compound.putInt("magic_broom_type", (Integer)this.entityData.get(BROOM_TYPE));
    }

    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("magic_broom_targetPosition")) {
            CompoundTag targetPos = compound.getCompound("magic_broom_targetPosition");
            this.setContainerPosition(new BlockPos(targetPos.getInt("x"), targetPos.getInt("y"), targetPos.getInt("z")));
        }

        if (compound.contains("magic_broom_type")) {
            this.entityData.set(BROOM_TYPE, compound.getInt("magic_broom_type"));
        }
    }

    class DepositItemsGoal extends Goal {
        private BlockEntity targetTE;
        private boolean abort = false;

        public DepositItemsGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        public boolean canUse() {
            if (this.abort) {
                this.abort = false;
                return false;
            } else {
                return MagicBroom.this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()
                    ? false
                    : MagicBroom.this.blockPosition().closerThan(MagicBroom.this.getContainerPosition(), 48.0);
            }
        }

        public void stop() {
            super.stop();
            MagicBroom.this.depositing = false;
            MagicBroom.this.deposit_counter = 10;
        }

        public void start() {
            BlockPos target = MagicBroom.this.getContainerPosition();
            MagicBroom.this.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), 0.4F);
            this.targetTE = MagicBroom.this.getCommandSenderWorld().getBlockEntity(MagicBroom.this.getContainerPosition());
            this.abort = false;
        }

        public void tick() {
            if (this.targetTE == null) {
                this.abort = true;
            } else {
                Opt<IItemHandler> handler = Caps.itemHandler(this.targetTE, Direction.UP);
                Player player = FakePlayerFactory.getMinecraft((ServerLevel)MagicBroom.this.level());
                if (!handler.isPresent()) {
                    this.abort = true;
                } else {
                    ItemStack activeStack = MagicBroom.this.getItemBySlot(EquipmentSlot.MAINHAND);
                    BlockPos target = MagicBroom.this.getContainerPosition();
                    double dist = MagicBroom.this.distanceToSqr(target.getX(), target.getY(), target.getZ());
                    if (dist < 4.0) {
                        MagicBroom.this.navigation.stop();
                        if (!MagicBroom.this.depositing) {
                            MagicBroom.this.depositing = true;
                            if (this.targetTE instanceof Container) {
                                ((Container)this.targetTE).startOpen(player);
                            }
                        }

                        if (MagicBroom.this.deposit_counter <= 0) {
                            MagicBroom.this.deposit_counter = 10;
                            if (InventoryUtilities.mergeIntoInventory(handler.resolve().get(), activeStack, 10)) {
                                MagicBroom.this.depositing = false;
                            }
                        } else {
                            MagicBroom.this.deposit_counter--;
                        }

                        if (!MagicBroom.this.depositing && this.targetTE instanceof Container) {
                            ((Container)this.targetTE).stopOpen(player);
                        }
                    } else {
                        MagicBroom.this.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), 0.4F);
                    }
                }
            }
        }
    }

    class FindItemsGoal extends Goal {
        private BlockPos originPos;
        private boolean abort = false;
        private ArrayList<Integer> ignoredEntityIDs;
        private int stuck_count;
        private Vec3 last_pos;

        public FindItemsGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
            this.ignoredEntityIDs = new ArrayList<>();
        }

        public boolean canUse() {
            if (MagicBroom.this.depositing) {
                return false;
            }

            if (this.abort) {
                this.abort = false;
                return false;
            }

            List<ItemEntity> list = MagicBroom.this.level()
                .getEntitiesOfClass(
                    ItemEntity.class,
                    MagicBroom.this.getBoundingBox().inflate(16.0, 4.0, 16.0),
                    e -> MagicBroom.this.getSensing().hasLineOfSight(e) ? MagicBroom.ITEM_SELECTOR.test(e) : false
                );
            if (!list.isEmpty()) {
                ItemStack stack = MagicBroom.this.getItemBySlot(EquipmentSlot.MAINHAND);
                if (stack.getCount() == stack.getMaxStackSize()) {
                    return false;
                }

                if (stack.isEmpty()) {
                    return true;
                }

                for (ItemEntity item : list) {
                    if (item.getItem().getItem() == MagicBroom.this.getItemBySlot(EquipmentSlot.MAINHAND).getItem()) {
                        return true;
                    }
                }
            }

            return false;
        }

        public void tick() {
            if (this.originPos != null && MagicBroom.this.level().isLoaded(this.originPos)) {
                if (this.last_pos != null && MagicBroom.this.position().distanceTo(this.last_pos) < 0.25) {
                    this.stuck_count++;
                } else {
                    this.stuck_count = 0;
                }

                ItemStack itemstack = MagicBroom.this.getItemBySlot(EquipmentSlot.MAINHAND);
                ItemEntity pickupTarget = null;
                if (itemstack.isEmpty()) {
                    List<ItemEntity> list = MagicBroom.this.level()
                        .getEntitiesOfClass(
                            ItemEntity.class,
                            new AABB(this.originPos).inflate(16.0, 4.0, 16.0),
                            e -> !this.ignoredEntityIDs.contains(e.getId()) && MagicBroom.ITEM_SELECTOR.test(e)
                        );
                    if (!list.isEmpty()) {
                        pickupTarget = list.get(0);
                    }
                } else {
                    List<ItemEntity> list = MagicBroom.this.level()
                        .getEntitiesOfClass(
                            ItemEntity.class,
                            new AABB(this.originPos).inflate(16.0, 4.0, 16.0),
                            item -> !this.ignoredEntityIDs.contains(item.getId())
                                && !item.hasPickUpDelay()
                                && item.isAlive()
                                && item.getItem().getItem() == itemstack.getItem()
                        );
                    if (!list.isEmpty() && itemstack.getCount() < itemstack.getMaxStackSize()) {
                        pickupTarget = list.get(0);
                    }
                }

                if (pickupTarget != null && (this.stuck_count == 20 || !MagicBroom.this.getNavigation().moveTo(pickupTarget, 0.4F))) {
                    this.ignoredEntityIDs.add(pickupTarget.getId());
                    this.stuck_count = 0;
                }
            } else {
                this.abort = true;
            }
        }

        public void start() {
            this.ignoredEntityIDs.clear();
            this.stuck_count = 0;
            this.last_pos = null;
            this.originPos = MagicBroom.this.getContainerPosition();
            this.abort = false;
            List<ItemEntity> list = MagicBroom.this.level()
                .getEntitiesOfClass(
                    ItemEntity.class,
                    MagicBroom.this.getBoundingBox().inflate(16.0, 1.0, 16.0),
                    e -> MagicBroom.this.getSensing().hasLineOfSight(e) ? MagicBroom.ITEM_SELECTOR.test(e) : false
                );
            if (!list.isEmpty()) {
                MagicBroom.this.getNavigation().moveTo(list.get(0), 0.4F);
            }
        }
    }
}
