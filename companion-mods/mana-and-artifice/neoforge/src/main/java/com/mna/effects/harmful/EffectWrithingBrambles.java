package com.mna.effects.harmful;


import com.mna.port.IMobEffectLifecycle;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.phys.Vec3;

public class EffectWrithingBrambles extends SimpleHarmfulEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return true;
    }

    @Override
    public void onEffectRemoved(LivingEntity pLivingEntity, int pAmplifier) {
        pLivingEntity.getPersistentData().remove("brambles_distance");
    }

    public boolean applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        Vec3 pos = pLivingEntity.position();
        Vec3 oldPos = null;
        if (!pLivingEntity.getPersistentData().contains("brambles_old_x")) {
            pLivingEntity.getPersistentData().putDouble("brambles_old_x", pos.x);
            pLivingEntity.getPersistentData().putDouble("brambles_old_y", pos.y);
            pLivingEntity.getPersistentData().putDouble("brambles_old_z", pos.z);
        } else {
            double oldX = pLivingEntity.getPersistentData().getDouble("brambles_old_x");
            double oldY = pLivingEntity.getPersistentData().getDouble("brambles_old_y");
            double oldZ = pLivingEntity.getPersistentData().getDouble("brambles_old_z");
            oldPos = new Vec3(oldX, oldY, oldZ);
            pLivingEntity.getPersistentData().putDouble("brambles_old_x", pos.x);
            pLivingEntity.getPersistentData().putDouble("brambles_old_y", pos.y);
            pLivingEntity.getPersistentData().putDouble("brambles_old_z", pos.z);
            oldX = oldPos.distanceTo(pos);
            if (pLivingEntity.getPersistentData().contains("brambles_distance")) {
                oldX += pLivingEntity.getPersistentData().getDouble("brambles_distance");
            }

            oldY = 10 >> pAmplifier;
            if (oldX >= oldY) {
                pLivingEntity.hurt(pLivingEntity.damageSources().cactus(), 1.0F);
                oldX = 0.0;
            }

            pLivingEntity.getPersistentData().putDouble("brambles_distance", oldX);
        }
            return true;
    }
}
