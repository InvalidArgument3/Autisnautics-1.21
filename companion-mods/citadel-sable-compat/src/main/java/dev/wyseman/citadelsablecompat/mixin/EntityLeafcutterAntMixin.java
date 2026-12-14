package dev.wyseman.citadelsablecompat.mixin;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.wyseman.citadelsablecompat.SableAnthillHelper;
import dev.wyseman.citadelsablecompat.SableHiveAccess;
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

import javax.annotation.Nullable;

@Mixin(value = EntityLeafcutterAnt.class, remap = false)
public abstract class EntityLeafcutterAntMixin extends Animal implements SableHiveAccess {
    @Shadow @Nullable private BlockPos hivePos;

    protected EntityLeafcutterAntMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    @Nullable
    public BlockPos citadelsablecompat$getHivePos() {
        return this.hivePos;
    }

    @Override
    public void citadelsablecompat$setHivePos(@Nullable BlockPos pos) {
        this.hivePos = pos;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void citadelsablecompat$tetherShipAnts(CallbackInfo ci) {
        Level level = this.level();
        if (level.isClientSide || (this.tickCount % 5) != 0 || this.hivePos == null) {
            return;
        }
        SubLevel sub = SableAnthillHelper.getSubLevel(level, this.hivePos);
        if (sub != null) {
            if (sub.isRemoved() || !(level.getBlockEntity(this.hivePos) instanceof TileEntityLeafcutterAnthill)) {
                this.hivePos = null;
                this.getNavigation().stop();
                return;
            }
            if (SableAnthillHelper.isOutsideSubLevelBounds(sub, this.position(), SableAnthillHelper.SHIP_TETHER_MARGIN)) {
                Vec3 safePos = SableAnthillHelper.projectOutAbove(level, this.hivePos);
                this.setDeltaMovement(Vec3.ZERO);
                this.fallDistance = 0.0F;
                this.getNavigation().stop();
                this.moveTo(safePos.x, safePos.y, safePos.z, this.getYRot(), this.getXRot());
            }
        } else if (SableAnthillHelper.isInPlotGrid(level, this.hivePos)) {
            this.hivePos = null;
            this.getNavigation().stop();
        }
    }
}
