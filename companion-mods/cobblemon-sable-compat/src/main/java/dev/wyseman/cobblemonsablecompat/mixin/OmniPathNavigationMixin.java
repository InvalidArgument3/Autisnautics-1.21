package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.entity.OmniPathingEntity;
import com.cobblemon.mod.common.entity.ai.OmniPathNavigation;
import com.google.common.collect.ImmutableSet;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents OmniPathNavigation.createPath(BlockPos, int) from dropping ground-pokemon targets
 * down to bedrock when the target is on a Sable sublevel (where world-space blocks are air).
 * Transforms the target into sublevel plot space and delegates directly to PathNavigation's
 * Set-based createPath, which Sable's PathNavigationMixin handles natively.
 */
@Mixin(value = OmniPathNavigation.class, remap = false)
public abstract class OmniPathNavigationMixin extends GroundPathNavigation {

    @Shadow
    @Final
    private OmniPathingEntity pather;

    protected OmniPathNavigationMixin(Mob mob, Level level) {
        super(mob, level);
    }

    @Inject(
        method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cobblemonSable$createSubLevelPath(BlockPos target, int distance, CallbackInfoReturnable<Path> cir) {
        if (target == null || this.mob == null || this.level == null) {
            return;
        }
        SubLevel subLevel = Sable.HELPER.getTrackingSubLevel(this.mob);
        if (subLevel == null) {
            return;
        }

        BlockPos plotTarget = target;
        if (Sable.HELPER.getContaining(this.level, target) == null) {
            Vec3 transformed = subLevel.logicalPose().transformPositionInverse(Vec3.atCenterOf(target));
            plotTarget = BlockPos.containing(transformed);
        }

        // For non-flying Pokemon, gently snap an air target down to the ship deck in plot space (max 8 blocks).
        if (!this.pather.canFly() && this.level.getBlockState(plotTarget).isAir()) {
            BlockPos.MutableBlockPos cursor = plotTarget.mutable();
            for (int i = 0; i < 8 && cursor.getY() > this.level.getMinBuildHeight(); i++) {
                cursor.move(0, -1, 0);
                if (!this.level.getBlockState(cursor).isAir()) {
                    plotTarget = cursor.above();
                    break;
                }
            }
        }

        cir.setReturnValue(this.createPath(ImmutableSet.of(plotTarget), 8, false, distance));
    }
}
