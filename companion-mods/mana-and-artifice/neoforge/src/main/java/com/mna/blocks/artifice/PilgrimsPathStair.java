package com.mna.blocks.artifice;

import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.tools.math.MathUtils;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class PilgrimsPathStair extends StairBlock {
    public PilgrimsPathStair(Supplier<BlockState> state) {
        super(
            state.get(),
            Properties.of().jumpFactor(2.0F).speedFactor(1.25F).friction(0.45F).explosionResistance(3.0F).destroyTime(2.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)
        );
    }

    public boolean addLandingEffects(BlockState state1, ServerLevel level, BlockPos pos, BlockState state2, LivingEntity entity, int numberOfParticles) {
        level.sendParticles(
            new MAParticleType(ParticleInit.AIR_ORBIT.get()).setScale(0.1F).setColor(10, 10, 10),
            entity.position().x,
            entity.position().y,
            entity.position().z,
            numberOfParticles,
            0.0,
            0.0,
            0.0,
            0.15F
        );
        level.playSound(null, pos, SFX.Spell.Impact.AoE.WIND, SoundSource.BLOCKS, 0.25F, 1.0F);
        return true;
    }

    public boolean addRunningEffects(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide()) {
            for (int i = 0; i < 10; i++) {
                level.addParticle(
                    new MAParticleType(ParticleInit.BLUE_SPARKLE_VELOCITY.get()).setGravity(0.05F).setPhysics(true),
                    entity.position().x,
                    entity.position().y,
                    entity.position().z,
                    MathUtils.RandomBetween(-0.25, 0.25),
                    MathUtils.RandomBetween(0.1, 0.2),
                    MathUtils.RandomBetween(-0.25, 0.25)
                );
            }
        }

        return true;
    }

    public void fallOn(Level pLevel, BlockState pState, BlockPos pPos, Entity pEntity, float pFallDistance) {
    }
}
