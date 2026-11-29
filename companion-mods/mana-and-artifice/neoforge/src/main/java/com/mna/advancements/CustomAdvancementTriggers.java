package com.mna.advancements;

import com.mna.advancements.triggers.AffinityTinkerTrigger;
import com.mna.advancements.triggers.ArcaneFurnaceSmeltTrigger;
import com.mna.advancements.triggers.BeOurGuestTrigger;
import com.mna.advancements.triggers.CaptureWellspringTrigger;
import com.mna.advancements.triggers.CastCantripTrigger;
import com.mna.advancements.triggers.CastSpellTrigger;
import com.mna.advancements.triggers.CompleteMultiblockTrigger;
import com.mna.advancements.triggers.CraftSpellTrigger;
import com.mna.advancements.triggers.DefeatBossTrigger;
import com.mna.advancements.triggers.DisenchantTrigger;
import com.mna.advancements.triggers.DrawManaweavingPatternTrigger;
import com.mna.advancements.triggers.EldrinAltarCraftTrigger;
import com.mna.advancements.triggers.FactionJoinTrigger;
import com.mna.advancements.triggers.LightEldrinFumeTrigger;
import com.mna.advancements.triggers.MagicLevelTrigger;
import com.mna.advancements.triggers.ManaweaveAltarCraftTrigger;
import com.mna.advancements.triggers.NotSoEasyTrigger;
import com.mna.advancements.triggers.OpenManaweaveCacheTrigger;
import com.mna.advancements.triggers.PerformRitualTrigger;
import com.mna.advancements.triggers.RunescribingTableCraftTrigger;
import com.mna.advancements.triggers.RunicAnvilCraftTrigger;
import com.mna.advancements.triggers.SetBonusTrigger;
import com.mna.advancements.triggers.ShamanTrigger;
import com.mna.advancements.triggers.StudyDeskRoteTrigger;
import com.mna.advancements.triggers.SummonConstructTrigger;
import com.mna.advancements.triggers.ThrownRunescribingPatternTrigger;
import com.mna.advancements.triggers.TierTrigger;
import com.mna.advancements.triggers.TranscribeSpellTrigger;
import com.mna.advancements.triggers.UseCharmTrigger;
import net.minecraft.advancements.CriteriaTriggers;

public class CustomAdvancementTriggers {
    /** 1.21.1 requires criterion triggers to be registry entries, not SetupEvent side effects. */
    public static final com.mna.port.DeferredRegister<net.minecraft.advancements.CriterionTrigger<?>> TRIGGERS =
            com.mna.port.DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.TRIGGER_TYPES, "mna");

    public static final ThrownRunescribingPatternTrigger THROWN_RUNESCRIBE_PATTERN = new ThrownRunescribingPatternTrigger();
    public static final UseCharmTrigger USE_CHARM = new UseCharmTrigger();
    public static final SummonConstructTrigger SUMMON_CONSTRUCT = new SummonConstructTrigger();
    public static final ShamanTrigger SHAMAN = new ShamanTrigger();
    public static final NotSoEasyTrigger NOT_SO_EASY = new NotSoEasyTrigger();
    public static final BeOurGuestTrigger BE_OUR_GUEST = new BeOurGuestTrigger();
    public static final MagicLevelTrigger MAGIC_LEVEL = new MagicLevelTrigger();
    public static final DrawManaweavingPatternTrigger DRAW_MANAWEAVE = new DrawManaweavingPatternTrigger();
    public static final PerformRitualTrigger PERFORM_RITUAL = new PerformRitualTrigger();
    public static final ManaweaveAltarCraftTrigger MANAWEAVE_CRAFT = new ManaweaveAltarCraftTrigger();
    public static final RunescribingTableCraftTrigger RUNESCRIBE = new RunescribingTableCraftTrigger();
    public static final RunicAnvilCraftTrigger RUNIC_ANVIL_CRAFT = new RunicAnvilCraftTrigger();
    public static final ArcaneFurnaceSmeltTrigger ARCANE_FURNACE_SMELT = new ArcaneFurnaceSmeltTrigger();
    public static final EldrinAltarCraftTrigger ELDRIN_ALTAR_CRAFT = new EldrinAltarCraftTrigger();
    public static final CastCantripTrigger CANTRIP_CAST = new CastCantripTrigger();
    public static final CraftSpellTrigger CRAFT_SPELL = new CraftSpellTrigger();
    public static final CastSpellTrigger CAST_SPELL = new CastSpellTrigger();
    public static final TierTrigger TIER_CHANGE = new TierTrigger();
    public static final FactionJoinTrigger FACTION_JOIN = new FactionJoinTrigger();
    public static final SetBonusTrigger SET_BONUS = new SetBonusTrigger();
    public static final AffinityTinkerTrigger AFFINITY_TINKER = new AffinityTinkerTrigger();
    public static final LightEldrinFumeTrigger LIGHT_FUME = new LightEldrinFumeTrigger();
    public static final OpenManaweaveCacheTrigger OPEN_CACHE = new OpenManaweaveCacheTrigger();
    public static final CompleteMultiblockTrigger COMPLETE_MULTIBLOCK = new CompleteMultiblockTrigger();
    public static final DisenchantTrigger DISENCHANT = new DisenchantTrigger();
    public static final StudyDeskRoteTrigger STUDY_DESK_ROTE = new StudyDeskRoteTrigger();
    public static final DefeatBossTrigger DEFEAT_BOSS = new DefeatBossTrigger();
    public static final CaptureWellspringTrigger CAPTURE_WELLSPRING = new CaptureWellspringTrigger();
    public static final TranscribeSpellTrigger TRANSCRIBE_SPELL = new TranscribeSpellTrigger();

    public static void registerTriggers() {
        TRIGGERS.register("affinity_tinker", () -> AFFINITY_TINKER);
        TRIGGERS.register("arcane_furnace_smelt", () -> ARCANE_FURNACE_SMELT);
        TRIGGERS.register("be_our_guest", () -> BE_OUR_GUEST);
        TRIGGERS.register("cantrip_cast", () -> CANTRIP_CAST);
        TRIGGERS.register("capture_wellspring", () -> CAPTURE_WELLSPRING);
        TRIGGERS.register("cast_spell", () -> CAST_SPELL);
        TRIGGERS.register("complete_multiblock", () -> COMPLETE_MULTIBLOCK);
        TRIGGERS.register("craft_spell", () -> CRAFT_SPELL);
        TRIGGERS.register("defeat_boss", () -> DEFEAT_BOSS);
        TRIGGERS.register("disenchant", () -> DISENCHANT);
        TRIGGERS.register("draw_manaweave", () -> DRAW_MANAWEAVE);
        TRIGGERS.register("eldrin_altar_craft", () -> ELDRIN_ALTAR_CRAFT);
        TRIGGERS.register("faction_join", () -> FACTION_JOIN);
        TRIGGERS.register("light_fume", () -> LIGHT_FUME);
        TRIGGERS.register("magic_level", () -> MAGIC_LEVEL);
        TRIGGERS.register("manaweave_craft", () -> MANAWEAVE_CRAFT);
        TRIGGERS.register("not_so_easy", () -> NOT_SO_EASY);
        TRIGGERS.register("open_cache", () -> OPEN_CACHE);
        TRIGGERS.register("perform_ritual", () -> PERFORM_RITUAL);
        TRIGGERS.register("runescribe", () -> RUNESCRIBE);
        TRIGGERS.register("runic_anvil_craft", () -> RUNIC_ANVIL_CRAFT);
        TRIGGERS.register("set_bonus", () -> SET_BONUS);
        TRIGGERS.register("shaman", () -> SHAMAN);
        TRIGGERS.register("study_desk_rote", () -> STUDY_DESK_ROTE);
        TRIGGERS.register("summon_construct", () -> SUMMON_CONSTRUCT);
        TRIGGERS.register("thrown_runescribe_pattern", () -> THROWN_RUNESCRIBE_PATTERN);
        TRIGGERS.register("tier_change", () -> TIER_CHANGE);
        TRIGGERS.register("transcribe_spell", () -> TRANSCRIBE_SPELL);
        TRIGGERS.register("use_charm", () -> USE_CHARM);
    }
}
