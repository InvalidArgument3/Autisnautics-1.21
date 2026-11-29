package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.spells.SpellPartTags;
import com.mna.api.spells.SpellReagent;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.blocks.BlockInit;
import com.mna.effects.EffectInit;
import com.mna.factions.Factions;
import com.mna.items.relic.CrystallizedWind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.mna.port.ItemHelper;

public class ComponentLevitation extends PotionEffectComponent {
    List<SpellReagent> permanenceReagents;

    public ComponentLevitation(ResourceLocation guiIcon) {
        super(guiIcon, EffectInit.LEVITATION, new AttributeValuePair(Attribute.DURATION, 120.0F, 30.0F, 600.0F, 30.0F, 10.0F));
        this.addReagent(new ItemStack(Items.FEATHER), false, false, true, Factions.FEY);
        this.addPermanencyReagent(new ItemStack(BlockInit.TARMA_ROOT.get()), Factions.FEY);
        this.makePermanentFor(Factions.FEY);
    }

    @Override
    protected boolean checkPermanencyReagents(SpellSource source, SpellTarget target, SpellContext context) {
        return source.isPlayerCaster() && source.getCaster() == target.getEntity() && CrystallizedWind.FindOn(source.getCaster())
            ? true
            : super.checkPermanencyReagents(source, target, context);
    }

    @Override
    protected List<SpellReagent> getPermanencyReagents(Player caster, InteractionHand hand) {
        return CrystallizedWind.FindOn(caster) ? new ArrayList<>() : super.getPermanencyReagents(caster, hand);
    }

    @Override
    public int requiredXPForRote() {
        return 200;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.WIND;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.FRIENDLY;
    }

    @Override
    public float initialComplexity() {
        return 20.0F;
    }
}
