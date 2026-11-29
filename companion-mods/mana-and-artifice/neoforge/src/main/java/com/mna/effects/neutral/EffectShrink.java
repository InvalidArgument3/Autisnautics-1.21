package com.mna.effects.neutral;


import com.mna.port.IMobEffectLifecycle;
import com.mna.effects.EffectInit;
import java.util.Map.Entry;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.neoforged.neoforge.network.PacketDistributor;
import com.mna.port.Effects;
import net.minecraft.resources.ResourceLocation;

public class EffectShrink extends SimpleNeutralEffect implements IMobEffectLifecycle {
    public EffectShrink() {
        super(4199772);
        this.addAttributeModifier(Attributes.MAX_HEALTH, ResourceLocation.parse("7a3200de-96c6-41c6-80a4-c9a5493b1bed"), -0.05F, Operation.ADD_MULTIPLIED_TOTAL);
    }

    public void onEffectStarted(LivingEntity pLivingEntity, int pAmplifier) {
        MobEffectInstance mobEffectInstance = pLivingEntity.getEffect(Effects.holder(EffectInit.REDUCE.get()));
        if (pLivingEntity.level() instanceof net.minecraft.server.level.ServerLevel _sl && mobEffectInstance != null) {
            _sl.getChunkSource().broadcast(pLivingEntity, new net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket(pLivingEntity.getId(), mobEffectInstance, true));
        }
        float healthPct = pLivingEntity.getHealth() / pLivingEntity.getMaxHealth();
        super.onEffectStarted(pLivingEntity, pAmplifier);
        pLivingEntity.setHealth(pLivingEntity.getMaxHealth() * healthPct);
    }

    @Override
    public void onEffectRemoved(LivingEntity pLivingEntity, int pAmplifier) {
        if (pLivingEntity.level() instanceof net.minecraft.server.level.ServerLevel _sl) {
            _sl.getChunkSource().broadcast(pLivingEntity, new ClientboundRemoveMobEffectPacket(pLivingEntity.getId(), Effects.holder(EffectInit.REDUCE.get())));
        }
        float healthPct = pLivingEntity.getHealth() / pLivingEntity.getMaxHealth();
        pLivingEntity.setHealth(pLivingEntity.getMaxHealth() * healthPct);
    }
}
