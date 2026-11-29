package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.faction.IFaction;
import com.mna.api.sound.SFX;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.effects.EffectInit;
import com.mna.factions.Factions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.mna.port.ItemHelper;

public class ComponentCurseOfAgony extends PotionEffectComponent {
    public ComponentCurseOfAgony(ResourceLocation guiIcon) {
        super(guiIcon, EffectInit.CURSE_OF_AGONY);
        this.addReagent(new ItemStack(Items.CHORUS_FRUIT));
    }

    @Override
    protected boolean checkPermanencyReagents(SpellSource source, SpellTarget target, SpellContext context) {
        return true;
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.DEMONS;
    }

    @Override
    public boolean canBeChanneled() {
        return false;
    }

    @Override
    public int requiredXPForRote() {
        return 200;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.BLOOD;
    }

    @Override
    public float initialComplexity() {
        return 50.0F;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.Single.CURSE_OF_AGONY;
    }

    @Override
    public float getSoundVolume() {
        return 0.75F;
    }
}
