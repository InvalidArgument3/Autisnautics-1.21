package dev.wyseman.citadelsablecompat.mixin;

import com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill;
import dev.wyseman.citadelsablecompat.SableAnthillHelper;
import dev.wyseman.citadelsablecompat.SableHiveAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = TileEntityLeafcutterAnthill.class, remap = false)
public abstract class TileEntityLeafcutterAnthillMixin extends BlockEntity {
    protected TileEntityLeafcutterAnthillMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Redirect(
        method = "addAntToWorld",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;moveTo(DDDFF)V"
        )
    )
    private void citadelsablecompat$projectSpawnOutOfSubLevel(Entity entity, double x, double y, double z, float yRot, float xRot) {
        if (this.level != null && SableAnthillHelper.getSubLevel(this.level, this.getBlockPos()) != null) {
            Vec3 worldPos = SableAnthillHelper.projectOut(this.level, new Vec3(x, y, z));
            entity.moveTo(worldPos.x, worldPos.y, worldPos.z, yRot, xRot);
            if (entity instanceof SableHiveAccess access) {
                access.citadelsablecompat$setHivePos(this.getBlockPos().immutable());
            }
            return;
        }
        entity.moveTo(x, y, z, yRot, xRot);
    }

    @Redirect(
        method = "getAntsInAreaCount",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private Vec3 citadelsablecompat$projectAreaCenterOutOfSubLevel(Vec3i vec) {
        Vec3 center = Vec3.atCenterOf(vec);
        if (this.level != null && SableAnthillHelper.getSubLevel(this.level, this.getBlockPos()) != null) {
            return SableAnthillHelper.projectOut(this.level, center);
        }
        return center;
    }
}
