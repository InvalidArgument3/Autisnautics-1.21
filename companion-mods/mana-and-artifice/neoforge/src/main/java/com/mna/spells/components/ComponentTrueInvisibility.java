package com.mna.spells.components;

import com.mna.api.affinity.Affinity;
import com.mna.api.faction.IFaction;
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
import com.mna.effects.EffectInit;
import com.mna.factions.Factions;
import com.mna.network.ServerMessageDispatcher;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ComponentTrueInvisibility extends PotionEffectComponent {
    public static final String KEY_NBT_DISABLETIME = "ginvis_disabled_until";

    public ComponentTrueInvisibility(ResourceLocation guiIcon) {
        super(guiIcon, EffectInit.GREATER_INVISIBILITY, new AttributeValuePair(Attribute.DURATION, 120.0F, 30.0F, 600.0F, 30.0F, 4.0F));
    }

    @Override
    public ComponentApplicationResult ApplyEffect(
        SpellSource source, SpellTarget target, IModifiedSpellPart<SpellEffect> modificationData, SpellContext context
    ) {
        if (target.isEntity() && target.getEntity() instanceof Player player) {
            DisableForSeconds(player, 0);
        }

        return super.ApplyEffect(source, target, modificationData, context);
    }

    @Override
    public void SpawnParticles(Level world, Vec3 impact_position, Vec3 normal, int age, LivingEntity caster, ISpellDefinition recipe) {
        if (age <= 10) {
            float particle_spread = 1.0F;
            float v = 0.4F;
            int particleCount = 10;

            for (int i = 0; i < particleCount; i++) {
                Vec3 velocity = new Vec3(0.0, Math.random() * v, 0.0);
                world.addParticle(
                    recipe.colorParticle(new MAParticleType(ParticleInit.ARCANE.get()), caster),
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
    public int requiredXPForRote() {
        return 200;
    }

    @Override
    public Affinity getAffinity() {
        return Affinity.ARCANE;
    }

    @Override
    public float initialComplexity() {
        return 30.0F;
    }

    @Override
    public IFaction getFactionRequirement() {
        return Factions.FEY;
    }

    @Override
    public SpellPartTags getUseTag() {
        return SpellPartTags.FRIENDLY;
    }

    @Override
    public List<Affinity> getValidTinkerAffinities() {
        return Arrays.asList(Affinity.ARCANE, Affinity.ENDER, Affinity.WATER, Affinity.WIND, Affinity.ICE);
    }

    public static void DisableForSeconds(LivingEntity sourceLiving, int durationInSeconds) {
        if (sourceLiving != null) {
            if (sourceLiving.isCurrentlyGlowing()) {
                durationInSeconds *= 2;
            }

            long gameTime = sourceLiving.level().getGameTime();
            sourceLiving.getPersistentData().putLong("ginvis_disabled_until", gameTime + durationInSeconds * 20);
            if (sourceLiving instanceof ServerPlayer serverPlayer) {
                ServerMessageDispatcher.sendGreaterInvisibilityDisabled(serverPlayer, durationInSeconds);
            }
        }
    }

    public static boolean IsDisabledFor(LivingEntity sourceLiving) {
        return sourceLiving == null ? false : sourceLiving.getPersistentData().getLong("ginvis_disabled_until") > sourceLiving.level().getGameTime();
    }
}
