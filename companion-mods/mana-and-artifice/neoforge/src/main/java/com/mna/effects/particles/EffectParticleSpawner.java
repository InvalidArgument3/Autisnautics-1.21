package com.mna.effects.particles;

import com.mna.ManaAndArtifice;
import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.capabilities.entity.MAPFX;
import com.mna.capabilities.entity.MAPFXProvider;
import com.mna.entities.boss.DemonLord;
import com.mna.particles.types.movers.ParticleOrbitMover;
import com.mna.tools.math.MathUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;

public class EffectParticleSpawner {
    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        Level world = entity.level();
        boolean isThirdPerson = entity != ManaAndArtifice.instance.proxy.getClientPlayer() || Minecraft.getInstance().gameRenderer.getMainCamera().isDetached();
        Opt.of(MAPFXProvider.get(entity))
            .ifPresent(
                pfx -> {
                    pfx.requestSync(entity);
                    if ((pfx.getFlag(entity, MAPFX.Flag.FIRE_SHIELD) || pfx.getFlag(entity, MAPFX.Flag.LIVING_BOMB)) && isThirdPerson) {
                        int amount = (int)(entity.getBbHeight() * 5.0F);
                        MAParticleType type = new MAParticleType(ParticleInit.FLAME_ORBIT.get());
                        if (entity instanceof DemonLord) {
                            type.setColor(Affinity.HELLFIRE.getColor()[0], Affinity.HELLFIRE.getColor()[1], Affinity.HELLFIRE.getColor()[2]);
                            type.setScale(0.075F);
                        }

                        for (int i = 0; i < amount; i++) {
                            world.addParticle(
                                type,
                                entity.getX(),
                                entity.getY() + entity.getBbHeight() / 3.0F * 2.0F * Math.random(),
                                entity.getZ(),
                                0.1F,
                                0.01F + Math.random() * 0.02F,
                                1.0 + Math.random()
                            );
                        }
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.MANA_SHIELD) && isThirdPerson) {
                        for (int i = 0; i < 3; i++) {
                            double angle = Math.random() * 360.0 / 180.0 * Math.PI;
                            Vec3 pos = new Vec3(
                                entity.getX() + Math.cos(angle), entity.getY() + 1.9 + Math.random() * 0.2, entity.getZ() + Math.sin(angle)
                            );
                            world.addParticle(new MAParticleType(ParticleInit.BLUE_SPARKLE_GRAVITY.get()), pos.x, pos.y, pos.z, 0.0, 0.0, 0.0);
                        }
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.BRIARTHORN_BARRIER) && isThirdPerson) {
                        for (int i = 0; i < 3; i++) {
                            double angle = Math.random() * 360.0 / 180.0 * Math.PI;
                            Vec3 pos = new Vec3(
                                entity.getX() + Math.cos(angle), entity.getY() + 0.9 + Math.random() * 0.2, entity.getZ() + Math.sin(angle)
                            );
                            world.addParticle(
                                new MAParticleType(ParticleInit.EARTH.get()),
                                pos.x,
                                pos.y,
                                pos.z,
                                0.0,
                                MathUtils.RandomBetween(0.01, 0.03),
                                0.0
                            );
                        }
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.MIST_FORM) && isThirdPerson) {
                        for (int i = 0; i < 3; i++) {
                            world.addParticle(
                                new MAParticleType(ParticleInit.MIST.get()),
                                entity.getX(),
                                entity.getY() + entity.getBbHeight() / 2.0F,
                                entity.getZ(),
                                (Math.random() - 0.5) * 0.1F,
                                (Math.random() - 0.5) * 0.1F,
                                (Math.random() - 0.5) * 0.1F
                            );
                        }
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.AURA_OF_FROST) && !pfx.getFlag(entity, MAPFX.Flag.MIST_FORM)) {
                        for (int i = 0; i < 3; i++) {
                            world.addParticle(
                                new MAParticleType(ParticleInit.FROST.get())
                                    .setMover(
                                        new ParticleOrbitMover(
                                            entity.getX(), entity.getY() + 0.05F, entity.getZ(), 0.05F, 0.01F, 1.0 + Math.random() * 2.0
                                        )
                                    ),
                                entity.getX(),
                                entity.getY() + 0.05F,
                                entity.getZ(),
                                0.0,
                                Math.random() * 0.05F,
                                0.0
                            );
                        }

                        for (int i = 0; i < 3; i++) {
                            world.addParticle(
                                new MAParticleType(ParticleInit.FROST.get()),
                                entity.getX() - 3.0 + Math.random() * 6.0,
                                entity.getY() + 0.05F,
                                entity.getZ() - 3.0 + Math.random() * 6.0,
                                0.0,
                                Math.random() * 0.01F,
                                0.0
                            );
                        }
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.CIRCLE_OF_POWER) && isThirdPerson) {
                        world.addParticle(
                            new MAParticleType(ParticleInit.BLUE_SPARKLE_VELOCITY.get()).setMaxAge(5),
                            entity.getX() - 0.5 + Math.random(),
                            entity.getY() + Math.random() / 2.0,
                            entity.getZ() - 0.5 + Math.random(),
                            0.0,
                            0.17F,
                            0.0
                        );
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.WIND_WALL) && isThirdPerson) {
                        for (int i = 0; i < 10; i++) {
                            world.addParticle(
                                new MAParticleType(ParticleInit.AIR_ORBIT.get()).setScale(0.05F).setColor(10, 10, 10),
                                entity.getX(),
                                entity.getY(),
                                entity.getZ(),
                                0.1F,
                                0.04F + Math.random() * 0.04F,
                                1.2F
                            );
                        }
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.SOAKED) && Math.random() < 0.5 && !entity.isInWaterOrBubble() && isThirdPerson) {
                        world.addParticle(
                            ParticleTypes.FALLING_WATER,
                            entity.getX() - 0.5 + Math.random(),
                            entity.getY() + Math.random() * entity.getBbHeight(),
                            entity.getZ() - 0.5 + Math.random(),
                            0.0,
                            0.0,
                            0.0
                        );
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.SOUL_TRAP) && Math.random() < 0.5 && isThirdPerson) {
                        world.addParticle(
                            ParticleTypes.SCULK_SOUL,
                            entity.getX() - 0.5 + Math.random(),
                            entity.getY() + Math.random() * entity.getBbHeight(),
                            entity.getZ() - 0.5 + Math.random(),
                            0.0,
                            0.0,
                            0.0
                        );
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.CURSE_OF_AGONY) && isThirdPerson) {
                        world.addParticle(
                            ParticleTypes.ENCHANT,
                            entity.getX() - 0.5 + Math.random(),
                            entity.getY() + Math.random() * entity.getBbHeight(),
                            entity.getZ() - 0.5 + Math.random(),
                            0.0,
                            0.0,
                            0.0
                        );
                        if (world.getGameTime() % 100L == 0L) {
                            for (int i = 0; i < 25; i++) {
                                world.addParticle(
                                    new MAParticleType(ParticleInit.DROPLET.get()).setColor(Affinity.BLOOD).setGravity(0.05F).setPhysics(true),
                                    entity.getX() - 0.5 + Math.random(),
                                    entity.getY() + Math.random() * entity.getBbHeight(),
                                    entity.getZ() - 0.5 + Math.random(),
                                    MathUtils.RandomBetween(-0.25, 0.25),
                                    MathUtils.RandomBetween(0.0, 0.05),
                                    MathUtils.RandomBetween(-0.25, 0.25)
                                );
                            }
                        }
                    }

                    if (pfx.getFlag(entity, MAPFX.Flag.SHACKLES_OF_PAIN) && Math.random() < 0.5 && isThirdPerson) {
                        world.addParticle(
                            new MAParticleType(ParticleInit.SPARKLE_GRAVITY.get()).setColor(150, 220, 181).setScale(0.25F).setPhysics(true),
                            entity.getX() - 0.5 + Math.random(),
                            entity.getY() + Math.random() * entity.getBbHeight(),
                            entity.getZ() - 0.5 + Math.random(),
                            0.0,
                            0.0,
                            0.0
                        );
                    }
                }
            );
    }
}
