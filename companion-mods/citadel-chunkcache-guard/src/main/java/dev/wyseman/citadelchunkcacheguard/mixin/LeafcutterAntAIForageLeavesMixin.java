package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import com.github.alexthe666.alexsmobs.entity.ai.LeafcutterAntAIForageLeaves;
import dev.wyseman.citadelchunkcacheguard.SableSpaceHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enables ship-bound {@code EntityLeafcutterAnt}s to locate, walk to, and harvest leaves located
 * inside their Sable ship's SubLevel without invoking cross-space {@code PathNavigation}.
 */
@Mixin(value = LeafcutterAntAIForageLeaves.class, remap = false)
public abstract class LeafcutterAntAIForageLeavesMixin extends MoveToBlockGoal {

    @Unique
    private static final int SHIP_FORAGE_RADIUS_XZ = 12;
    @Unique
    private static final int SHIP_FORAGE_MIN_DY = -4;
    @Unique
    private static final int SHIP_FORAGE_MAX_DY = 10;
    @Unique
    private static final int SHIP_FORAGE_TIMEOUT_TICKS = 400;

    @Shadow
    @Final
    private EntityLeafcutterAnt ant;

    @Shadow
    private int idleAtLeavesTime;

    @Shadow
    private BlockPos logStartPos;

    @Shadow
    private BlockPos logTopPos;

    @Shadow
    private void breakLeaves() {
        throw new AssertionError();
    }

    @Shadow
    protected abstract boolean isValidTarget(LevelReader level, BlockPos pos);

    protected LeafcutterAntAIForageLeavesMixin(PathfinderMob mob, double speed, int range) {
        super(mob, speed, range);
    }

    @Inject(method = "findNearestBlock()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$findShipLeaves(CallbackInfoReturnable<Boolean> cir) {
        if (this.ant == null) {
            return;
        }
        Level level = this.ant.level();
        BlockPos hive = this.ant.getHivePos();
        if (hive == null || !SableSpaceHelper.isLiveShipHive(level, hive)) {
            return;
        }

        int minX = hive.getX() - SHIP_FORAGE_RADIUS_XZ;
        int maxX = hive.getX() + SHIP_FORAGE_RADIUS_XZ;
        int minY = hive.getY() + SHIP_FORAGE_MIN_DY;
        int maxY = hive.getY() + SHIP_FORAGE_MAX_DY;
        int minZ = hive.getZ() - SHIP_FORAGE_RADIUS_XZ;
        int maxZ = hive.getZ() + SHIP_FORAGE_RADIUS_XZ;

        // Intersect with the plot's occupied block bounds when in the same plot coordinate frame.
        int[] plotBounds = SableSpaceHelper.getPlotBounds(level, hive);
        if (plotBounds != null
            && hive.getX() >= plotBounds[0] && hive.getX() <= plotBounds[3]
            && hive.getY() >= plotBounds[1] && hive.getY() <= plotBounds[4]
            && hive.getZ() >= plotBounds[2] && hive.getZ() <= plotBounds[5]) {
            minX = Math.max(minX, plotBounds[0]);
            minY = Math.max(minY, plotBounds[1]);
            minZ = Math.max(minZ, plotBounds[2]);
            maxX = Math.min(maxX, plotBounds[3]);
            maxY = Math.min(maxY, plotBounds[4]);
            maxZ = Math.min(maxZ, plotBounds[5]);
        }

        // Transform the ant's position into SubLevel plot space once instead of projecting every candidate out.
        Vec3 antPlotPos = SableSpaceHelper.projectIntoSubLevel(level, hive, this.ant.position());
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    if (this.isValidTarget(level, cursor)) {
                        double dx = (x + 0.5) - antPlotPos.x;
                        double dy = (y + 0.5) - antPlotPos.y;
                        double dz = (z + 0.5) - antPlotPos.z;
                        double dSq = dx * dx + dy * dy + dz * dz;
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }

        if (best != null) {
            this.blockPos = best;
            this.logStartPos = null;
            this.logTopPos = null;
            cir.setReturnValue(true);
        } else {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canContinueToUse()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$canContinueShipForage(CallbackInfoReturnable<Boolean> cir) {
        if (this.ant == null) {
            return;
        }
        Level level = this.ant.level();
        BlockPos hive = this.ant.getHivePos();
        boolean plotTarget = this.blockPos != null && SableSpaceHelper.isInPlotGrid(level, this.blockPos);
        boolean shipHive = hive != null && SableSpaceHelper.isInPlotGrid(level, hive);
        if (!plotTarget && !shipHive) {
            return;
        }
        if (this.ant.hasLeaf()
            || this.tryTicks > SHIP_FORAGE_TIMEOUT_TICKS
            || this.blockPos == null
            || hive == null
            || !SableSpaceHelper.hasLiveSubLevel(level, this.blockPos)
            || !SableSpaceHelper.isLiveShipHive(level, hive)) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(this.isValidTarget(level, this.blockPos));
    }

    @Inject(method = "shouldRecalculatePath()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$skipShipPathRecalc(CallbackInfoReturnable<Boolean> cir) {
        if (this.ant == null) {
            return;
        }
        Level level = this.ant.level();
        if ((this.blockPos != null && SableSpaceHelper.isInPlotGrid(level, this.blockPos))
            || SableSpaceHelper.isLiveShipHive(level, this.ant.getHivePos())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "start()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$startShipForage(CallbackInfo ci) {
        if (this.ant == null || this.blockPos == null) {
            return;
        }
        if (!SableSpaceHelper.isInPlotGrid(this.ant.level(), this.blockPos)) {
            return;
        }
        this.idleAtLeavesTime = 0;
        this.tryTicks = 0;
        this.logStartPos = null;
        this.logTopPos = null;
        this.ant.getNavigation().stop();
        ci.cancel();
    }

    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$tickShipForage(CallbackInfo ci) {
        if (this.ant == null || this.blockPos == null) {
            return;
        }
        Level level = this.ant.level();
        if (!SableSpaceHelper.isInPlotGrid(level, this.blockPos)) {
            return;
        }
        ci.cancel();

        if (this.ant.hasLeaf()
            || this.tryTicks > SHIP_FORAGE_TIMEOUT_TICKS
            || !SableSpaceHelper.hasLiveSubLevel(level, this.blockPos)
            || !this.isValidTarget(level, this.blockPos)) {
            // Force canContinueToUse() to return false on the next tick so GoalSelector calls stop().
            this.tryTicks = SHIP_FORAGE_TIMEOUT_TICKS + 1;
            this.ant.getNavigation().stop();
            return;
        }

        this.tryTicks++;

        Vec3 worldLeaf = SableSpaceHelper.projectOutBlockCenter(level, this.blockPos);
        double distSq = this.ant.position().distanceToSqr(worldLeaf);

        if (distSq <= 4.0) {
            this.ant.getNavigation().stop();
            this.ant.lookAt(EntityAnchorArgument.Anchor.EYES, worldLeaf);
            this.ant.setAnimation(EntityLeafcutterAnt.ANIMATION_BITE);
            if (this.idleAtLeavesTime >= 6) {
                BlockState state = level.getBlockState(this.blockPos);
                this.ant.setLeafHarvestedPos(this.blockPos);
                this.ant.setLeafHarvestedState(state);
                if (!this.ant.hasLeaf()) {
                    this.breakLeaves();
                }
                this.ant.setLeaf(true);
                this.idleAtLeavesTime = 0;
            } else {
                this.idleAtLeavesTime++;
            }
            return;
        }

        this.ant.getNavigation().stop();
        this.ant.getMoveControl().setWantedPosition(worldLeaf.x, worldLeaf.y, worldLeaf.z, 1.0);

        Vec3 delta = worldLeaf.subtract(this.ant.position());
        double horizSq = delta.x * delta.x + delta.z * delta.z;
        if (worldLeaf.y > this.ant.getY() + 0.4 && horizSq < 6.25) {
            this.ant.setDeltaMovement(this.ant.getDeltaMovement().add(0.0, 0.08, 0.0));
        }
    }
}
