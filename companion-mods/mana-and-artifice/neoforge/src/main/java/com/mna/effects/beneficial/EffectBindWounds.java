package com.mna.effects.beneficial;


import com.mna.port.IMobEffectLifecycle;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

public class EffectBindWounds extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public static final String PERSISTENT_DATA_KEY_LASTPOS = "bind_wounds_last_pos";

    public EffectBindWounds() {
        super(MobEffectCategory.BENEFICIAL, 12648396);
    }

    public boolean applyEffectTick(LivingEntity living, int amplifier) {
        BlockPos lastPos = null;
        BlockPos curPos = living.blockPosition();
        if (living.getPersistentData().contains("bind_wounds_last_pos")) {
            lastPos = BlockPos.of(living.getPersistentData().getLong("bind_wounds_last_pos"));
        }

        if (lastPos != null && !lastPos.equals(curPos)) {
            living.removeEffect(com.mna.port.Effects.holder(this));
            return false;
        } else {
            living.heal(1.0F);
        }

        living.getPersistentData().putLong("bind_wounds_last_pos", curPos.asLong());
        return true;
    }

    @Override
    public void onEffectRemoved(LivingEntity living, int p_111187_3_) {
        living.getPersistentData().remove("bind_wounds_last_pos");
    }

    public void onEffectStarted(LivingEntity living, int p_111185_3_) {
        living.getPersistentData().remove("bind_wounds_last_pos");
        super.onEffectStarted(living, p_111185_3_);
    }

    public boolean isDurationEffectTick(int duration, int amplifier) {
        int baseline = 30;
        int targetDuration = baseline / (amplifier + 1);
        return duration % targetDuration == 0;
    }
}
