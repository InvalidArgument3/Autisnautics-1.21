package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.faction.IFaction;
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
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.mna.port.Effects;
import com.mna.port.ItemHelper;

public class ComponentShacklesOfPain extends PotionEffectComponent {
    public static final String KEY_SHACKLE_TARGET = "shackles_of_pain_target";

    public ComponentShacklesOfPain(ResourceLocation guiIcon) {
        super(
            guiIcon,
            EffectInit.SHACKLES_OF_PAIN,
            new AttributeValuePair(Attribute.DURATION, 60.0F, 30.0F, 600.0F, 30.0F, 5.0F),
            new AttributeValuePair(Attribute.LESSER_MAGNITUDE, 1.0F, 0.5F, 2.5F, 0.25F, 15.0F)
        );
        this.addReagent(new ItemStack(Items.CHAIN));
        this.addReagent(new ItemStack(Items.SWEET_BERRIES));
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (source.isPlayerCaster() && target.isEntity() && source.getCaster() != target.getEntity()) {
            LivingEntity shackleTarget = getShackleTarget(source.getPlayer());
            if (shackleTarget != null) {
                shackleTarget.removeEffect(Effects.holder(EffectInit.SHACKLES_OF_PAIN.get()));
            }

            source.getPlayer().getPersistentData().putInt("shackles_of_pain_target", target.getEntity().getId());
            return super.ApplyEffect(source, target, modificationData, context);
        } else {
            return ComponentApplicationResult.FAIL;
        }
    }

    @Override
    public int requiredXPForRote() {
        return 135;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.BLOOD;
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.DEMONS;
    }

    @Override
    public float ire() {
        return 0.05F;
    }

    @Override
    public boolean canBeChanneled() {
        return false;
    }

    @Override
    public float initialComplexity() {
        return 60.0F;
    }

    @Nullable
    public static LivingEntity getShackleTarget(Player player) {
        CompoundTag persistent = player.getPersistentData();
        if (persistent.contains("shackles_of_pain_target")) {
            Entity e = player.level().getEntity(persistent.getInt("shackles_of_pain_target"));
            if (e != null && e instanceof LivingEntity living && living.hasEffect(Effects.holder(EffectInit.SHACKLES_OF_PAIN.get()))) {
                if (living.distanceTo(player) < 16.0F) {
                    return living;
                }

                living.removeEffect(Effects.holder(EffectInit.SHACKLES_OF_PAIN.get()));
            }

            persistent.remove("shackles_of_pain_target");
        }

        return null;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SoundEvents.CHAIN_PLACE;
    }
}
