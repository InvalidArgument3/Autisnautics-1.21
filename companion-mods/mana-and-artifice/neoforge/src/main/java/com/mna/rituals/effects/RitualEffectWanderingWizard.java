package com.mna.rituals.effects;

import com.mna.api.rituals.IRitualContext;
import com.mna.api.rituals.RitualEffect;
import com.mna.entities.utility.WanderingWizard;
import net.minecraft.resources.ResourceLocation;

public class RitualEffectWanderingWizard extends RitualEffect {
    public RitualEffectWanderingWizard(ResourceLocation ritualName) {
        super(ritualName);
    }

    @Override
    protected boolean applyRitualEffect(IRitualContext context) {
        if (context.getLevel().isClientSide()) {
            return true;
        }

        WanderingWizard entity = new WanderingWizard(context.getLevel());
        entity.setPos(context.getCenter().getX() + 0.5, context.getCenter().getY(), context.getCenter().getZ() + 0.5);
        entity.setDespawnDelay(1200);
        context.getLevel().addFreshEntity(entity);
        return true;
    }

    @Override
    protected int getApplicationTicks(IRitualContext context) {
        return 0;
    }
}
