package com.mna.entities.constructs.movement;

import com.google.common.collect.ImmutableSet;
import com.mna.entities.constructs.animated.Construct;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;

public class ConstructPathNavigator extends GroundPathNavigation {
    private final Construct construct;

    public ConstructPathNavigator(Construct construct, Level level) {
        super(construct, level);
        this.construct = construct;
    }

    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new ConstructNodeEvaluator();
        this.nodeEvaluator.setCanPassDoors(true);
        this.nodeEvaluator.setCanFloat(true);
        this.nodeEvaluator.setCanOpenDoors(true);
        return new PathFinder(this.nodeEvaluator, Math.max(maxVisitedNodes, 512));
    }

    protected Vec3 getTempMobPos() {
        return this.construct.canFly() && !this.construct.onGround() ? this.mob.position() : super.getTempMobPos();
    }

    protected boolean canUpdatePath() {
        return this.construct.canFly() && !this.construct.onGround() ? this.canFloat() && this.mob.isInLiquid() || !this.mob.isPassenger() : super.canUpdatePath();
    }

    public boolean isStableDestination(BlockPos target) {
        return this.level.getBlockState(target).entityCanStandOn(this.level, target, this.mob);
    }

    public Path createPath(BlockPos target, int reachRange) {
        return !this.construct.canFly() && (!this.construct.canSwim() || !this.construct.isInWaterOrBubble())
            ? super.createPath(target, reachRange)
            : this.createPath(ImmutableSet.of(target), 8, false, reachRange);
    }

    public Path createPath(Entity target, int reachRange) {
        return this.createPath(target.blockPosition(), reachRange);
    }

    protected boolean canMoveDirectly(Vec3 from, Vec3 to) {
        return this.mob.isInLiquid() ? isClearForMovementBetween(this.mob, from, to, true) : false;
    }

    public void setEvaluatorFlags(boolean flying, boolean amphibious) {
        if (this.nodeEvaluator instanceof ConstructNodeEvaluator) {
            ((ConstructNodeEvaluator)this.nodeEvaluator).setFlying(flying);
            ((ConstructNodeEvaluator)this.nodeEvaluator).setAmphibious(amphibious);
        }
    }
}
