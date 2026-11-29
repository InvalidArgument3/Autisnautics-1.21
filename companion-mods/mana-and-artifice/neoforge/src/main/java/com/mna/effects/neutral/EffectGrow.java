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
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.Effects;
import net.minecraft.resources.ResourceLocation;

public class EffectGrow extends SimpleNeutralEffect implements IMobEffectLifecycle {
    public EffectGrow() {
        super(15096587);
        this.addAttributeModifier(Attributes.MAX_HEALTH, ResourceLocation.parse("264a6b95-63ed-47f2-b7cd-47f13b2d1e53"), 0.05F, Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.parse("ac600a2b-ec4c-49cc-8a85-3331f5799227"), 0.0069375, Operation.ADD_VALUE);
        this.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ResourceLocation.parse("a9a77b3e-ec50-4813-be2a-204ace0f2fec"), 0.111F, Operation.ADD_VALUE);
        this.addAttributeModifier(Attributes.ATTACK_KNOCKBACK, ResourceLocation.parse("189f5b92-0bdf-4b63-bc08-a50e85f24c57"), 0.111F, Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE, ResourceLocation.parse("b37cdf69-27ea-488a-b012-ef21359fcc90"), 0.222F, Operation.ADD_VALUE);
        this.addAttributeModifier(Attributes.ENTITY_INTERACTION_RANGE, ResourceLocation.parse("29721638-2e59-479f-b9f6-d79665240142"), 0.222F, Operation.ADD_VALUE);
        this.addAttributeModifier(Attributes.STEP_HEIGHT, ResourceLocation.parse("60288c04-9c19-4fd7-802f-b70cb55ed220"), 0.111F, Operation.ADD_VALUE);
    }

    public void onEffectStarted(LivingEntity pLivingEntity, int pAmplifier) {
        MobEffectInstance mobEffectInstance = pLivingEntity.getEffect(Effects.holder(EffectInit.ENLARGE.get()));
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
            _sl.getChunkSource().broadcast(pLivingEntity, new ClientboundRemoveMobEffectPacket(pLivingEntity.getId(), Effects.holder(EffectInit.ENLARGE.get())));
        }
        float healthPct = pLivingEntity.getHealth() / pLivingEntity.getMaxHealth();
        pLivingEntity.setHealth(pLivingEntity.getMaxHealth() * healthPct);
    }
}
