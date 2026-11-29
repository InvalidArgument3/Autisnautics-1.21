package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.faction.IFaction;
import com.mna.api.spells.SpellPartTags;
import com.mna.api.spells.SpellReagent;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.effects.EffectInit;
import com.mna.factions.Factions;
import com.mna.items.ItemInit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.apache.commons.lang3.mutable.MutableBoolean;
import com.mna.port.ItemHelper;
import com.mna.port.capabilities.Opt;

public class ComponentMistForm extends PotionEffectComponent {
    public ComponentMistForm(ResourceLocation guiIcon) {
        super(guiIcon, EffectInit.MIST_FORM, new AttributeValuePair(Attribute.DURATION, 120.0F, 30.0F, 600.0F, 30.0F, 5.0F));
        this.addReagent(new ItemStack(Items.PHANTOM_MEMBRANE), Factions.UNDEAD);
    }

    @Override
    protected boolean checkPermanencyReagents(SpellSource source, SpellTarget target, SpellContext context) {
        return source.isPlayerCaster() && target.getEntity() == source.getCaster() && this.hasUndeadSetBonus(source.getPlayer())
            ? true
            : super.checkPermanencyReagents(source, target, context);
    }

    @Override
    protected List<SpellReagent> getPermanencyReagents(Player caster, InteractionHand hand) {
        return this.hasUndeadSetBonus(caster) ? new ArrayList<>() : super.getPermanencyReagents(caster, hand);
    }

    private boolean hasUndeadSetBonus(Player caster) {
        if (caster == null) {
            return false;
        }

        MutableBoolean setBonusPermanent = new MutableBoolean(false);
        Opt.of(PlayerProgressionProvider.get(caster)).ifPresent(p -> {
            if (p.getAlliedFaction() == Factions.UNDEAD && ItemInit.BONE_ARMOR__CHEST.get().isSetEquipped(caster)) {
                setBonusPermanent.setTrue();
            }
        });
        return setBonusPermanent.booleanValue();
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.UNDEAD;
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
    public float initialComplexity() {
        return 75.0F;
    }

    @Override
    public boolean targetsBlocks() {
        return false;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.SELF;
    }

    @Override
    public List<Affinity> getValidTinkerAffinities() {
        return Arrays.asList(Affinity.ARCANE, Affinity.WATER, Affinity.WIND, Affinity.ICE);
    }
}
