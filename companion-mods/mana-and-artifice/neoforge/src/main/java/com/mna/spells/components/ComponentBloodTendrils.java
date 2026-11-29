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
import com.mna.entities.summon.BloodTendril;
import com.mna.factions.Factions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class ComponentBloodTendrils extends SpellEffect {
    public ComponentBloodTendrils(ResourceLocation guiIcon) {
        super(guiIcon, new AttributeValuePair(Attribute.DURATION, 30.0F, 30.0F, 1200.0F, 30.0F, 1.0F));
    }

    @Override
    public int requiredXPForRote() {
        return 80;
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (context.hasEntityBeenAffected(this, source.getCaster())) {
            return ComponentApplicationResult.FAIL;
        }

        context.addAffectedEntity(this, source.getCaster());
        int offsetCount = 0;

        while (!context.getServerLevel().isEmptyBlock(target.getBlock().above(offsetCount)) && offsetCount < 5) {
            offsetCount++;
        }

        if (offsetCount >= 5) {
            return ComponentApplicationResult.FAIL;
        }

        BloodTendril tendril = new BloodTendril(context.getServerLevel())
            .setSummoner(source.getCaster(), (int)(modificationData.getValue(Attribute.DURATION) * 20.0F));
        tendril.setPos(target.getPosition().x, target.getPosition().y + offsetCount - 0.5, target.getPosition().z);
        tendril.invulnerableTime = 60;
        context.getServerLevel().addFreshEntity(tendril);
        target.overrideSpellTarget(tendril);
        return ComponentApplicationResult.SUCCESS;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.BLOOD;
    }

    @Override
    public boolean canBeChanneled() {
        return false;
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.DEMONS;
    }

    @Override
    public float ire() {
        return 0.02F;
    }

    @Override
    public float initialComplexity() {
        return 20.0F;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.Single.BLOOD;
    }
}
