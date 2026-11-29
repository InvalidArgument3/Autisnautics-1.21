package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.spells.ComponentApplicationResult;
import com.mna.api.spells.SpellPartTags;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.blocks.BlockInit;
import com.mna.blocks.ritual.ChalkRuneBlock;
import com.mna.blocks.sorcery.SpectralCraftingTableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ComponentSpectralLadder extends SpellEffect {
    public ComponentSpectralLadder(ResourceLocation guiIcon) {
        super(guiIcon);
    }

    @Override
    public int requiredXPForRote() {
        return 200;
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (target.isEntity()) {
            return ComponentApplicationResult.FAIL;
        }

        BlockPos targetBlock = target.isEntity() ? target.getEntity().blockPosition() : target.getBlock();
        Direction targetBlockFace = target.isEntity() ? Direction.UP : target.getBlockFace(this);
        ServerLevel world = context.getServerLevel();
        return ComponentApplicationResult.fromBoolean(
            this.tryPlaceBlock(source.getPlayer(), world, BlockInit.SPECTRAL_LADDER.get(), targetBlock, targetBlockFace, true, (pos, state) -> {
                BlockState against = world.getBlockState(pos);
                if (against.getBlock() == BlockInit.CHALK_RUNE.get() && (Boolean)against.getValue(ChalkRuneBlock.METAL) && source.isPlayerCaster()) {
                    state = (BlockState)state.setValue(SpectralCraftingTableBlock.PERMANENT, true);
                }

                return state;
            }).success
        );
    }

    @Override
    public void SpawnParticles(Level world, Vec3 impact_position, Vec3 normal, int age, LivingEntity caster, ISpellDefinition recipe) {
        if (age <= 1) {
            BlockPos imp = BlockPos.containing(impact_position);

            for (int i = 0; i < 50; i++) {
                world.addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.BLUE_SPARKLE_GRAVITY.get()), caster),
                    imp.getX() + 0.5,
                    imp.getY() + 0.5,
                    imp.getZ() + 0.5,
                    -0.25 + Math.random() * 0.5,
                    Math.random() * 0.25,
                    -0.25 + Math.random() * 0.5
                );
            }
        }
    }

    @Override
    public boolean targetsEntities() {
        return false;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.ARCANE;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.UTILITY;
    }

    @Override
    public float initialComplexity() {
        return 15.0F;
    }

    @Override
    public boolean canBeChanneled() {
        return false;
    }
}
