package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntGuard;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntHiveAccess;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Secondary guard inside {@code EntityLeafcutterAnt.ReturnToHiveGoal}: clears unreachable or
 * cross-space {@code hivePos} references before the goal queries {@code level().getBlockEntity(hivePos)},
 * accepts a POI lookup result, continues an active return, or starts a far-distance pathjob.
 */
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt$ReturnToHiveGoal", remap = false)
public abstract class ReturnToHiveGoalMixin {

    @Shadow
    private BlockPos hivePos;

    @Shadow
    @Final
    EntityLeafcutterAnt this$0;

    @Inject(method = "canUse()Z", at = @At("HEAD"), remap = false)
    private void citadelChunkCacheGuard$pruneBeforeCanUse(CallbackInfoReturnable<Boolean> cir) {
        LeafcutterAntHiveAccess access = (LeafcutterAntHiveAccess) this.this$0;
        BlockPos antHive = access.citadelChunkCacheGuard$getRawHivePos();
        if (antHive != null && !LeafcutterAntGuard.isHiveReachable(this.this$0, antHive)) {
            access.citadelChunkCacheGuard$clearHivePos();
            this.hivePos = null;
        }
        if (this.hivePos != null && !LeafcutterAntGuard.isHiveReachable(this.this$0, this.hivePos)) {
            this.hivePos = null;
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
    private void citadelChunkCacheGuard$abortUnreachableContinue(CallbackInfoReturnable<Boolean> cir) {
        if (this.hivePos != null && !LeafcutterAntGuard.isHiveReachable(this.this$0, this.hivePos)) {
            this.hivePos = null;
            ((LeafcutterAntHiveAccess) this.this$0).citadelChunkCacheGuard$clearHivePos();
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startMovingToFar(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$abortUnreachableMove(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!LeafcutterAntGuard.isHiveReachable(this.this$0, pos)) {
            this.hivePos = null;
            ((LeafcutterAntHiveAccess) this.this$0).citadelChunkCacheGuard$clearHivePos();
            cir.setReturnValue(false);
        }
    }
}
