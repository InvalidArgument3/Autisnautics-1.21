package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntGuard;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntHiveAccess;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clears {@code EntityLeafcutterAnt.hivePos} whenever the stored hive is farther than
 * {@link LeafcutterAntGuard#MAX_HIVE_DISTANCE} blocks away or in a mismatched Sable sublevel
 * vs world coordinate space, preventing cross-space block entity queries, leaf-forage searches,
 * and oversized pathjobs.
 */
@Mixin(value = EntityLeafcutterAnt.class, remap = false)
public abstract class EntityLeafcutterAntMixin implements LeafcutterAntHiveAccess {

    @Shadow
    private BlockPos hivePos;

    @Override
    @Nullable
    public BlockPos citadelChunkCacheGuard$getRawHivePos() {
        return this.hivePos;
    }

    @Override
    public void citadelChunkCacheGuard$clearHivePos() {
        this.hivePos = null;
    }

    @Inject(method = "isHiveValid()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$guardIsHiveValid(CallbackInfoReturnable<Boolean> cir) {
        if (this.hivePos != null && !LeafcutterAntGuard.isHiveReachable((EntityLeafcutterAnt) (Object) this, this.hivePos)) {
            this.hivePos = null;
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "hasHive()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$guardHasHive(CallbackInfoReturnable<Boolean> cir) {
        if (this.hivePos != null && !LeafcutterAntGuard.isHiveReachable((EntityLeafcutterAnt) (Object) this, this.hivePos)) {
            this.hivePos = null;
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getHivePos()Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$guardGetHivePos(CallbackInfoReturnable<BlockPos> cir) {
        if (this.hivePos != null && !LeafcutterAntGuard.isHiveReachable((EntityLeafcutterAnt) (Object) this, this.hivePos)) {
            this.hivePos = null;
            cir.setReturnValue(null);
        }
    }
}
