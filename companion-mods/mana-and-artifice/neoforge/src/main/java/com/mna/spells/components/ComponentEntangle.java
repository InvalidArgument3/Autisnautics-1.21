package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.spells.ComponentApplicationResult;
import com.mna.api.spells.SpellPartTags;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.effects.EffectInit;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ComponentEntangle extends PotionEffectComponent {
    public ComponentEntangle(ResourceLocation guiIcon) {
        super(guiIcon, EffectInit.ENTANGLE, new AttributeValuePair(Attribute.DURATION, 3.0F, 3.0F, 8.0F, 1.0F, 12.0F));
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (target.isLivingEntity()) {
            long nextApplicationValid = target.getLivingEntity().getPersistentData().getLong("entangle_apply");
            long current = target.getLivingEntity().level().getGameTime();
            if (current >= nextApplicationValid || nextApplicationValid - current > 400L) {
                nextApplicationValid = (long)((float)(current + 200L) + modificationData.getValue(Attribute.DURATION) * 20.0F);
                target.getLivingEntity().getPersistentData().putLong("entangle_apply", nextApplicationValid);
                return super.ApplyEffect(source, target, modificationData, context);
            }
        }

        return ComponentApplicationResult.FAIL;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Buff.EARTH;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.EARTH;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.HARMFUL;
    }

    @Override
    public void SpawnParticles(Level world, Vec3 impact_position, Vec3 normal, int age, LivingEntity caster, ISpellDefinition recipe) {
        if (age <= 10) {
            float particle_spread = 1.0F;
            float v = 0.4F;
            int particleCount = 10;

            for (int i = 0; i < particleCount; i++) {
                Vec3 velocity = new Vec3(0.0, Math.random() * v, 0.0);
                MAParticleType mpt = recipe.colorParticle(
                    new MAParticleType(world.random.nextBoolean() ? ParticleInit.EARTH.get() : ParticleInit.DUST.get()), caster
                );
                world.addParticle(
                    mpt,
                    impact_position.x + (-particle_spread + Math.random() * particle_spread * 2.0),
                    impact_position.y + (-particle_spread + Math.random() * particle_spread * 2.0),
                    impact_position.z + (-particle_spread + Math.random() * particle_spread * 2.0),
                    velocity.x,
                    velocity.y,
                    velocity.z
                );
            }
        }
    }

    @Override
    public float initialComplexity() {
        return 60.0F;
    }

    @Override
    public boolean canBeChanneled() {
        return false;
    }

    @Override
    public boolean targetsBlocks() {
        return false;
    }

    @Override
    public int requiredXPForRote() {
        return 100;
    }

    @Override
    public List<Affinity> getValidTinkerAffinities() {
        return Arrays.asList(Affinity.ARCANE, Affinity.ENDER, Affinity.WATER, Affinity.WIND, Affinity.ICE, Affinity.LIGHTNING, Affinity.EARTH);
    }
}
