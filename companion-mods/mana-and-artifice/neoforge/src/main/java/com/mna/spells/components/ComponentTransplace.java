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
import com.mna.items.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

public class ComponentTransplace extends SpellEffect {
    public ComponentTransplace(ResourceLocation guiIcon) {
        super(guiIcon, new AttributeValuePair(Attribute.RANGE, 8.0F, 8.0F, 32.0F, 8.0F, 2.0F));
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (source.getCaster() == null) {
            return ComponentApplicationResult.FAIL;
        }

        if (target.isLivingEntity()) {
            double range = modificationData.getValue(Attribute.RANGE);
            if (ItemInit.BLINK_PRECISION_RING.get().isEquippedAndHasMana(source.getCaster(), 1.0F, true)) {
                range *= 2.0;
            }

            if (source.getCaster().level().dimension().equals(target.getLivingEntity().level().dimension())
                && source.getCaster().distanceTo(target.getLivingEntity()) <= range) {
                Vec3 casterPos = source.getOrigin();
                Vec3 targetPos = target.getLivingEntity().position();
                EntityTeleportEvent tpEventCaster = new EntityTeleportEvent(source.getCaster(), targetPos.x, targetPos.y, targetPos.z);
                NeoForge.EVENT_BUS.post(tpEventCaster);
            if (!tpEventCaster.isCanceled()) {
                    source.getCaster().teleportTo(targetPos.x, targetPos.y, targetPos.z);
                }

                EntityTeleportEvent tpEventTarget = new EntityTeleportEvent(
                    target.getLivingEntity(), casterPos.x, casterPos.y, casterPos.z
                );
                NeoForge.EVENT_BUS.post(tpEventTarget);
            if (!tpEventTarget.isCanceled()) {
                    target.getLivingEntity().teleportTo(casterPos.x, casterPos.y, casterPos.z);
                }

                return ComponentApplicationResult.SUCCESS;
            }
        }

        return ComponentApplicationResult.FAIL;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.ENDER;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.Single.ENDER;
    }

    @Override
    public void SpawnParticles(Level world, Vec3 impact_position, Vec3 normal, int age, LivingEntity caster, ISpellDefinition recipe) {
        if (age < 5) {
            Vec3 rotationOffset = new Vec3(1.5, 0.0, 0.0);
            BlockPos bp = BlockPos.containing(impact_position).offset(0, -1, 0);

            for (int angle = 0; angle < 360; angle += 30) {
                Vec3 point = rotationOffset.yRot((float)(angle * Math.PI / 180.0));
                world.addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.ENDER.get()), caster),
                    bp.getX() + 0.5F + point.x,
                    bp.getY(),
                    bp.getZ() + 0.5F + point.z,
                    bp.getX() + 0.5F,
                    bp.getY() + 2,
                    bp.getZ() + 0.5F
                );
            }
        }
    }

    @Override
    public float initialComplexity() {
        return 20.0F;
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
    public SpellPartTags getUseTag() {
        return SpellPartTags.NEUTRAL;
    }
}
