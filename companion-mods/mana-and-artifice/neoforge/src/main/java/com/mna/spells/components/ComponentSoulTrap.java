package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.faction.IFaction;
import com.mna.api.sound.SFX;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.effects.EffectInit;
import com.mna.factions.Factions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class ComponentSoulTrap extends PotionEffectComponent {
    public ComponentSoulTrap(ResourceLocation guiIcon) {
        super(guiIcon, EffectInit.SOUL_TRAP, new AttributeValuePair(Attribute.DURATION, 120.0F, 30.0F, 600.0F, 30.0F, 2.0F));
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.UNDEAD;
    }

    @Override
    public int requiredXPForRote() {
        return 90;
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
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.Single.SOUL_TRAP;
    }

    @Override
    public float getSoundVolume() {
        return 0.5F;
    }
}
