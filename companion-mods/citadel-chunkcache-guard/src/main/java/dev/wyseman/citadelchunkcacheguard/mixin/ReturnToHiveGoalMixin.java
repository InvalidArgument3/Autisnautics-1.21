package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntGuard;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntHiveAccess;
import dev.wyseman.citadelchunkcacheguard.SableSpaceHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reconciles {@code EntityLeafcutterAnt.ReturnToHiveGoal} for both world-space guards and
 * ship-bound Sable anthills:
 * <ul>
 *   <li>Prunes unreachable/invalid {@code hivePos} references and skips Overworld POI scans for
 *       unlinked ants standing on a Sable SubLevel.</li>
 *   <li>Steers ship-bound ants directly to the world-projected anthill position via
 *       {@code MoveControl} and enters the anthill within range (with stuck-timeout fallback).</li>
 *   <li>Prevents {@code startMovingToFar} from ever issuing cross-space {@code PathNavigation}
 *       requests against SubLevel plot coordinates.</li>
 * </ul>
 */
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt$ReturnToHiveGoal", remap = false)
public abstract class ReturnToHiveGoalMixin {

    @Shadow
    private BlockPos hivePos;

    @Shadow
    private int approachTime;

    @Shadow
    @Final
    EntityLeafcutterAnt this$0;

    @Inject(method = "canUse()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$pruneOrSkipPoiBeforeCanUse(CallbackInfoReturnable<Boolean> cir) {
        if (this.this$0 == null) {
            return;
        }
        LeafcutterAntHiveAccess access = (LeafcutterAntHiveAccess) this.this$0;
        BlockPos antHive = access.citadelChunkCacheGuard$getRawHivePos();
        if (antHive != null && !LeafcutterAntGuard.isHiveReachable(this.this$0, antHive)) {
            access.citadelChunkCacheGuard$clearHivePos();
            this.hivePos = null;
            antHive = null;
        }
        if (this.hivePos != null && !LeafcutterAntGuard.isHiveReachable(this.this$0, this.hivePos)) {
            this.hivePos = null;
        }
        if (antHive == null && SableSpaceHelper.isOnSubLevel(this.this$0)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canUse()Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$rejectUnreachableCanUse(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && (this.hivePos == null || !LeafcutterAntGuard.isHiveReachable(this.this$0, this.hivePos))) {
            this.hivePos = null;
            ((LeafcutterAntHiveAccess) this.this$0).citadelChunkCacheGuard$clearHivePos();
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canContinueToUse()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$handleShipOrUnreachableContinue(CallbackInfoReturnable<Boolean> cir) {
        if (this.this$0 == null || this.hivePos == null) {
            return;
        }
        if (!LeafcutterAntGuard.isHiveReachable(this.this$0, this.hivePos)) {
            this.hivePos = null;
            ((LeafcutterAntHiveAccess) this.this$0).citadelChunkCacheGuard$clearHivePos();
            cir.setReturnValue(false);
            return;
        }
        if (SableSpaceHelper.isLiveShipHive(this.this$0.level(), this.hivePos)) {
            cir.setReturnValue(this.this$0.hasLeaf() || this.this$0.isQueen());
        }
    }

    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$returnToShipHive(CallbackInfo ci) {
        if (this.this$0 == null || this.hivePos == null) {
            return;
        }
        Level level = this.this$0.level();
        LeafcutterAntGuard.HiveSpaceState state = SableSpaceHelper.classifyHive(level, this.hivePos);
        if (state == LeafcutterAntGuard.HiveSpaceState.WORLD_SPACE) {
            return;
        }

        ci.cancel();

        if (state == LeafcutterAntGuard.HiveSpaceState.INVALID_SHIP_HIVE) {
            this.hivePos = null;
            ((LeafcutterAntHiveAccess) this.this$0).citadelChunkCacheGuard$clearHivePos();
            this.this$0.getNavigation().stop();
            return;
        }

        BlockEntity be = level.getBlockEntity(this.hivePos);
        if (!(be instanceof TileEntityLeafcutterAnthill anthill)) {
            this.hivePos = null;
            ((LeafcutterAntHiveAccess) this.this$0).citadelChunkCacheGuard$clearHivePos();
            this.this$0.getNavigation().stop();
            return;
        }

        Vec3 worldHive = SableSpaceHelper.projectOutAbove(level, this.hivePos);
        double distSq = this.this$0.position().distanceToSqr(worldHive);
        this.approachTime++;

        if (distSq <= 2.25 || (this.approachTime > 200 && distSq <= 9.0)) {
            anthill.tryEnterHive(this.this$0, this.this$0.hasLeaf());
            this.approachTime = 0;
            if (!this.this$0.isRemoved()) {
                // Hive was full; pause this goal briefly rather than spinning in place.
                this.hivePos = null;
            }
            return;
        }

        this.this$0.getNavigation().stop();
        this.this$0.getMoveControl().setWantedPosition(worldHive.x, worldHive.y, worldHive.z, 1.0);

        Vec3 delta = worldHive.subtract(this.this$0.position());
        double len = delta.length();
        if (len > 0.05) {
            Vec3 nudge = delta.scale(1.0 / len).scale(0.045);
            double dy = (worldHive.y > this.this$0.getY() + 0.35 && len < 4.0) ? Math.max(nudge.y, 0.08) : nudge.y;
            this.this$0.setDeltaMovement(this.this$0.getDeltaMovement().add(nudge.x, dy, nudge.z));
        }

        if (this.approachTime > 400) {
            this.this$0.moveTo(worldHive.x, worldHive.y, worldHive.z, this.this$0.getYRot(), this.this$0.getXRot());
            anthill.tryEnterHive(this.this$0, this.this$0.hasLeaf());
            this.approachTime = 0;
            if (!this.this$0.isRemoved()) {
                this.hivePos = null;
            }
        }
    }

    @Inject(method = "startMovingToFar(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$abortUnreachableOrCrossSpaceMove(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!LeafcutterAntGuard.isHiveReachable(this.this$0, pos)) {
            this.hivePos = null;
            ((LeafcutterAntHiveAccess) this.this$0).citadelChunkCacheGuard$clearHivePos();
            cir.setReturnValue(false);
            return;
        }
        if (this.this$0 != null && !SableSpaceHelper.isSameSpace(this.this$0.level(), this.this$0.blockPosition(), pos)) {
            // Live ship hive: never invoke vanilla PathNavigation.moveTo on plot coordinates,
            // and keep hivePos intact so ship ReturnToHiveGoalMixin.tick handles navigation.
            cir.setReturnValue(false);
        }
    }
}
