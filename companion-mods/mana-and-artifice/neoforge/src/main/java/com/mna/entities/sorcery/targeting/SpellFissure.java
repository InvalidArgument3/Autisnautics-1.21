package com.mna.entities.sorcery.targeting;

import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.spells.ComponentApplicationResult;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.entities.EntityInit;
import com.mna.entities.sorcery.base.ChanneledSpellEntity;
import com.mna.particles.types.movers.ParticleOrbitMover;
import com.mna.particles.types.movers.ParticleVelocityMover;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.math.MathUtils;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class SpellFissure extends ChanneledSpellEntity {
    public SpellFissure(EntityType<? extends SpellFissure> type, Level world) {
        super(type, world);
    }

    public SpellFissure(LivingEntity caster, ISpellDefinition spell, Level world) {
        super(EntityInit.SPELL_FISSURE.get(), caster, spell, world);
        this.setPos(caster.getX(), caster.getY(), caster.getZ());
    }

    public float maxUpStep() {
        return 2.0F;
    }

    @Override
    public void tick() {
        SpellRecipe recipe = this.getSpell();
        if (!this.level().isClientSide() && !recipe.isValid()) {
            this.remove(RemovalReason.DISCARDED);
        } else {
            LivingEntity caster = this.getCaster();
            if (caster != null && caster.isAlive() && caster.level().dimension().equals(this.level().dimension())) {
                if (!this.level().isClientSide() && this.tickCount >= this.getMaxAge()) {
                    if (!this.level().isClientSide()) {
                        this.applyEffect(caster.getUseItem(), recipe, caster, (ServerLevel)this.level());
                        this.remove(RemovalReason.DISCARDED);
                    }
                } else if (caster.getUseItemRemainingTicks() > 0 && !caster.getUseItem().isEmpty()) {
                    if (this.snapToGround()) {
                        this.updateRotation(caster);
                        this.setOnGround(true);
                        this.move(MoverType.SELF, this.getDeltaMovement());
                        if (this.level().isClientSide()) {
                            this.spawnParticles();
                            this.playSounds();
                        }
                    }
                } else {
                    if (!this.level().isClientSide()) {
                        this.applyEffect(caster.getUseItem(), recipe, caster, (ServerLevel)this.level());
                        this.remove(RemovalReason.DISCARDED);
                    }
                }
            } else {
                if (!this.level().isClientSide()) {
                    this.remove(RemovalReason.DISCARDED);
                }
            }
        }
    }

    private boolean snapToGround() {
        BlockPos curPos = this.blockPosition();
        int count = 0;
        if (!this.level().isEmptyBlock(curPos)) {
            return true;
        }

        do {
            count++;
            curPos = curPos.below();
            if (!this.level().isEmptyBlock(curPos)) {
                this.setPos(this.getX(), curPos.getY() + 1, this.getZ());
                return true;
            }
        } while (count < 3);

        this.remove(RemovalReason.DISCARDED);
        return false;
    }

    private void updateRotation(LivingEntity caster) {
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        Vec3 source = caster.getEyePosition();
        Vec3 target = caster.getEyePosition().add(caster.getForward().normalize().scale(64.0));
        ClipContext clipContext = new ClipContext(source, target, Block.COLLIDER, Fluid.NONE, caster);
        BlockHitResult bhr = this.level().clip(clipContext);
        if (bhr.getType() == Type.BLOCK) {
            this.lookAt(Anchor.FEET, bhr.getLocation());
        } else {
            this.turn(caster.getXRot(), caster.getYRot());
        }

        this.setDeltaMovement(this.getForward().normalize().scale(this.getShapeAttribute(Attribute.SPEED)));
    }

    @Override
    protected void applyEffect(ItemStack stack, SpellRecipe recipe, LivingEntity caster, ServerLevel world) {
        float spellRadius = recipe.getShape().getValue(Attribute.RADIUS);
        SpellContext context = new SpellContext(this.level(), recipe, this);
        SpellSource source = new SpellSource(caster, InteractionHand.MAIN_HAND);
        Direction face = Direction.UP;
        HashMap<SpellEffect, ComponentApplicationResult> results = new HashMap<>();
        if (recipe.getComponents().stream().anyMatch(c -> c.getPart().targetsBlocks())) {
            int radius = (int)Math.floor(spellRadius);
            if (radius < 0) {
                radius = 0;
            }

            for (int i = -radius; i <= radius; i++) {
                for (int j = -radius; j <= radius; j++) {
                    for (int k = -radius; k <= radius; k++) {
                        BlockPos adjusted = this.blockPosition().below().offset(i, j, k);
                        HashMap<SpellEffect, ComponentApplicationResult> loopRes = SpellCaster.ApplyComponents(
                            recipe, source, new SpellTarget(adjusted, face).doNotOffsetFace(), context
                        );
                        SpellCaster.mergeComponentResults(results, loopRes);
                    }
                }
            }
        }

        if (recipe.getComponents().stream().anyMatch(c -> c.getPart().targetsEntities())) {
            float radius = recipe.getShape().getValue(Attribute.RADIUS);

            for (Entity target : this.level().getEntities(this, this.getBoundingBox().inflate(radius), e -> !e.isInvulnerable())) {
                if (target != null && target != caster) {
                    HashMap<SpellEffect, ComponentApplicationResult> loopRes = SpellCaster.ApplyComponents(recipe, source, new SpellTarget(target), context);
                    SpellCaster.mergeComponentResults(results, loopRes);
                }
            }
        }

        if (results.size() > 0) {
            List<SpellEffect> appliedEffects = results.entrySet()
                .stream()
                .map(e -> e.getValue().is_success ? e.getKey() : null)
                .filter(e -> e != null)
                .collect(Collectors.toList());
            SpellCaster.spawnClientFX(this.level(), this.position(), new Vec3(0.0, 1.0, 0.0), source, appliedEffects);
        }
    }

    @Override
    protected void spawnParticles() {
        super.spawnParticles();
        BlockPos belowPos = this.blockPosition().below();
        if (!this.level().isEmptyBlock(belowPos)) {
            Vec3 pos = this.position();
            FluidState flState = this.level().getFluidState(belowPos);
            if (!flState.isEmpty()) {
                ParticleOptions particle = flState.getDripParticle();
                if (particle != null) {
                    for (int i = 0; i < 2; i++) {
                        this.level()
                            .addParticle(particle, pos.x - 1.0 + 2.0 * Math.random(), pos.y, pos.z - 1.0 + 2.0 * Math.random(), 0.0, 0.0, 0.0);
                    }
                }
            } else {
                BlockState below = this.level().getBlockState(belowPos);
                ItemStack belowStack = new ItemStack(below.getBlock());
                if (belowStack.isEmpty()) {
                    belowStack = new ItemStack(Blocks.STONE);
                }

                for (int i = 0; i < 2; i++) {
                    this.level()
                        .addParticle(
                            new MAParticleType(ParticleInit.ITEM.get())
                                .setStack(belowStack)
                                .setScale(0.15F)
                                .setMover(new ParticleVelocityMover(0.0, 0.2F, 0.0, true))
                                .setGravity(0.05F),
                            pos.x - 1.0 + 2.0 * Math.random(),
                            pos.y,
                            pos.z - 1.0 + 2.0 * Math.random(),
                            0.0,
                            0.0,
                            0.0
                        );
                }
            }
        }
    }

    @Override
    protected void spawnAirParticles(SpellRecipe recipe) {
        Vec3 pos = this.position();

        for (int i = 0; i < 5; i++) {
            this.level()
                .addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.AIR_ORBIT.get()).setColor(10, 10, 10).setScale(0.1F), this.getCaster()),
                    pos.x - 1.0 + 2.0 * Math.random(),
                    pos.y,
                    pos.z - 1.0 + 2.0 * Math.random(),
                    0.1F,
                    0.1F,
                    1.25
                );
        }
    }

    @Override
    protected void spawnEarthParticles(SpellRecipe recipe) {
        Vec3 pos = this.position();

        for (int i = 0; i < 5; i++) {
            this.level()
                .addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.DUST.get()), this.getCaster()).setScale(0.1F).setGravity(0.05F),
                    pos.x - 1.0 + 2.0 * Math.random(),
                    pos.y,
                    pos.z - 1.0 + 2.0 * Math.random(),
                    0.0,
                    0.1F,
                    0.0
                );
        }
    }

    @Override
    protected void spawnFireParticles(SpellRecipe recipe, boolean hellfire, boolean lightning) {
        Vec3 pos = this.position();

        for (int i = 0; i < 5; i++) {
            if (hellfire) {
                Vec3 pStart = new Vec3(pos.x - 1.0 + 2.0 * Math.random(), pos.y, pos.z - 1.0 + 2.0 * Math.random());
                this.level()
                    .addParticle(
                        recipe.colorParticle(
                            new MAParticleType(
                                ParticleInit.HELLFIRE
                                    .get()
                                    .setScale(0.1F)
                                    .setMover(new ParticleOrbitMover(pStart.x, pStart.y, pStart.z, 0.1F, 0.1F, 1.25))
                            ),
                            this.getCaster()
                        ),
                        pStart.x,
                        pStart.y,
                        pStart.z,
                        0.0,
                        0.0,
                        0.0
                    );
            } else if (lightning) {
                Vec3 pStart = new Vec3(pos.x - 1.0 + 2.0 * Math.random(), pos.y, pos.z - 1.0 + 2.0 * Math.random());
                Vec3 pEnd = pStart.add(0.0, Math.random() + 0.5, 0.0);
                this.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.LIGHTNING_BOLT.get()), this.getCaster()),
                        pStart.x,
                        pStart.y,
                        pStart.z,
                        pEnd.x,
                        pEnd.y,
                        pEnd.z
                    );
            } else {
                this.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.FLAME_ORBIT.get().setScale(0.1F)), this.getCaster()),
                        pos.x - 1.0 + 2.0 * Math.random(),
                        pos.y,
                        pos.z - 1.0 + 2.0 * Math.random(),
                        0.1F,
                        0.1F,
                        1.25
                    );
            }
        }
    }

    @Override
    protected void spawnWaterParticles(SpellRecipe recipe, boolean ice) {
        Vec3 pos = this.position();

        for (int i = 0; i < 5; i++) {
            this.level()
                .addParticle(
                    recipe.colorParticle(new MAParticleType(ice ? ParticleInit.FROST.get() : ParticleInit.WATER.get()), this.getCaster()),
                    pos.x - 0.5 + Math.random(),
                    pos.y + Math.random() * 0.1,
                    pos.z - 0.5 + Math.random(),
                    0.0,
                    0.0,
                    0.0
                );
        }
    }

    @Override
    protected void spawnEnderParticles(SpellRecipe recipe, boolean blood) {
        Vec3 pos = this.position();

        for (int i = 0; i < 5; i++) {
            if (blood) {
                Vec3 velocity = new Vec3(MathUtils.RandomBetween(-0.05F, 0.05F), MathUtils.RandomBetween(0.15F, 0.25F), MathUtils.RandomBetween(-0.05F, 0.05F));
                this.level()
                    .addParticle(
                        recipe.colorParticle(
                            new MAParticleType(ParticleInit.DROPLET.get()).setColor(Affinity.BLOOD).setPhysics(true).setGravity(0.05F), this.getCaster()
                        ),
                        pos.x - 0.5 + Math.random(),
                        pos.y + Math.random() * 0.1,
                        pos.z - 0.5 + Math.random(),
                        velocity.x,
                        velocity.y,
                        velocity.z
                    );
            } else {
                this.level()
                    .addParticle(
                        recipe.colorParticle(new MAParticleType(ParticleInit.ENDER_VELOCITY.get()), this.getCaster()),
                        pos.x - 0.5 + Math.random(),
                        pos.y + Math.random() * 0.1,
                        pos.z - 0.5 + Math.random(),
                        0.0,
                        0.0,
                        0.0
                    );
            }
        }
    }

    @Override
    protected void spawnArcaneParticles(SpellRecipe recipe) {
        Vec3 pos = this.position();

        for (int i = 0; i < 2; i++) {
            this.level()
                .addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.ARCANE_MAGELIGHT.get()), this.getCaster()),
                    pos.x - 0.5 + Math.random(),
                    pos.y + Math.random() * 0.1,
                    pos.z - 0.5 + Math.random(),
                    0.0,
                    0.0,
                    0.0
                );
        }
    }
}
