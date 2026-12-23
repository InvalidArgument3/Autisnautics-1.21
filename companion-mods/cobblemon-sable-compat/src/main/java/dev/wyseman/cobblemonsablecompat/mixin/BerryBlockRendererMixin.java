package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import com.cobblemon.mod.common.client.render.block.BerryBlockRenderer;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes Cobblemon pickable berries not rendering on Sable sublevel grids (#437).
 *
 * BerryBlockRenderer.render() passes entity.getBlockPos() (sublevel plot coordinates) into
 * shouldRender(), which tests a world-space frustum AABB around that unprojected position and
 * culls the block entity. Projecting the block entity center out of its Sable sublevel before
 * testing the frustum restores rendering on ships and other Sable grids.
 */
@Mixin(value = BerryBlockRenderer.class, remap = false)
public abstract class BerryBlockRendererMixin {

    @Redirect(
        method = "shouldRender(Lcom/cobblemon/mod/common/block/entity/BerryBlockEntity;Lnet/minecraft/world/phys/Vec3;)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/culling/Frustum;isVisible(Lnet/minecraft/world/phys/AABB;)Z"
        )
    )
    private boolean cobblemonSable$subLevelFrustumVisible(
            Frustum frustum, AABB aabb, BerryBlockEntity blockEntity, Vec3 pos) {
        if (frustum.isVisible(aabb)) {
            return true;
        }
        Level level = blockEntity.getLevel();
        if (level != null && Sable.HELPER.getContaining(level, blockEntity.getBlockPos()) != null) {
            Vec3 worldPos = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(blockEntity.getBlockPos()));
            return frustum.isVisible(AABB.ofSize(worldPos, 2.0, 4.0, 2.0));
        }
        return false;
    }
}
