package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntGuard;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntHiveAccess;
import dev.wyseman.citadelchunkcacheguard.SableSpaceHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps live Sable ship-bound {@code hivePos} references intact while tethering stray ship ants
 * back onto their ship, and clears invalid ship hives or unreachable world-space {@code hivePos}
 * references.
 */
@Mixin(value = EntityLeafcutterAnt.class, remap = false)
public abstract class EntityLeafcutterAntMixin extends Animal implements LeafcutterAntHiveAccess {

    @Shadow
    @Nullable
    private BlockPos hivePos;

    protected EntityLeafcutterAntMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    @Nullable
    public BlockPos citadelChunkCacheGuard$getRawHivePos() {
        return this.hivePos;
    }

    @Override
    public void citadelChunkCacheGuard$setHivePos(@Nullable BlockPos pos) {
        this.hivePos = pos;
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

    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    private void citadelChunkCacheGuard$tetherShipAnts(CallbackInfo ci) {
        Level level = this.level();
        if (level.isClientSide || (this.tickCount % 5) != 0 || this.hivePos == null) {
            return;
        }
        LeafcutterAntGuard.HiveSpaceState state = SableSpaceHelper.classifyHive(level, this.hivePos);
        if (state == LeafcutterAntGuard.HiveSpaceState.INVALID_SHIP_HIVE) {
            this.hivePos = null;
            this.getNavigation().stop();
            return;
        }
        if (state == LeafcutterAntGuard.HiveSpaceState.LIVE_SHIP_HIVE
            && SableSpaceHelper.isOutsideShipBounds(level, this.hivePos, this.position(), LeafcutterAntGuard.SHIP_TETHER_MARGIN)) {
            Vec3 safePos = SableSpaceHelper.projectOutAbove(level, this.hivePos);
            this.setDeltaMovement(Vec3.ZERO);
            this.fallDistance = 0.0F;
            this.getNavigation().stop();
            this.moveTo(safePos.x, safePos.y, safePos.z, this.getYRot(), this.getXRot());
        }
    }
}
