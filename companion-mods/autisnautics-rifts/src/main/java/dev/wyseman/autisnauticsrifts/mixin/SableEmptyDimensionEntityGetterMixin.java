package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.SableSubLevelHelper;
import java.util.function.Consumer;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast-paths Sable's SubLevelInclusiveLevelEntityGetter.get(...) in dimensions
 * that currently have zero active sub-levels (e.g. Deep Sea, Cave, Nether),
 * avoiding per-query BoundingBox3d/Matrix4d allocations and sub-level queries.
 */
@Mixin(targets = "dev.ryanhcode.sable.util.SubLevelInclusiveLevelEntityGetter", remap = false)
public abstract class SableEmptyDimensionEntityGetterMixin<T extends EntityAccess> {
    @Shadow @Final private Level level;
    @Shadow @Final private LevelEntityGetter<T> delegate;

    @Inject(
        method = "get(Lnet/minecraft/world/phys/AABB;Ljava/util/function/Consumer;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$fastPathEmptyDimAabb(AABB aabb, Consumer<T> consumer, CallbackInfo ci) {
        if (aabb.getSize() <= 100000.0 && SableSubLevelHelper.hasNoSubLevels(this.level)) {
            this.delegate.get(aabb, consumer);
            ci.cancel();
        }
    }

    @Inject(
        method = "get(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private <U extends T> void autisnautics$fastPathEmptyDimTypedAabb(
        EntityTypeTest<T, U> test,
        AABB aabb,
        AbortableIterationConsumer<U> consumer,
        CallbackInfo ci
    ) {
        if (aabb.getSize() <= 100000.0 && SableSubLevelHelper.hasNoSubLevels(this.level)) {
            this.delegate.get(test, aabb, consumer);
            ci.cancel();
        }
    }
}
