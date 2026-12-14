package dev.wyseman.citadelsablecompat.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.wyseman.citadelsablecompat.SableAnthillHelper;
import dev.wyseman.citadelsablecompat.SableHiveAccess;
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

@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt$ReturnToHiveGoal", remap = false)
public abstract class ReturnToHiveGoalMixin {
    @Shadow @Final EntityLeafcutterAnt this$0;
    @Shadow private BlockPos hivePos;
    @Shadow private int approachTime;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void citadelsablecompat$skipOverworldPoiOnShip(CallbackInfoReturnable<Boolean> cir) {
        if (this$0 == null) {
            return;
        }
        if (this$0.getHivePos() == null && Sable.HELPER.getTrackingSubLevel(this$0) != null) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void citadelsablecompat$returnToShipHive(CallbackInfo ci) {
        if (this$0 == null || this.hivePos == null) {
            return;
        }
        Level level = this$0.level();
        SubLevel sub = SableAnthillHelper.getSubLevel(level, this.hivePos);
        if (sub == null) {
            if (SableAnthillHelper.isInPlotGrid(level, this.hivePos)) {
                this.hivePos = null;
                if (this$0 instanceof SableHiveAccess access) {
                    access.citadelsablecompat$setHivePos(null);
                }
                this$0.getNavigation().stop();
                ci.cancel();
            }
            return;
        }

        ci.cancel();

        BlockEntity be = level.getBlockEntity(this.hivePos);
        if (sub.isRemoved() || !(be instanceof TileEntityLeafcutterAnthill anthill)) {
            this.hivePos = null;
            if (this$0 instanceof SableHiveAccess access) {
                access.citadelsablecompat$setHivePos(null);
            }
            this$0.getNavigation().stop();
            return;
        }

        Vec3 worldHive = SableAnthillHelper.projectOutAbove(level, this.hivePos);
        double distSq = this$0.position().distanceToSqr(worldHive);
        this.approachTime++;

        if (distSq <= 2.25 || (this.approachTime > 200 && distSq <= 9.0)) {
            anthill.tryEnterHive(this$0, this$0.hasLeaf());
            this.approachTime = 0;
            return;
        }

        this$0.getNavigation().stop();
        this$0.getMoveControl().setWantedPosition(worldHive.x, worldHive.y, worldHive.z, 1.0);

        Vec3 delta = worldHive.subtract(this$0.position());
        double len = delta.length();
        if (len > 0.05) {
            Vec3 nudge = delta.scale(1.0 / len).scale(0.045);
            double dy = (worldHive.y > this$0.getY() + 0.35 && len < 4.0) ? Math.max(nudge.y, 0.08) : nudge.y;
            this$0.setDeltaMovement(this$0.getDeltaMovement().add(nudge.x, dy, nudge.z));
        }

        if (this.approachTime > 400) {
            this$0.moveTo(worldHive.x, worldHive.y, worldHive.z, this$0.getYRot(), this$0.getXRot());
            anthill.tryEnterHive(this$0, this$0.hasLeaf());
            this.approachTime = 0;
        }
    }
}
