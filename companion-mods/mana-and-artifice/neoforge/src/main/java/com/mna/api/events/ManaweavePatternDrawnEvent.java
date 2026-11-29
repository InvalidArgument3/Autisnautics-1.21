package com.mna.api.events;

import com.mna.api.recipes.IManaweavePattern;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;

public class ManaweavePatternDrawnEvent extends Event implements net.neoforged.bus.api.ICancellableEvent {
    private LivingEntity crafter;
    private IManaweavePattern pattern;

    public ManaweavePatternDrawnEvent(IManaweavePattern pattern, LivingEntity crafter) {
        this.pattern = pattern;
        this.crafter = crafter;
    }

    public LivingEntity getCrafter() {
        return this.crafter;
    }

    public IManaweavePattern getPattern() {
        return this.pattern;
    }
}
