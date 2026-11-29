package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.config.GeneralConfigValues;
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
import com.mna.entities.summon.Simulacrum;
import com.mna.factions.Factions;
import com.mna.tools.SummonUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;

public class ComponentSimulacrum extends SpellEffect {
    public ComponentSimulacrum(ResourceLocation guiIcon) {
        super(
            guiIcon,
            new AttributeValuePair(Attribute.MAGNITUDE, 1.0F, 1.0F, 2.0F, 1.0F, 40.0F),
            new AttributeValuePair(Attribute.RANGE, 0.5F, 0.5F, 1.5F, 0.5F, 0.0F),
            new AttributeValuePair(Attribute.PRECISION, 1.0F, 5.0F, 20.0F, 1.0F, 10.0F)
        );
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.FEY;
    }

    @Override
    public float ire() {
        return 0.15F;
    }

    @Override
    public int requiredXPForRote() {
        return 150;
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (!source.isPlayerCaster()) {
            return ComponentApplicationResult.FAIL;
        }

        if (context.countAffectedEntities(this) > 0) {
            return ComponentApplicationResult.FAIL;
        }

        context.addAffectedEntity(this, source.getCaster());
        float healthGiven = modificationData.getValue(Attribute.PRECISION);
        int numSimulacrums = (int)modificationData.getValue(Attribute.MAGNITUDE);
        float dist = modificationData.getValue(Attribute.RANGE);
        Player player = source.getPlayer();
        if (player.hurt(player.damageSources().fellOutOfWorld(), numSimulacrums * healthGiven)) {
            SummonUtils.limitSummonsOfType(player, "mna:simulacrum_ids", Simulacrum.class, 0);

            for (int i = 0; i < numSimulacrums; i++) {
                float offset = (float)((i % 2 == 0 ? dist : -dist) * (Math.floor(i / 2) + 2.0));
                Simulacrum simulacrum = new Simulacrum(context.getLevel(), (int)(healthGiven * GeneralConfigValues.BrimstonePerHeart), player, offset);
                SummonUtils.tagAsSummon(simulacrum, player);
                SummonUtils.addTrackedEntity(player, simulacrum, "mna:simulacrum_ids");
                context.getLevel().addFreshEntity(simulacrum);
            }

            return ComponentApplicationResult.SUCCESS;
        } else {
            return ComponentApplicationResult.FAIL;
        }
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.BLOOD;
    }

    @Override
    public float initialComplexity() {
        return 10.0F;
    }

    @Override
    public boolean canBeChanneled() {
        return false;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.AoE.BLOOD;
    }
}
