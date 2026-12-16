package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.pokemon.ai.OmniPathNodeMaker;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mirrors Sable's WalkNodeEvaluatorMixin / FlyNodeEvaluatorMixin for Cobblemon's custom
 * OmniPathNodeMaker (which extends NodeEvaluator directly rather than WalkNodeEvaluator).
 * Transforms the starting node coordinates from world space into sublevel plot space when
 * the mob is tracking a Sable sublevel.
 */
@Mixin(value = OmniPathNodeMaker.class, remap = false)
public abstract class OmniPathNodeMakerMixin extends NodeEvaluator {

    @Shadow
    public abstract PathType getNodeType(Mob entity, BlockPos pos);

    @Inject(
        method = "getStart()Lnet/minecraft/world/level/pathfinder/Node;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cobblemonSable$subLevelGetStart(CallbackInfoReturnable<Node> cir) {
        if (this.mob == null) {
            return;
        }
        SubLevel subLevel = Sable.HELPER.getTrackingSubLevel(this.mob);
        if (subLevel == null) {
            return;
        }
        Vec3 plotPos = subLevel.logicalPose().transformPositionInverse(this.mob.position());
        double halfW = this.mob.getBbWidth() * 0.5;
        int x = Mth.floor(plotPos.x - halfW);
        int y = Mth.floor(plotPos.y + 0.5);
        int z = Mth.floor(plotPos.z - halfW);
        Node node = super.getNode(x, y, z);
        node.type = this.getNodeType(this.mob, node.asBlockPos());
        node.costMalus = this.mob.getPathfindingMalus(node.type);
        cir.setReturnValue(node);
    }
}
