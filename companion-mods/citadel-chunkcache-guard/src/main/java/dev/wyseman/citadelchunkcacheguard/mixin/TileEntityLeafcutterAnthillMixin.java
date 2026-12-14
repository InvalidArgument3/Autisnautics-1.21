package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill;
import dev.wyseman.citadelchunkcacheguard.LeafcutterAntHiveAccess;
import dev.wyseman.citadelchunkcacheguard.SableSpaceHelper;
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

/**
 * Projects ant spawn coordinates and nearby-ant counting centers out of Sable SubLevel plot space
 * into world space, and immediately links released ants back to their ship anthill {@code BlockPos}.
 */
@Mixin(value = TileEntityLeafcutterAnthill.class, remap = false)
public abstract class TileEntityLeafcutterAnthillMixin extends BlockEntity {

    protected TileEntityLeafcutterAnthillMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Redirect(
        method = "addAntToWorld(Lnet/minecraft/world/level/block/state/BlockState;Lcom/github/alexthe666/alexsmobs/tileentity/TileEntityLeafcutterAnthill$Ant;Ljava/util/List;Lnet/minecraft/world/level/block/entity/BeehiveBlockEntity$BeeReleaseStatus;)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;moveTo(DDDFF)V"
        ),
        remap = false
    )
    private void citadelChunkCacheGuard$projectSpawnOutOfSubLevel(
        Entity entity,
        double x,
        double y,
        double z,
        float yRot,
        float xRot
    ) {
        if (this.level != null && SableSpaceHelper.hasLiveSubLevel(this.level, this.getBlockPos())) {
            Vec3 worldPos = SableSpaceHelper.projectOut(this.level, new Vec3(x, y, z));
            entity.moveTo(worldPos.x, worldPos.y, worldPos.z, yRot, xRot);
            if (entity instanceof LeafcutterAntHiveAccess access) {
                access.citadelChunkCacheGuard$setHivePos(this.getBlockPos().immutable());
            }
            return;
        }
        entity.moveTo(x, y, z, yRot, xRot);
    }

    @Redirect(
        method = "getAntsInAreaCount(D)I",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"
        ),
        remap = false
    )
    private Vec3 citadelChunkCacheGuard$projectAreaCenterOutOfSubLevel(Vec3i vec) {
        Vec3 center = Vec3.atCenterOf(vec);
        if (this.level != null && SableSpaceHelper.hasLiveSubLevel(this.level, this.getBlockPos())) {
            return SableSpaceHelper.projectOut(this.level, center);
        }
        return center;
    }
}
