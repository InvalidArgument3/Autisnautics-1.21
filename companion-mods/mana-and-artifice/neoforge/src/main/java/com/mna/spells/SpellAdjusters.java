package com.mna.spells;

import com.google.common.collect.UnmodifiableIterator;
import com.mna.api.affinity.Affinity;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.capabilities.resource.CastingResourceIDs;
import com.mna.api.spells.ICanContainSpell;
import com.mna.api.spells.adjusters.SpellAdjustingContext;
import com.mna.api.spells.adjusters.SpellCastStage;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.collections.Components;
import com.mna.api.spells.collections.Shapes;
import com.mna.api.tools.MATags;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.effects.EffectInit;
import com.mna.enchantments.base.ModifierEnchantment;
import com.mna.factions.Factions;
import com.mna.interop.CuriosInterop;
import com.mna.items.ItemInit;
import com.mna.items.base.IHellfireItem;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import com.mna.port.capabilities.Opt;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import top.theillusivec4.curios.api.SlotTypePreset;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;

public final class SpellAdjusters {
    private static final float AFFINITY_MANA_COST_FACTOR = 0.5F;

    public static final void modifyBasedOnAffinity(SpellAdjustingContext context) {
        if (context.caster != null) {
            Opt<IPlayerMagic> magicContainer = Opt.of(PlayerMagicProvider.get(context.caster));
            if (magicContainer.isPresent()) {
                IPlayerMagic magic = magicContainer.orElse(null);
                if (magic != null) {
                    float base_mana_cost = context.spell.getManaCost();
                    float modification_reduce = 0.0F;
                    float modification_increase = 0.0F;
                    HashMap<Affinity, Float> affList = context.spell.getAffinity();

                    for (Affinity affinity : affList.keySet()) {
                        Affinity mainAdjuster = affinity.getShiftAffinity();
                        Affinity oppositeAdjuster = affinity.getOpposite().getShiftAffinity();
                        modification_reduce += magic.getAffinityDepth(mainAdjuster) * 0.5F / 100.0F * affList.get(affinity);
                        modification_increase += magic.getAffinityDepth(oppositeAdjuster) * 0.5F / 100.0F * affList.get(affinity);
                    }

                    context.spell.setManaCost(base_mana_cost - base_mana_cost * modification_reduce + base_mana_cost * modification_increase);
                }
            }
        }
    }

    public static final void modifyChanneled(SpellAdjustingContext context) {
        if (context.spell.isChanneled()) {
            float manaCostPerTick = context.spell.getManaCost() / 20.0F;
            context.spell.setManaCost(manaCostPerTick * 0.5F);
        }
    }

    public static final void modifySigils(SpellAdjustingContext context) {
        if (context.spell.getShape() != null && context.spell.getShape().getPart() != null && context.spell.getShape().getPart() == Shapes.RUNE) {
            context.spell.setManaCost(context.spell.getManaCost() / 2.0F);
        }
    }

    public static final boolean checkHellfireStaff(SpellAdjustingContext context) {
        return context.stack.getItem() instanceof IHellfireItem;
    }

    public static final void modifyHellfireStaff(SpellAdjustingContext context) {
        if (context.caster != null) {
            if (context.spell.getAffinity().containsKey(Affinity.FIRE)) {
                context.spell.iterateComponents(c -> {
                    if (c.getPart().getAffinity() == Affinity.FIRE) {
                        UnmodifiableIterator var1 = c.getContainedAttributes().iterator();

                        while (var1.hasNext()) {
                            Attribute attr = (Attribute)var1.next();
                            if (c.getPart().isHellfireBoosted(attr)) {
                                c.setValue(attr, c.getValue(attr) * 2.0F);
                            }
                        }
                    }
                });
                context.spell.setOverrideAffinity(Affinity.HELLFIRE);
                context.spell.setManaCost(context.spell.getManaCost() * 3.0F);
            }
        }
    }

    public static final boolean checkArcaneCrown(SpellAdjustingContext context) {
        return context.caster != null && context.caster instanceof Player
            ? ((ItemStack)((Player)context.caster).getInventory().armor.get(EquipmentSlot.HEAD.getIndex())).getItem() == ItemInit.ARCANE_CROWN.get()
                || CuriosInterop.IsItemInCurioSlot(ItemInit.ARCANE_CROWN.get(), context.caster, SlotTypePreset.HEAD)
            : false;
    }

    public static final void modifyArcaneCrown(SpellAdjustingContext context) {
        if (context.caster != null) {
            context.spell.setManaCost(context.spell.getManaCost() * 0.85F);
        }
    }

    public static final void modifyBreakRings(SpellAdjustingContext context) {
        if (context.caster != null) {
            context.spell
                .getComponents()
                .stream()
                .filter(c -> c.getPart() == Components.BREAK || c.getPart() == Components.EXCHANGE)
                .findFirst()
                .ifPresent(c -> {
                    int magnitudeIncrease = 0;
                    if (Curios.findFirstCurio(context.caster, ItemInit.BREAK_RING_GREATER.get()).isPresent()) {
                        magnitudeIncrease = 2;
                    } else if (Curios.findFirstCurio(context.caster, ItemInit.BREAK_RING_LESSER.get()).isPresent()) {
                        magnitudeIncrease = 1;
                    }

                    for (int i = 0; i < magnitudeIncrease; i++) {
                        c.stepUpIgnoreMax(Attribute.MAGNITUDE);
                    }
                });
        }
    }

    public static final boolean checkRingOfTheSkies(SpellAdjustingContext context) {
        if (context.caster == null) {
            return false;
        } else {
            return context.stage != SpellCastStage.CASTING && context.stage != SpellCastStage.SPELL_TOOLTIP
                ? false
                : CuriosInterop.IsItemInCurioSlot(ItemInit.AIR_CAST_RING.get(), context.caster, SlotTypePreset.RING);
        }
    }

    public static final void modifyAirCastRing(SpellAdjustingContext context) {
        if (context.caster != null) {
            context.spell.getComponents().stream().filter(c -> c.getPart() == Components.FLING).findFirst().ifPresent(c -> c.stepUpIgnoreMax(Attribute.SPEED));
        }
    }

    public static final void modifyBattlemageAmulet(SpellAdjustingContext context) {
        if (context.caster != null) {
            if (Curios.findFirstCurio(context.caster, ItemInit.BATTLEMAGE_AMULET.get()).isPresent()) {
                ItemStack mainHand = context.caster.getMainHandItem();
                ItemStack offHand = context.caster.getOffhandItem();
                boolean mainHandIsSword = MATags.isItemIn(mainHand.getItem(), MATags.Items.BATTLEMAGE_AMULET_SWORDS);
                boolean offhandIsSword = MATags.isItemIn(offHand.getItem(), MATags.Items.BATTLEMAGE_AMULET_SWORDS);
                if (mainHandIsSword && (context.curioCast || offHand.getItem() instanceof ICanContainSpell)
                    || offhandIsSword && mainHand.getItem() instanceof ICanContainSpell) {
                    context.spell.getComponents().forEach(c -> c.setMultiplier(Attribute.DAMAGE, c.getMultiplier(Attribute.DAMAGE) + 0.3F));
                }
            }
        }
    }

    public static final boolean checkEldrinBracelet(SpellAdjustingContext context) {
        if (context.caster == null || !(context.caster instanceof Player)) {
            return false;
        }

        if (context.stage != SpellCastStage.SPELL_TOOLTIP && context.stage != SpellCastStage.CALCULATING_MANA_COST) {
            if (context.stage == SpellCastStage.CASTING && ItemInit.ELDRIN_BRACELET.get().isEquippedAndHasMana(context.caster, 1.0F, true)) {
                ItemInit.ELDRIN_BRACELET.get().usedByPlayer((Player)context.caster);
                return true;
            } else {
                return false;
            }
        } else {
            return ItemInit.ELDRIN_BRACELET.get().isEquippedAndHasMana(context.caster, 1.0F, false);
        }
    }

    public static final void modifyEldrinBracelet(SpellAdjustingContext context) {
        if (context.caster != null) {
            Opt.of(WorldMagicProvider.get(context.caster.level())).ifPresent(m -> {
                BlockPos casterPos = new BlockPos(context.caster.blockPosition().getX(), 0, context.caster.blockPosition().getZ());
                m.getWellspringRegistry().getNearbyNodes(casterPos, 0, 10).forEach((pos, node) -> {
                    double dist = casterPos.distSqr(pos);
                    float pctReduction = (float)(0.5 * ((100.0 - dist) / 100.0));
                    context.spell.setManaCost(context.spell.getManaCost() - context.spell.getManaCost() * pctReduction);
                });
            });
        }
    }

    public static final boolean checkCircleOfPower(SpellAdjustingContext context) {
        if (context.caster == null) {
            return false;
        } else {
            return context.stage != SpellCastStage.CASTING && context.stage != SpellCastStage.SPELL_TOOLTIP
                ? false
                : context.caster.hasEffect(Effects.holder(EffectInit.CIRCLE_OF_POWER.get()));
        }
    }

    public static final void modifyCircleOfPower(SpellAdjustingContext context) {
        if (context.caster != null) {
            float originalMana = context.spell.getManaCost();
            int amp = context.caster.getEffect(Effects.holder(EffectInit.CIRCLE_OF_POWER.get())).getAmplifier() + 1;
            context.spell.iterateComponents(c -> c.getContainedAttributes().forEach(attr -> {
                if (attr == Attribute.SPEED) {
                    c.setValue(attr, c.getValue(attr) + amp);
                }

                if (attr == Attribute.DAMAGE) {
                    c.setMultiplier(attr, c.getMultiplier(attr) + 0.25F * amp);
                }

                if (attr == Attribute.DURATION) {
                    c.setMultiplier(attr, c.getMultiplier(attr) + 2 * amp);
                }
            }));
            context.spell.setManaCost(originalMana);
        }
    }

    public static final void modifyAmplifyMagic(SpellAdjustingContext context) {
        if (context.caster != null) {
            if (context.caster.hasEffect(Effects.holder(EffectInit.AMPLIFY_MAGIC.get()))) {
                int amplifier = context.caster.getEffect(Effects.holder(EffectInit.AMPLIFY_MAGIC.get())).getAmplifier();
                context.spell.setManaCost(context.spell.getManaCost() * (1.0F - 0.05F * amplifier));
            }

            if (context.caster.hasEffect(Effects.holder(EffectInit.DAMPEN_MAGIC.get()))) {
                int amplifier = context.caster.getEffect(Effects.holder(EffectInit.DAMPEN_MAGIC.get())).getAmplifier();
                context.spell.setManaCost(context.spell.getManaCost() * (1.0F + 0.05F * amplifier));
            }
        }
    }

    public static final void modifyEfficiencyEnchant(SpellAdjustingContext context) {
        if (context.caster != null) {
            int level = context.stack.getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.EFFICIENCY));
            if (level != 0) {
                context.spell.setManaCost(context.spell.getManaCost() * (1.0F - 0.05F * level));
            }
        }
    }

    public static final void modifyStepEnchantments(SpellAdjustingContext context) {
        if (context.spell.isValid()) {
            ItemStack spellStack = context.stack;
            var enchantments = spellStack.getTagEnchantments();

            for (var e : enchantments.entrySet()) {
                ModifierEnchantment me = null;
                if (e.getKey().is(com.mna.enchantments.framework.EnchantmentInit.DURATION_MOD.getKey())) me = com.mna.enchantments.framework.EnchantmentInit.DURATION_MOD.get();
                else if (e.getKey().is(com.mna.enchantments.framework.EnchantmentInit.RANGE_MOD.getKey())) me = com.mna.enchantments.framework.EnchantmentInit.RANGE_MOD.get();
                else if (e.getKey().is(com.mna.enchantments.framework.EnchantmentInit.SPEED_MOD.getKey())) me = com.mna.enchantments.framework.EnchantmentInit.SPEED_MOD.get();
                if (me != null) {
                    int steps = me.bonusStepsPerLevel * e.getIntValue();
                    if (context.spell.getShape().getContainedAttributes().contains(me.boost)) {
                        for (int i = 0; i < steps; i++) {
                            context.spell.getShape().stepUpIgnoreMax(me.boost);
                        }
                    }

                    final var lambdaEnchant = me;
                    final int lambdaSteps = steps;
                    context.spell.iterateComponents(c -> {
                        if (c.getContainedAttributes().contains(lambdaEnchant.boost)) {
                            for (int ix = 0; ix < lambdaSteps; ix++) {
                                c.stepUpIgnoreMax(lambdaEnchant.boost);
                            }
                        }
                    });
                }
            }
        }
    }

    public static final boolean checkSummerFire(SpellAdjustingContext context) {
        if (context.caster instanceof Player && (context.stage == SpellCastStage.CASTING || context.stage == SpellCastStage.SPELL_TOOLTIP)) {
            Player player = (Player)context.caster;
            IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(player)).orElse(null);
            if (progression != null && progression.getAlliedFaction() == Factions.FEY) {
                IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(player)).orElse(null);
                return magic != null && magic.getCastingResource().getRegistryName() == CastingResourceIDs.SUMMER_FIRE;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static final boolean checkWinterIce(SpellAdjustingContext context) {
        if (context.caster instanceof Player && (context.stage == SpellCastStage.CASTING || context.stage == SpellCastStage.SPELL_TOOLTIP)) {
            Player player = (Player)context.caster;
            IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(player)).orElse(null);
            if (progression != null && progression.getAlliedFaction() == Factions.FEY) {
                IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(player)).orElse(null);
                return magic != null && magic.getCastingResource().getRegistryName() == CastingResourceIDs.WINTER_ICE;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static final void modifySummerFire(SpellAdjustingContext context) {
        if (context.spell.isValid()) {
            long time = context.caster.level().getDayTime() % 24000L;
            boolean isDay = time <= 13000L;
            if (isDay) {
                multiplyAttributes(context, 1.25F, Attribute.DURATION, Attribute.DAMAGE);
                multiplyAttributes(context, 1.5F, Attribute.SPEED);
            } else {
                stepDownAttributes(context, 2, Attribute.DURATION, Attribute.SPEED);
                stepDownAttributes(context, 5, Attribute.DAMAGE);
            }
        }
    }

    public static final void modifyWinterIce(SpellAdjustingContext context) {
        if (context.spell.isValid()) {
            long time = context.caster.level().getDayTime() % 24000L;
            boolean isNight = time >= 13000L;
            if (isNight) {
                multiplyAttributes(context, 1.25F, Attribute.DURATION, Attribute.DAMAGE);
                multiplyAttributes(context, 1.5F, Attribute.SPEED);
            } else {
                stepDownAttributes(context, 2, Attribute.DURATION, Attribute.SPEED);
                stepDownAttributes(context, 5, Attribute.DAMAGE);
            }
        }
    }

    private static final void multiplyAttributes(SpellAdjustingContext context, float multiplier, Attribute... attributes) {
        for (Attribute attr : attributes) {
            context.spell.getShape().setMultiplier(attr, context.spell.getShape().getMultiplier(attr) + multiplier);
            context.spell.iterateComponents(c -> c.setMultiplier(attr, c.getMultiplier(attr) + multiplier));
        }
    }

    private static final void stepDownAttributes(SpellAdjustingContext context, int steps, Attribute... attributes) {
        for (Attribute attr : attributes) {
            for (int i = 0; i < steps; i++) {
                context.spell.getShape().stepDown(attr, 0.0F);
            }

            context.spell.iterateComponents(c -> {
                for (int ix = 0; ix < steps; ix++) {
                    c.stepDown(attr, 0.0F);
                }
            });
        }
    }
}
