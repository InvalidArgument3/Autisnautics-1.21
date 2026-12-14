package dev.wyseman.citadelsablecompat.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import com.github.alexthe666.alexsmobs.entity.ai.LeafcutterAntAIForageLeaves;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.wyseman.citadelsablecompat.SableAnthillHelper;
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

@Mixin(value = LeafcutterAntAIForageLeaves.class, remap = false)
public abstract class LeafcutterAntAIForageLeavesMixin extends MoveToBlockGoal {
    @Shadow @Final private EntityLeafcutterAnt ant;
    @Shadow private int idleAtLeavesTime;
    @Shadow private BlockPos logStartPos;
    @Shadow private BlockPos logTopPos;

    @Shadow protected abstract void breakLeaves();
    @Shadow protected abstract boolean isValidTarget(LevelReader level, BlockPos pos);

    protected LeafcutterAntAIForageLeavesMixin(PathfinderMob mob, double speed, int range) {
        super(mob, speed, range);
    }

    @Unique
    private SubLevel citadelsablecompat$getShipSubLevel() {
        if (this.ant == null) {
            return null;
        }
        return SableAnthillHelper.getSubLevel(this.ant.level(), this.ant.getHivePos());
    }

    @Inject(method = "findNearestBlock", at = @At("HEAD"), cancellable = true)
    private void citadelsablecompat$findShipLeaves(CallbackInfoReturnable<Boolean> cir) {
        SubLevel sub = citadelsablecompat$getShipSubLevel();
        if (sub == null) {
            return;
        }
        BlockPos hive = this.ant.getHivePos();
        if (hive == null || sub.isRemoved()) {
            cir.setReturnValue(false);
            return;
        }

        Level level = this.ant.level();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        Vec3 antPos = this.ant.position();

        for (int dy = -3; dy <= 8; dy++) {
            for (int dx = -10; dx <= 10; dx++) {
                for (int dz = -10; dz <= 10; dz++) {
                    cursor.set(hive.getX() + dx, hive.getY() + dy, hive.getZ() + dz);
                    if (this.isValidTarget(level, cursor)) {
                        Vec3 worldLeaf = SableAnthillHelper.projectOutBlockCenter(level, cursor);
                        double dSq = antPos.distanceToSqr(worldLeaf);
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

    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void citadelsablecompat$startShipForage(CallbackInfo ci) {
        if (citadelsablecompat$getShipSubLevel() == null) {
            return;
        }
        this.idleAtLeavesTime = 0;
        this.tryTicks = 0;
        this.ant.getNavigation().stop();
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void citadelsablecompat$tickShipForage(CallbackInfo ci) {
        SubLevel sub = citadelsablecompat$getShipSubLevel();
        if (sub == null) {
            return;
        }
        ci.cancel();

        Level level = this.ant.level();
        if (sub.isRemoved() || this.blockPos == null || !this.isValidTarget(level, this.blockPos)) {
            this.stop();
            return;
        }

        this.tryTicks++;
        if (this.tryTicks > 400) {
            this.stop();
            return;
        }

        Vec3 worldLeaf = SableAnthillHelper.projectOutBlockCenter(level, this.blockPos);
        double distSq = this.ant.position().distanceToSqr(worldLeaf);

        if (distSq <= 4.0) {
            this.idleAtLeavesTime++;
            if (this.idleAtLeavesTime >= 6) {
                BlockState state = level.getBlockState(this.blockPos);
                this.ant.setLeaf(true);
                this.ant.setLeafHarvestedPos(this.blockPos);
                this.ant.setLeafHarvestedState(state);
                this.breakLeaves();
                this.stop();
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
