package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.spells.ComponentApplicationResult;
import com.mna.api.spells.SpellPartTags;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.factions.Factions;
import com.mna.tools.math.MathUtils;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import com.mna.port.ItemHelper;

public class ComponentBloom extends SpellEffect {
    public ComponentBloom(ResourceLocation guiIcon) {
        super(guiIcon);
        this.addReagent(new ItemStack(Items.BONE_MEAL), false, true, true, Factions.FEY);
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (target.isBlock()) {
            if (context.getLevel().getBlockState(target.getBlock()).isAir()) {
                return ComponentApplicationResult.FAIL;
            }

            ItemStack bmStack = new ItemStack(Items.BONE_MEAL);
            BoneMealItem.applyBonemeal(
                bmStack,
                context.getServerLevel(),
                target.getBlock(),
                source.isPlayerCaster() ? source.getPlayer() : FakePlayerFactory.getMinecraft(context.getServerLevel())
            );
            BoneMealItem.growWaterPlant(bmStack, context.getServerLevel(), target.getBlock(), target.getBlockFace(this));
            return ComponentApplicationResult.SUCCESS;
        } else {
            return ComponentApplicationResult.FAIL;
        }
    }

    @Override
    public SoundEvent SoundEffect() {
        return SFX.Spell.Impact.Single.WATER;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.WATER;
    }

    @Override
    public void SpawnParticles(Level world, Vec3 impact_position, Vec3 normal, int age, LivingEntity caster, ISpellDefinition recipe) {
        if (age <= 1) {
            BlockPos imp = BlockPos.containing(impact_position);

            for (int i = 0; i < 10; i++) {
                world.addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.EARTH.get()), caster),
                    imp.getX() + MathUtils.RandomBetween(-0.5, 0.5),
                    imp.getY(),
                    imp.getZ() + MathUtils.RandomBetween(-0.5, 0.5),
                    0.0,
                    MathUtils.RandomBetween(0.05, 0.15),
                    0.0
                );
            }
        }
    }

    @Override
    public boolean canBeChanneled() {
        return true;
    }

    @Override
    public boolean targetsEntities() {
        return false;
    }

    @Override
    public float initialComplexity() {
        return 50.0F;
    }

    @Override
    public int requiredXPForRote() {
        return 325;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.UTILITY;
    }

    @Override
    public List<Affinity> getValidTinkerAffinities() {
        return Arrays.asList(Affinity.WATER, Affinity.EARTH);
    }
}
