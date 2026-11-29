package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.faction.IFaction;
import com.mna.api.sound.SFX;
import com.mna.api.spells.ComponentApplicationResult;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.effects.EffectInit;
import com.mna.factions.Factions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import com.mna.port.Effects;

public class ComponentHemmorhage extends SpellEffect {
    public ComponentHemmorhage(ResourceLocation guiIcon) {
        super(
            guiIcon,
            new AttributeValuePair(Attribute.DAMAGE, 5.0F, 5.0F, 20.0F, 5.0F, 3.0F),
            new AttributeValuePair(Attribute.RADIUS, 1.0F, 1.0F, 32.0F, 1.0F, 3.0F)
        );
    }

    @Override
    public int requiredXPForRote() {
        return 200;
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (target.isLivingEntity()) {
            LivingEntity living = target.getLivingEntity();
            if (living.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)) {
                return ComponentApplicationResult.FAIL;
            }

            if (living.isAlive() && living.hasEffect(Effects.holder(EffectInit.CURSE_OF_AGONY.get()))) {
                living.removeEffect(Effects.holder(EffectInit.CURSE_OF_AGONY.get()));
                float damage = modificationData.getValue(Attribute.DAMAGE);
                float radius = modificationData.getValue(Attribute.RADIUS);
                living.hurt(living.damageSources().magic(), damage);
                if (living.isDeadOrDying()) {
                    context.getLevel().getEntities(source.getCaster(), living.getBoundingBox().inflate(radius)).forEach(e -> {
                        if (e instanceof LivingEntity secondaryTarget && !secondaryTarget.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)) {
                            secondaryTarget.hurt(secondaryTarget.damageSources().magic(), damage / 2.0F);
                        }
                    });
                }
            }
        }

        return ComponentApplicationResult.FAIL;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.BLOOD;
    }

    @Override
    public float initialComplexity() {
        return 30.0F;
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.DEMONS;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.AoE.BLOOD;
    }
}
