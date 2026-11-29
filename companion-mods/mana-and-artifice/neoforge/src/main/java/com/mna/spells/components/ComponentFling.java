package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.capabilities.IPlayerMagic;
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
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.effects.EffectInit;
import com.mna.entities.boss.BossMonster;
import com.mna.interop.CuriosInterop;
import com.mna.items.ItemInit;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import top.theillusivec4.curios.api.SlotTypePreset;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class ComponentFling extends SpellEffect {
    public static final String FLING_STRENGTH = "mna:flung";
    public static final String FLING_TIME = "mna:fling_time";

    public ComponentFling(ResourceLocation guiIcon) {
        super(guiIcon, new AttributeValuePair(Attribute.SPEED, 1.0F, 1.0F, 3.0F, 1.0F, 5.0F));
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        float speed = modificationData.getValue(Attribute.SPEED) / 1.5F;
        if (!target.isEntity()) {
            return ComponentApplicationResult.FAIL;
        }

        Entity eTarget = target.getEntity();
        if (target.getEntity() == source.getCaster()) {
            Entity vehicle = source.getCaster().getVehicle();
            if (vehicle != null) {
                eTarget = vehicle;
            }
        }

        if (eTarget instanceof LivingEntity le) {
            float max_velocity = 1.0F + 0.25F * modificationData.getValue(Attribute.SPEED);
            if (CuriosInterop.IsItemInCurioSlot(ItemInit.AIR_CAST_RING.get(), le, SlotTypePreset.RING)) {
                max_velocity = 4.0F;
                speed += 0.5F;
            }

            MobEffectInstance effect = le.getEffect(Effects.holder(EffectInit.ENLARGE.get()));
            if (effect != null) {
                speed = (float)(speed * (1.0 - 0.1 * (effect.getAmplifier() + 1)));
                max_velocity *= 0.5F;
            }

            effect = le.getEffect(Effects.holder(EffectInit.REDUCE.get()));
            if (effect != null) {
                speed = (float)(speed * (1.0 + 0.2 * (effect.getAmplifier() + 1)));
                max_velocity = (float)(max_velocity * (1.0 + 0.2 * (effect.getAmplifier() + 1)));
            }

            if (source.hasCasterReference() && le == source.getCaster()) {
                if (source.isPlayerCaster()) {
                    IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(source.getPlayer())).orElse(null);
                    if (magic == null || magic.getAirCasts() >= magic.getAirCastLimit(source.getPlayer(), context.getSpell())) {
                        return ComponentApplicationResult.FAIL;
                    }

                    if (!source.getPlayer().onGround()) {
                        magic.incrementAirCasts(source.getPlayer(), context.getSpell());
                    }

                    if (source.getPlayer().getItemInHand(source.getHand()).getItem() == ItemInit.ICARIAN_FLIGHT.get()) {
                        max_velocity = 1000.0F;
                    }
                }

                Vec3 motion = source.getCaster().getLookAngle().normalize();
                motion = motion.scale(speed);
                source.getCaster().push(motion.x, motion.y, motion.z);
                motion = source.getCaster().getDeltaMovement();
                if (motion.length() > max_velocity) {
                    double scale = max_velocity / motion.length();
                    source.getCaster().setDeltaMovement(motion.scale(scale));
                }

                source.getCaster().hurtMarked = true;
                if (source.isPlayerCaster()) {
                    ((ServerPlayer)source.getPlayer()).connection.send(new ClientboundSetEntityMotionPacket(le));
                }

                setFlags(le, speed);
                return ComponentApplicationResult.SUCCESS;
            } else if (le instanceof Player targetPlayer) {
                Vec3 motion = source.hasCasterReference() ? source.getCaster().getLookAngle() : targetPlayer.getLookAngle();
                flingTarget(targetPlayer, motion, speed, max_velocity, source.getCaster() instanceof BossMonster ? 0.5F : 1.0F);
                return ComponentApplicationResult.SUCCESS;
            } else {
                float mX = (float)(source.getOrigin().x() - target.getLivingEntity().getX());
                float mZ = (float)(source.getOrigin().z() - target.getLivingEntity().getZ());
                if (source.getCaster().getVehicle() == le) {
                    mX = (float)(-source.getCaster().getForward().x);
                    mZ = (float)(-source.getCaster().getForward().z);
                }

                flingTarget(le, new Vec3(mX, speed, mZ), speed, max_velocity);
                return ComponentApplicationResult.SUCCESS;
            }
        } else {
            float mX = (float)(source.getOrigin().x() - eTarget.getX());
            float mZ = (float)(source.getOrigin().z() - eTarget.getZ());
            if (source.getCaster().getVehicle() == eTarget) {
                mX = (float)(-source.getCaster().getForward().x);
                mZ = (float)(-source.getCaster().getForward().z);
            }

            eTarget.hasImpulse = true;
            Vec3 vector3d = eTarget.getDeltaMovement();
            Vec3 vector3d1 = new Vec3(mX, 0.0, mZ).normalize().scale(speed);
            eTarget.setDeltaMovement(
                vector3d.x / 2.0 - vector3d1.x,
                eTarget.onGround() ? Math.min(0.4, vector3d.y / 2.0 + speed) : vector3d.y,
                vector3d.z / 2.0 - vector3d1.z
            );
            return ComponentApplicationResult.SUCCESS;
        }
    }

    public static void flingTarget(LivingEntity target, Vec3 direction, float strength, float kbResistFactor) {
        flingTarget(target, direction, strength, 2.0F, kbResistFactor);
    }

    public static void flingTarget(LivingEntity target, Vec3 direction, float strength, float max_velocity, float kbResistFactor) {
        if (target != null) {
            MobEffectInstance effect = target.getEffect(Effects.holder(EffectInit.ENLARGE.get()));
            if (effect != null) {
                strength = (float)(strength * (1.0 - 0.1 * (effect.getAmplifier() + 1)));
                max_velocity *= 0.5F;
            }

            effect = target.getEffect(Effects.holder(EffectInit.REDUCE.get()));
            if (effect != null) {
                strength = (float)(strength * (1.0 + 0.2 * (effect.getAmplifier() + 1)));
                max_velocity = (float)(max_velocity * (1.0 + 0.2 * (effect.getAmplifier() + 1)));
            }

            if (target instanceof Player targetPlayer) {
                Vec3 motion = direction.normalize().scale(strength);
                targetPlayer.push(motion.x, motion.y, motion.z);
                motion = targetPlayer.getDeltaMovement();
                if (motion.length() > max_velocity) {
                    double scale = max_velocity / motion.length();
                    targetPlayer.setDeltaMovement(motion.scale(scale));
                }

                targetPlayer.hurtMarked = true;
                ((ServerPlayer)targetPlayer).connection.send(new ClientboundSetEntityMotionPacket(targetPlayer));
                if (!CuriosInterop.IsItemInCurioSlot(ItemInit.AIR_CAST_RING.get(), targetPlayer, SlotTypePreset.RING)) {
                    setFlags(targetPlayer, strength);
                }
            } else {
                LivingKnockBackEvent event = CommonHooks.onLivingKnockBack(target, strength, direction.x, direction.z);
                if (!event.isCanceled()) {
                    double kbRes = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                    strength = event.getStrength();
                    direction = new Vec3(event.getRatioX(), 0.0, event.getRatioZ());
                    strength = (float)(strength * (1.0 - kbRes * kbResistFactor));
                    if (!(strength <= 0.0)) {
                        target.hasImpulse = true;
                        Vec3 vec3 = target.getDeltaMovement();
                        Vec3 vec31 = new Vec3(direction.x, 0.0, direction.z).normalize().scale(strength);
                        target.setDeltaMovement(
                            vec3.x / 2.0 - vec31.x,
                            target.onGround() ? Math.min(0.4, vec3.y / 2.0 + strength) : vec3.y,
                            vec3.z / 2.0 - vec31.z
                        );
                    }
                }

                target.push(0.0, 0.2F * strength, 0.0);
                if (target instanceof PathfinderMob) {
                    ((PathfinderMob)target).getNavigation().stop();
                }

                setFlags(target, strength);
            }
        }
    }

    private static void setFlags(LivingEntity le, float strength) {
        le.getPersistentData().putFloat("mna:flung", strength);
        le.getPersistentData().putLong("mna:fling_time", le.level().getGameTime());
        le.hasImpulse = true;
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.Single.WIND;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.WIND;
    }

    @Override
    public void SpawnParticles(Level world, Vec3 impact_position, Vec3 normal, int age, LivingEntity caster, ISpellDefinition recipe) {
        if (age <= 10) {
            float particle_spread = 1.0F;
            int particleCount = 10;
            Vec3 velocity = caster != null ? caster.getLookAngle() : new Vec3(0.0, 0.1, 0.0);

            for (int i = 0; i < particleCount; i++) {
                world.addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.AIR_VELOCITY.get()).setScale(0.2F).setColor(10, 10, 10), caster),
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
        return 10.0F;
    }

    @Override
    public boolean targetsBlocks() {
        return false;
    }

    @Override
    public int requiredXPForRote() {
        return 200;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.HARMFUL;
    }
}
