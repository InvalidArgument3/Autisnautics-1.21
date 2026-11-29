package com.mna.rituals.effects;

import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.rituals.IRitualContext;
import com.mna.api.sound.SFX;
import com.mna.blocks.BlockInit;
import com.mna.blocks.ritual.ChalkRuneBlock;
import com.mna.items.ItemInit;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class RitualEffectEndlessVoid extends RitualEffectCreateEssence {
    public RitualEffectEndlessVoid(ResourceLocation ritualName) {
        super(ritualName);
    }

    @Override
    public Component canRitualStart(IRitualContext context) {
        BlockState state = context.getLevel().getBlockState(context.getCenter());
        boolean semiActiveRitual = false;
        if (state.getBlock() == BlockInit.CHALK_RUNE.get()) {
            semiActiveRitual = (Boolean)state.getValue(ChalkRuneBlock.ACTIVATED);
        }

        for (int i = 0; i < context.getRecipe().getLowerBound(); i++) {
            for (int j = 0; j < context.getRecipe().getLowerBound(); j++) {
                int lightLevel = context.getLevel().getMaxLocalRawBrightness(context.getCenter().offset(-i, 0, j));
                if (semiActiveRitual) {
                    lightLevel -= 6;
                }

                if (lightLevel > 0) {
                    return Component.translatable("ritual.mna.endless_void.too_bright");
                }
            }
        }

        return null;
    }

    @Override
    public SoundEvent getLoopSound(IRitualContext context) {
        return SFX.Loops.ENDER;
    }

    @Override
    public boolean spawnRitualParticles(IRitualContext context) {
        Vec3 center = new Vec3(context.getCenter().getX() + 0.5, context.getCenter().getY() + 0.1, context.getCenter().getZ() + 0.5);
        double radius = context.getRecipe().getLowerBound();

        for (float i = 0.0F; i < 360.0F; i += 15.0F) {
            double angleR = Math.toRadians(i);
            double offsetX = Math.cos(angleR) * radius;
            double offsetZ = Math.sin(angleR) * radius;
            Vec3 start = center.add(offsetX, 0.0, offsetZ);
            context.getLevel()
                .addParticle(
                    new MAParticleType(ParticleInit.ENDER.get()),
                    start.x,
                    start.y,
                    start.z,
                    center.x,
                    center.y,
                    center.z
                );
        }

        return true;
    }

    @Override
    public ItemStack getOutputStack() {
        return new ItemStack(ItemInit.MOTE_ENDER.get());
    }
}
