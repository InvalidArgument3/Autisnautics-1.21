package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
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
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedEvent;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.items.ItemInit;
import com.mna.tools.TeleportHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;
import com.mna.port.Curios;

public class ComponentBlink extends SpellEffect {
    public ComponentBlink(ResourceLocation guiIcon) {
        super(guiIcon, new AttributeValuePair(Attribute.RANGE, 5.0F, 5.0F, 16.0F, 1.0F, 2.0F));
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (target == SpellTarget.NONE) {
            return ComponentApplicationResult.FAIL;
        }

        Vec3 targetPosition = null;
        LivingEntity tgt = null;
        if (target.isLivingEntity()) {
            if (source.isPlayerCaster()
                && ItemInit.BLINK_PRECISION_RING.get().isEquippedAndHasMana(source.getCaster(), 1.0F, false)
                && source.getCaster() != target.getEntity()) {
                float step = 1.5F;
                Vec3 delta = target.getLivingEntity().getForward().normalize().scale(step);
                tgt = source.getCaster();
                int tries = 0;

                do {
                    tries++;
                    targetPosition = target.getLivingEntity().position().subtract(delta);
                    if (targetPosition.distanceTo(source.getCaster().position()) < step) {
                        ((Player)source.getCaster()).sendSystemMessage(Component.translatable("mna:components/blink.failed"));
                        return ComponentApplicationResult.FAIL;
                    }
                } while (
                    tries <= 10
                        && !TeleportHelper.coordsValidForBlink(
                            context.getServerLevel(), (int)targetPosition.x(), (int)targetPosition.y(), (int)targetPosition.z()
                        )
                );

                Vec3 targetEye = target.getLivingEntity().getEyePosition();
                Player looker = source.getPlayer();
                DelayedEventQueue.pushEvent(context.getLevel(), new TimedDelayedEvent<>("look", 1, targetEye, (k, v) -> looker.lookAt(Anchor.EYES, targetEye)));
                Curios.findFirstCurio(source.getCaster(), ItemInit.BLINK_PRECISION_RING.get())
                    .ifPresent(t -> ItemInit.BLINK_PRECISION_RING.get().consumeMana(t.stack(), 1.0F, source.getPlayer()));
            } else {
                tgt = target.getLivingEntity();
                targetPosition = TeleportHelper.calculateBlinkPosition(
                    modificationData.getValue(Attribute.RANGE), tgt, tgt.getForward(), context.getServerLevel()
                );
            }
        } else {
            if (!target.isBlock()) {
                return ComponentApplicationResult.FAIL;
            }

            if (source.hasCasterReference()
                && source.isPlayerCaster()
                && ItemInit.BLINK_PRECISION_RING.get().isEquippedAndHasMana(source.getCaster(), 1.0F, false)) {
                tgt = source.getCaster();
                BlockPos check = target.getBlock().offset(target.getBlockFace(this).getNormal());
                if (TeleportHelper.coordsValidForBlink(context.getServerLevel(), check.getX(), check.getY(), check.getZ())) {
                    targetPosition = Vec3.atBottomCenterOf(check);
                    if (targetPosition.distanceTo(tgt.position()) > modificationData.getValue(Attribute.RANGE) * 2.0F) {
                        if (tgt instanceof Player) {
                            ((Player)tgt).sendSystemMessage(Component.translatable("mna:components/blink.toofar"));
                        }

                        return ComponentApplicationResult.FAIL;
                    }
                }

                if (source.isPlayerCaster()) {
                    Curios.findFirstCurio(source.getCaster(), ItemInit.BLINK_PRECISION_RING.get())
                        .ifPresent(t -> ItemInit.BLINK_PRECISION_RING.get().consumeMana(t.stack(), 1.0F, source.getPlayer()));
                }
            }
        }

        if (tgt == source.getCaster() && source.isPlayerCaster()) {
            IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(source.getPlayer())).orElse(null);
            if (magic == null || magic.getAirCasts() >= magic.getAirCastLimit(source.getPlayer(), context.getSpell())) {
                return ComponentApplicationResult.FAIL;
            }

            if (!source.getPlayer().onGround()) {
                magic.incrementAirCasts(source.getPlayer(), context.getSpell());
            }
        }

        if (context.getServerLevel().isClientSide() || tgt == null) {
            return ComponentApplicationResult.FAIL;
        }

        if (targetPosition == null) {
            if (tgt instanceof Player) {
                ((Player)tgt).sendSystemMessage(Component.translatable("mna:components/blink.failed"));
            }

            return ComponentApplicationResult.FAIL;
        } else {
            EntityTeleportEvent tpEvent = new EntityTeleportEvent(tgt, targetPosition.x, targetPosition.y, targetPosition.z);
            NeoForge.EVENT_BUS.post(tpEvent);
            if (!tpEvent.isCanceled()) {
                tgt.teleportTo(targetPosition.x, targetPosition.y, targetPosition.z);
            }

            return ComponentApplicationResult.SUCCESS;
        }
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.ENDER;
    }

    @Override
    public void SpawnParticles(Level world, Vec3 impact_position, Vec3 normal, int age, LivingEntity caster, ISpellDefinition recipe) {
        if (age == 0) {
            float particle_spread = 1.0F;
            float v = 1.0F;
            int particleCount = 25;

            for (int i = 0; i < particleCount; i++) {
                Vec3 velocity = new Vec3(0.0, Math.random() * v, 0.0);
                world.addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.ENDER_VELOCITY.get()), caster),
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
    public int requiredXPForRote() {
        return 300;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.SELF;
    }
}
