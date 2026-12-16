package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.api.storage.pc.link.ProximityPCLink;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes Cobblemon PC interactions (swapping/moving Pokemon) on Sable sublevels.
 *
 * ProximityPCLink stores the PCBlockEntity's BlockPos in sublevel plot coordinates, while
 * ServerPlayer.position() is in world coordinates. Projecting the PC position out of its
 * Sable sublevel before checking closerThan() restores normal proximity validation.
 */
@Mixin(value = ProximityPCLink.class, remap = false)
public abstract class ProximityPCLinkMixin {

    @Shadow
    @Final
    private Level world;

    @Redirect(
        method = "isPermitted(Lnet/minecraft/server/level/ServerPlayer;)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;closerThan(Lnet/minecraft/core/Position;D)Z"
        )
    )
    private boolean cobblemonSable$subLevelCloserThan(Vec3 playerPos, Position pcPos, double maxDistance) {
        if (playerPos.closerThan(pcPos, maxDistance)) {
            return true;
        }
        if (this.world != null) {
            Vec3 worldPcPos = Sable.HELPER.projectOutOfSubLevel(this.world, pcPos);
            return playerPos.closerThan(worldPcPos, maxDistance);
        }
        return false;
    }
}
