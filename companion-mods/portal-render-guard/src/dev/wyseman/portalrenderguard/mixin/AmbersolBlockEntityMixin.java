package dev.wyseman.portalrenderguard.mixin;

import com.github.alexmodguy.alexscaves.server.block.blockentity.AmbersolBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Expands {@link AmbersolBlockEntity}'s render bounding box from 9x9x9 (-4..+5)
 * to cover the full ~12-block light-ray radius so frustum culling does not pop
 * the rays off when the block itself nears the edge of the screen.
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.block.blockentity.AmbersolBlockEntity", remap = false)
public abstract class AmbersolBlockEntityMixin {
    @Inject(method = "getRenderBoundingBox", at = @At("RETURN"), cancellable = true)
    private void portalrenderguard$expandRenderBox(CallbackInfoReturnable<AABB> cir) {
        BlockPos pos = ((AmbersolBlockEntity) (Object) this).getBlockPos();
        cir.setReturnValue(new AABB(
            Vec3.atLowerCornerOf(pos.offset(-14, -14, -14)),
            Vec3.atLowerCornerOf(pos.offset(15, 15, 15))
        ));
    }
}
