package com.mna.blocks.tileentities;

import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.BlockInit;
import com.mna.blocks.artifice.SlipstreamGeneratorBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class SlipstreamGeneratorTile extends BlockEntity {
    private ArrayList<Entity> levitatingEntities;
    private int updateTicks = 1;
    private Direction levitateDir = null;
    private boolean playersOnly = true;
    private AABB bb = null;
    private static final int EFFECT_HEIGHT = 50;
    private static final int MAX_STACK = 5;
    private static final float VELOCITY_SCALE = 0.5999999F;
    private static final float STOP_THRESHOLD = 0.2F;
    private static final float VELOCITY_ADD = 0.2F;
    private static final float PLAYER_VELOCITY_ADD = 0.75F;

    public SlipstreamGeneratorTile(BlockPos pos, BlockState state) {
        super(TileEntityInit.SLIPSTREAM_GENERATOR.get(), pos, state);
        this.levitatingEntities = new ArrayList<>();
    }

    private Direction getLevitateDir() {
        if (this.levitateDir == null) {
            BlockState state = this.getBlockState();
            if (state.hasProperty(SlipstreamGeneratorBlock.FACING)) {
                this.levitateDir = (Direction)state.getValue(SlipstreamGeneratorBlock.FACING);
            } else {
                this.levitateDir = Direction.UP;
            }
        }

        return this.levitateDir;
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, SlipstreamGeneratorTile tile) {
        if (tile.updateTicks++ > 10) {
            tile.refreshPushAxis();
            tile.refreshEntityList();
            tile.updateTicks = 0;
        }

        if (tile.bb != null) {
            Iterator<Entity> it = tile.levitatingEntities.iterator();

            while (it.hasNext()) {
                Entity entity = it.next();
                if (entity instanceof Player) {
                    if (!tile.levitatePlayer((Player)entity, tile.getLevitateDir().getAxis())) {
                        it.remove();
                    }
                } else if (!tile.pushEntity(entity)) {
                    it.remove();
                }
            }
        }
    }

    private boolean pushEntity(Entity entity) {
        if (!this.entityIsValid(entity)) {
            return false;
        }

        entity.setDeltaMovement(Vec3.ZERO);
        entity.setDeltaMovement(this.getLevitateDir().getStepX() * 0.2F, this.getLevitateDir().getStepY() * 0.2F, this.getLevitateDir().getStepZ() * 0.2F);
        return true;
    }

    private boolean levitatePlayer(Player player, Axis axis) {
        if (!this.entityIsValid(player)) {
            return false;
        }

        this.slowPlayerDown(player, false);
        if (!player.isShiftKeyDown()) {
            if (axis == Axis.Y) {
                this.levitatePlayerYAxis(player);
            } else {
                this.levitatePlayerHorizontally(player, axis);
            }
        }

        if (this.getLevel().isClientSide()) {
            this.spawnParticles(player);
        }

        return true;
    }

    private void slowPlayerDown(Player player, boolean xz) {
        double x = player.getDeltaMovement().x;
        double y = player.getDeltaMovement().y * 0.5999999F;
        double z = player.getDeltaMovement().z;
        if (this.getLevitateDir().getAxis() == Axis.X) {
            x *= 0.5999999F;
        } else if (this.getLevitateDir().getAxis() == Axis.Z) {
            z *= 0.5999999F;
        }

        player.setDeltaMovement(x, y, z);
        if (Math.abs(player.getDeltaMovement().y) < 0.2F) {
            player.push(0.0, -player.getDeltaMovement().y, 0.0);
            player.fallDistance = 0.0F;
        } else {
            player.fallDistance--;
        }

        if (this.getLevitateDir().getAxis() == Axis.X && Math.abs(player.getDeltaMovement().x) < 0.2F) {
            player.push(-player.getDeltaMovement().x, 0.0, 0.0);
        }

        if (this.getLevitateDir().getAxis() == Axis.Z && Math.abs(player.getDeltaMovement().z) < 0.2F) {
            player.push(0.0, 0.0, -player.getDeltaMovement().z);
        }
    }

    private void levitatePlayerYAxis(Player player) {
        float pitch = player.getXRot();
        float factor = (pitch > 0.0F ? pitch - 10.0F : pitch + 10.0F) / -180.0F;
        if (Math.abs(pitch) > 10.0F) {
            player.move(MoverType.PLAYER, new Vec3(0.0, factor, 0.0));
        }
    }

    private void levitatePlayerHorizontally(Player player, Axis axis) {
        float factorX = 0.0F;
        float factorZ = 0.0F;
        Vec3 posX = new Vec3(1.0, 0.0, 0.0);
        Vec3 negX = new Vec3(-1.0, 0.0, 0.0);
        Vec3 posZ = new Vec3(0.0, 0.0, 1.0);
        Vec3 negZ = new Vec3(0.0, 0.0, -1.0);
        Vec3 playerH = new Vec3(player.getLookAngle().x, 0.0, player.getLookAngle().z);
        if (axis == Axis.X) {
            double dotPosX = posX.dot(playerH);
            double dotNegX = negX.dot(playerH);
            if (dotPosX > 0.2) {
                factorX = (float)dotPosX;
            } else if (dotNegX > 0.2) {
                factorX = (float)dotNegX * -1.0F;
            }

            factorX *= 0.75F;
        } else if (axis == Axis.Z) {
            double dotPosZ = posZ.dot(playerH);
            double dotNegZ = negZ.dot(playerH);
            if (dotPosZ > 0.2) {
                factorZ = (float)dotPosZ;
            } else if (dotNegZ > 0.2) {
                factorZ = (float)dotNegZ * -1.0F;
            }

            factorZ *= 0.75F;
        }

        double deltaY = this.getBlockPos().getY() - player.getY() + 0.5;
        float yThreshold = 0.1F;
        if (Math.abs(deltaY) < yThreshold) {
            deltaY = 0.0;
        } else if (deltaY != 0.0) {
            deltaY = yThreshold * Math.signum(deltaY);
        }

        if (Math.abs(factorX) > 0.0F || Math.abs(factorZ) > 0.0F || deltaY > 0.0) {
            player.move(MoverType.PLAYER, new Vec3(factorX, deltaY, factorZ));
        }
    }

    private void spawnParticles(Player player) {
        float pitch = player.getXRot();
        float factor = (pitch > 0.0F ? pitch - 10.0F : pitch + 10.0F) / -180.0F;
        if (player.isShiftKeyDown()) {
            factor = 0.01F;
        }

        for (int i = 0; i < 5; i++) {
            this.getLevel()
                .addParticle(
                    new MAParticleType(ParticleInit.AIR_ORBIT.get()).setScale(0.2F).setColor(10, 10, 10),
                    player.getX(),
                    player.isShiftKeyDown() ? player.getY() : player.getY() + factor + Math.random() * player.getBbHeight(),
                    player.getZ(),
                    0.1F,
                    factor,
                    1.0
                );
        }
    }

    private boolean entityIsValid(Entity player) {
        if (player != null && player.isAlive()) {
            Vec3 myPos = new Vec3(this.getBlockPos().getX() + 0.5, this.getBlockPos().getY() + 0.5, this.getBlockPos().getZ() + 0.5);
            if (player.getBoundingBox().intersects(this.bb)) {
                BlockHitResult result = this.level.clip(new ClipContext(player.getEyePosition(0.0F), myPos, Block.COLLIDER, Fluid.NONE, player));
                if (result.getType() == Type.MISS) {
                    return true;
                }

                if (result.getType() == Type.BLOCK) {
                    return result.getBlockPos().equals(this.getBlockPos());
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private void refreshEntityList() {
        this.levitatingEntities.clear();
        if (this.bb != null) {
            if (this.playersOnly) {
                this.levitatingEntities
                    .addAll(
                        this.getLevel()
                            .players()
                            .stream()
                            .filter(p -> this.entityIsValid(p) && !this.levitatingEntities.contains(p))
                            .collect(Collectors.toList())
                    );
            } else {
                this.levitatingEntities.addAll(this.getLevel().getEntitiesOfClass(Entity.class, this.bb));
            }
        }
    }

    private void refreshPushAxis() {
        this.bb = null;
        int axisStacks = this.countStacksAlongAxis(this.getLevitateDir().getOpposite());
        BlockPos bbOffset = this.getBlockPos().relative(this.getLevitateDir(), (axisStacks + 1) * 50);
        BlockPos end = bbOffset.offset(
            this.getLevitateDir().getStepX() == 0 ? 1 : 0, this.getLevitateDir().getStepY() == 0 ? 1 : 0, this.getLevitateDir().getStepZ() == 0 ? 1 : 0
        );
        this.bb = new AABB(
            this.getBlockPos().getX(), this.getBlockPos().getY(), this.getBlockPos().getZ(),
            end.getX(), end.getY(), end.getZ()
        );
    }

    private int countStacksAlongAxis(Direction axis) {
        int count = 0;

        for (BlockPos checkPos = this.getBlockPos().offset(axis.getNormal());
            this.getLevel().getBlockState(checkPos).getBlock() == BlockInit.SLIPSTREAM_GENERATOR.get() && count < 5;
            checkPos = checkPos.offset(axis.getNormal())
        ) {
            count++;
        }

        return count;
    }
}
