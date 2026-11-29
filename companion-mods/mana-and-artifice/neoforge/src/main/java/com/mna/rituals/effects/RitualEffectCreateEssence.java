package com.mna.rituals.effects;

import com.mna.api.rituals.IRitualContext;
import com.mna.api.rituals.RitualEffect;
import com.mna.entities.utility.PresentItem;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public abstract class RitualEffectCreateEssence extends RitualEffect {
    public RitualEffectCreateEssence(ResourceLocation ritualName) {
        super(ritualName);
    }

    public abstract ItemStack getOutputStack();

    @Override
    protected boolean applyRitualEffect(IRitualContext context) {
        this.SpawnItem(context.getCenter(), context.getLevel());
        return true;
    }

    protected void SpawnItem(BlockPos ritualCenter, Level world) {
        PresentItem entity = new PresentItem(
            world, ritualCenter.getX() + 0.5F, ritualCenter.above().getY(), ritualCenter.getZ() + 0.5F, this.getOutputStack()
        );
        world.addFreshEntity(entity);
    }

    @Override
    protected int getApplicationTicks(IRitualContext context) {
        return 20;
    }
}
