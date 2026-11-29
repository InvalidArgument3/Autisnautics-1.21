package com.mna.effects.beneficial;


import com.mna.port.IMobEffectLifecycle;
import com.mna.effects.EffectInit;
import com.mna.tools.EntityUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import com.mna.port.Effects;

public class EffectCamouflage extends SimpleBeneficialEffect implements IMobEffectLifecycle {
    public static final String NBT_CAMOFLAGE_PCT = "mna:camoflage_percent";
    public static final float CAMOUFLAGE_THRESHOLD = 0.5F;

    public EffectCamouflage() {
        super(2642283);
    }

    public static float getCamoflagePercent(LivingEntity entity) {
        if (entity != null) {
            if (entity.hasEffect(Effects.holder(EffectInit.CAMOUFLAGE.get()))) {
                return entity.getPersistentData().getFloat("mna:camoflage_percent");
            }

            entity.getPersistentData().remove("mna:camoflage_percent");
        }

        return 0.0F;
    }

    public static void setCamoflagePercent(LivingEntity entity, float percent) {
        if (entity != null) {
            entity.getPersistentData().putFloat("mna:camoflage_percent", percent);
            if (percent > 0.5F) {
                entity.setInvisible(true);
            } else {
                entity.setInvisible(false);
            }
        }
    }

    public boolean applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        float allowedMovement = pAmplifier == 1 && pLivingEntity.isDiscrete() ? 0.075F : 0.01F;
        Vec3 movement = new Vec3(pLivingEntity.getDeltaMovement().x, 0.0, pLivingEntity.getDeltaMovement().z);
        if (!(movement.length() > allowedMovement) && !pLivingEntity.isCurrentlyGlowing()) {
            float curCamouflage = getCamoflagePercent(pLivingEntity);
            curCamouflage = Math.min(curCamouflage + 0.0125F, 1.0F);
            setCamoflagePercent(pLivingEntity, curCamouflage);
        } else {
            setCamoflagePercent(pLivingEntity, 0.0F);
        }
        return true;
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
        if (entityLivingBaseIn instanceof Player) {
            EntityUtil.removeInvisibility(entityLivingBaseIn);
        }
    }

    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return true;
    }
}
