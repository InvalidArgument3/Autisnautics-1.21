package com.mna.api.sound;

import com.mna.api.affinity.Affinity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.Effects;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public final class SFX {
    @SubscribeEvent
    public static void onRegisterSounds(RegisterEvent event) {
        event.register(net.minecraft.core.registries.Registries.SOUND_EVENT, helper -> {
            registerSound(helper, "buff_arcane");
            registerSound(helper, "buff_earth");
            registerSound(helper, "buff_ender");
            registerSound(helper, "buff_fire");
            registerSound(helper, "buff_ice");
            registerSound(helper, "buff_water");
            registerSound(helper, "buff_wind");
            registerSound(helper, "buff_blood");
            registerSound(helper, "impact_arcane");
            registerSound(helper, "impact_earth");
            registerSound(helper, "impact_ender");
            registerSound(helper, "impact_fire");
            registerSound(helper, "impact_ice");
            registerSound(helper, "impact_water");
            registerSound(helper, "impact_wind");
            registerSound(helper, "impact_lightning");
            registerSound(helper, "impact_blood");
            registerSound(helper, "impact_curse_of_agony");
            registerSound(helper, "impact_soul_trap");
            registerSound(helper, "impact_arcane_aoe");
            registerSound(helper, "impact_earth_aoe");
            registerSound(helper, "impact_fire_aoe");
            registerSound(helper, "impact_wind_aoe");
            registerSound(helper, "impact_lightning_aoe");
            registerSound(helper, "impact_blood_aoe");
            registerSound(helper, "cast_arcane");
            registerSound(helper, "cast_brian");
            registerSound(helper, "cast_brian_2");
            registerSound(helper, "cast_earth");
            registerSound(helper, "cast_ender");
            registerSound(helper, "cast_fire");
            registerSound(helper, "cast_ice");
            registerSound(helper, "cast_lightning");
            registerSound(helper, "cast_water");
            registerSound(helper, "cast_wind");
            registerSound(helper, "cast_kablam");
            registerSound(helper, "cast_blood");
            registerSound(helper, "event_ritual_started");
            registerSound(helper, "event_ritual_point_appear");
            registerSound(helper, "event_eldrin_altar_item_inhale");
            registerSound(helper, "event_eldrin_altar_complete");
            registerSound(helper, "loop_air");
            registerSound(helper, "loop_arcane");
            registerSound(helper, "loop_earth");
            registerSound(helper, "loop_earth_rumble");
            registerSound(helper, "loop_ender");
            registerSound(helper, "loop_fire");
            registerSound(helper, "loop_water");
            registerSound(helper, "loop_ice");
            registerSound(helper, "loop_lightning");
            registerSound(helper, "loop_blood");
            registerSound(helper, "loop_manaweaving");
            registerSound(helper, "loop_demon_summon");
            registerSound(helper, "loop_eldrin_altar");
            registerSound(helper, "loop_shadow_copy");
            registerSound(helper, "loop_altar_of_arcana");
            registerSound(helper, "gui_page_flip");
            registerSound(helper, "gui_chisel");
            registerSound(helper, "gui_pencil_write");
            registerSound(helper, "gui_charcoal_scribble");
            registerSound(helper, "gui_book_open");
            registerSound(helper, "gui_book_close");
            registerSound(helper, "gui_pack_open");
            registerSound(helper, "gui_pack_close");
            registerSound(helper, "event_arcane_sentry_charge");
            registerSound(helper, "event_manaweave_craft");
            registerSound(helper, "event_manaweave_cache_open");
            registerSound(helper, "event_gantry_summon");
            registerSound(helper, "event_saw_cut");
            registerSound(helper, "event_magic_unlocked");
            registerSound(helper, "event_magic_level_up");
            registerSound(helper, "event_spell_created");
            registerSound(helper, "event_manaweave_pattern_match");
            registerSound(helper, "event_wtfboom");
            registerSound(helper, "event_flap");
            registerSound(helper, "event_demon_summon_end");
            registerSound(helper, "event_demon_summon_channel");
            registerSound(helper, "event_faerie_blow_kiss");
            registerSound(helper, "event_faerie_summon");
            registerSound(helper, "event_faerie_giggle");
            registerSound(helper, "event_faerie_leave");
            registerSound(helper, "event_faerie_imbue");
            registerSound(helper, "event_ancient_summon");
            registerSound(helper, "event_ancient_imbue");
            registerSound(helper, "event_ancient_imbue_1");
            registerSound(helper, "event_ancient_imbue_2");
            registerSound(helper, "event_ancient_imbue_3");
            registerSound(helper, "event_cold_dark");
            registerSound(helper, "event_iron_bell");
            registerSound(helper, "event_meteor_jump");
            registerSound(helper, "event_demon_armor_sprint_start");
            registerSound(helper, "event_altar_of_arcana_start");
            registerSound(helper, "event_altar_of_arcana_complete");
            registerSound(helper, "event_faction_raid_demons");
            registerSound(helper, "event_faction_raid_fey");
            registerSound(helper, "event_faction_raid_council");
            registerSound(helper, "event_summon_ally_demons");
            registerSound(helper, "event_summon_ally_council");
            registerSound(helper, "event_summon_ally_fey");
            registerSound(helper, "event_summon_ally_undead");
            registerSound(helper, "entity_generic_woosh");
            registerSound(helper, "entity_construct_horn");
            registerSound(helper, "entity_construct_taunt");
            registerSound(helper, "entity_construct_spray_generic");
            registerSound(helper, "entity_construct_spray_fire");
            registerSound(helper, "entity_imp_attack");
            registerSound(helper, "entity_imp_death");
            registerSound(helper, "entity_imp_idle");
            registerSound(helper, "entity_imp_leap");
            registerSound(helper, "entity_lantern_wraith_death");
            registerSound(helper, "entity_lantern_wraith_hurt");
            registerSound(helper, "entity_lantern_wraith_idle");
            registerSound(helper, "entity_pixie_attack");
            registerSound(helper, "entity_pixie_death");
            registerSound(helper, "entity_pixie_hurt");
            registerSound(helper, "entity_spellbreaker_rally");
            registerSound(helper, "entity_spellbreaker_shield_bash");
            registerSound(helper, "entity_broker_deal");
            registerSound(helper, "entity_spectral_horse_summon");
            registerSound(helper, "entity_skeleton_assassin_shuriken_throw");
            registerSound(helper, "entity_skeleton_assassin_shuriken_impact");
            registerSound(helper, "entity_skeleton_assassin_bolo_throw");
            registerSound(helper, "entity_skeleton_assassin_bolo_impact");
            registerSound(helper, "entity_skeleton_assassin_smoke_bomb");
            registerSound(helper, "entity_hulking_zombie_attack");
            registerSound(helper, "entity_hulking_zombie_death");
            registerSound(helper, "entity_hulking_zombie_idle");
            registerSound(helper, "entity_hulking_zombie_hurt");
            registerSound(helper, "entity_hulking_zombie_leap");
            registerSound(helper, "entity_hulking_zombie_roar");
            registerSound(helper, "entity_pumpkin_king_attack");
            registerSound(helper, "entity_pumpkin_king_death");
            registerSound(helper, "entity_pumpkin_king_idle");
            registerSound(helper, "entity_pumpkin_king_hit");
            registerSound(helper, "entity_pumpkin_king_entangle");
            registerSound(helper, "entity_pumpkin_king_incinerate");
            registerSound(helper, "entity_pumpkin_king_spawn");
            registerSound(helper, "entity_odin_bifrost");
            registerSound(helper, "entity_odin_attack");
            registerSound(helper, "entity_odin_draw");
            registerSound(helper, "entity_odin_enrage");
            registerSound(helper, "entity_odin_hurt");
            registerSound(helper, "entity_demonlord_attack");
            registerSound(helper, "entity_demonlord_hit");
            registerSound(helper, "entity_demonlord_idle");
            registerSound(helper, "entity_demonlord_drawswords");
            registerSound(helper, "entity_demonlord_summonstaff");
            registerSound(helper, "entity_demonlord_scream");
            registerSound(helper, "entity_demonlord_leap");
            registerSound(helper, "entity_demonlord_death");
            registerSound(helper, "entity_lich_attack");
            registerSound(helper, "entity_lich_hit");
            registerSound(helper, "entity_lich_idle");
            registerSound(helper, "entity_lich_breathattack");
            registerSound(helper, "entity_lich_cast");
            registerSound(helper, "entity_lich_death");
            registerSound(helper, "entity_lich_summon");
            registerSound(helper, "entity_lich_pwdeath");
            registerSound(helper, "entity_oink");
            registerSound(helper, "entity_aranai");
            registerSound(helper, "entity_wandering_wizard_death");
            registerSound(helper, "entity_wandering_wizard_hit");
            registerSound(helper, "entity_wandering_wizard_idle");
            registerSound(helper, "entity_wandering_wizard_no");
            registerSound(helper, "entity_wandering_wizard_yes");
            registerSound(helper, "entity_bloodgolem_idle");
            registerSound(helper, "entity_bloodgolem_hit");
            registerSound(helper, "entity_bloodgolem_death");
            registerSound(helper, "entity_bloodgolem_summon");
            registerSound(helper, "entity_bloodtendril_idle");
            registerSound(helper, "entity_bloodtendril_death");
            registerSound(helper, "entity_chatterer_clack");
            registerSound(helper, "entity_warden_escape");
            registerSound(helper, "block_fume_bellows");
        });
    }

    private static void registerSound(RegisterHelper<SoundEvent> registry, String name) {
        registry.register(ResourceLocation.fromNamespaceAndPath("mna", name), SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("mna", name)));
    }

    public static final class Block {
        public static final SoundEvent FUME_BELLOWS = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "block_fume_bellows"));
    }

    public static final class Entity {
        public static final class Aranai {
            public static final SoundEvent GRUMBLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_aranai"));
        }

        public static final class BloodGolem {
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_bloodgolem_idle"));
            public static final SoundEvent HIT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_bloodgolem_hit"));
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_bloodgolem_death"));
            public static final SoundEvent SUMMON = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_bloodgolem_summon"));
        }

        public static final class BloodTendril {
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_bloodtendril_idle"));
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_bloodtendril_death"));
        }

        public static final class Broker {
            public static final SoundEvent DEAL = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_broker_deal"));
        }

        public static final class Chatterer {
            public static final SoundEvent CLACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_chatterer_clack"));
        }

        public static final class Construct {
            public static final SoundEvent HORN = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_construct_horn"));
            public static final SoundEvent TAUNT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_construct_taunt"));
            public static final SoundEvent SPRAY_GENERIC = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_construct_spray_generic"));
            public static final SoundEvent SPRAY_FIRE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_construct_spray_fire"));
        }

        public static final class DemonLord {
            public static final SoundEvent ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_attack"));
            public static final SoundEvent HIT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_hit"));
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_idle"));
            public static final SoundEvent DRAW_SWORDS = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_drawswords"));
            public static final SoundEvent SUMMON_STAFF = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_summonstaff"));
            public static final SoundEvent SCREAM = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_scream"));
            public static final SoundEvent LEAP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_leap"));
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_demonlord_death"));
        }

        public static final class Generic {
            public static final SoundEvent WOOSH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_generic_woosh"));
        }

        public static final class HulkingZombie {
            public static final SoundEvent ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_hulking_zombie_attack"));
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_hulking_zombie_death"));
            public static final SoundEvent HURT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_hulking_zombie_hurt"));
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_hulking_zombie_idle"));
            public static final SoundEvent LEAP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_hulking_zombie_leap"));
            public static final SoundEvent ROAR = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_hulking_zombie_roar"));
        }

        public static final class Imp {
            public static final SoundEvent ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_imp_attack"));
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_imp_death"));
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_imp_idle"));
            public static final SoundEvent LEAP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_imp_leap"));
        }

        public static final class LanternWraith {
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lantern_wraith_death"));
            public static final SoundEvent HURT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lantern_wraith_hurt"));
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lantern_wraith_idle"));
        }

        public static final class Odin {
            public static final SoundEvent BIFROST = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_odin_bifrost"));
            public static final SoundEvent ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_odin_attack"));
            public static final SoundEvent DRAW = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_odin_draw"));
            public static final SoundEvent ENRAGE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_odin_enrage"));
            public static final SoundEvent HIT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_odin_hurt"));
        }

        public static final class Oink {
            public static final SoundEvent OINK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_oink"));
        }

        public static final class Pixie {
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pixie_death"));
            public static final SoundEvent HURT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pixie_hurt"));
            public static final SoundEvent ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pixie_attack"));
        }

        public static final class PumpkinKing {
            public static final SoundEvent ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pumpkin_king_attack"));
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pumpkin_king_death"));
            public static final SoundEvent HURT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pumpkin_king_hit"));
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pumpkin_king_idle"));
            public static final SoundEvent ENTANGLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pumpkin_king_entangle"));
            public static final SoundEvent INCINERATE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pumpkin_king_incinerate"));
            public static final SoundEvent SPAWN = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_pumpkin_king_spawn"));
        }

        public static final class SkeletonAssassin {
            public static final SoundEvent SHURIKEN_THROW = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_skeleton_assassin_shuriken_throw"));
            public static final SoundEvent SHURIKEN_IMPACT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_skeleton_assassin_shuriken_impact"));
            public static final SoundEvent BOLO_THROW = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_skeleton_assassin_bolo_throw"));
            public static final SoundEvent BOLO_IMPACT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_skeleton_assassin_bolo_impact"));
            public static final SoundEvent SMOKE_BOMB = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_skeleton_assassin_smoke_bomb"));
        }

        public static final class SpectralHorse {
            public static final SoundEvent SUMMON = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_spectral_horse_summon"));
        }

        public static final class Spellbreaker {
            public static final SoundEvent RALLY = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_spellbreaker_rally"));
            public static final SoundEvent SHIELD_BASH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_spellbreaker_shield_bash"));
        }

        public static final class WanderingWizard {
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_wandering_wizard_death"));
            public static final SoundEvent HIT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_wandering_wizard_hit"));
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_wandering_wizard_idle"));
            public static final SoundEvent NO = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_wandering_wizard_no"));
            public static final SoundEvent YES = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_wandering_wizard_yes"));
        }

        public static final class Warden {
            public static final SoundEvent ESCAPE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_warden_escape"));
        }

        public static final class WitherLich {
            public static final SoundEvent ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_attack"));
            public static final SoundEvent HIT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_hit"));
            public static final SoundEvent IDLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_idle"));
            public static final SoundEvent BREATH_ATTACK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_breathattack"));
            public static final SoundEvent CAST = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_cast"));
            public static final SoundEvent DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_death"));
            public static final SoundEvent SUMMON = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_summon"));
            public static final SoundEvent PW_DEATH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "entity_lich_pwdeath"));
        }
    }

    public static final class Event {
        public static final class AltarOfArcana {
            public static final SoundEvent START = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_altar_of_arcana_start"));
            public static final SoundEvent COMPLETE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_altar_of_arcana_complete"));
        }

        public static final class Artifact {
            public static final SoundEvent DEMON_ARMOR_SPRINT_START = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_demon_armor_sprint_start"));
            public static final SoundEvent METEOR_JUMP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_meteor_jump"));
        }

        public static final class Block {
            public static final SoundEvent ARCANE_SENTRY_CHARGE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_arcane_sentry_charge"));
            public static final SoundEvent MANAWEAVE_ALTAR_CRAFT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_manaweave_craft"));
            public static final SoundEvent MANAWEAVE_CACHE_OPEN = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_manaweave_cache_open"));
            public static final SoundEvent GANTRY_SUMMON = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_gantry_summon"));
            public static final SoundEvent SAW_CUT = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_saw_cut"));
        }

        public static final class Eldrin {
            public static final SoundEvent DRAW_IN_ITEM = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_eldrin_altar_item_inhale"));
            public static final SoundEvent CRAFT_COMPLETE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_eldrin_altar_complete"));
        }

        public static final class Faction {
            public static final SoundEvent FACTION_RAID_DEMONS = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faction_raid_demons"));
            public static final SoundEvent FACTION_RAID_FEY = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faction_raid_fey"));
            public static final SoundEvent FACTION_RAID_COUNCIL = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faction_raid_council"));
            public static final SoundEvent FACTION_HORN_COUNCIL = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_summon_ally_council"));
            public static final SoundEvent FACTION_HORN_DEMONS = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_summon_ally_demons"));
            public static final SoundEvent FACTION_HORN_FEY = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_summon_ally_fey"));
            public static final SoundEvent FACTION_HORN_UNDEAD = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_summon_ally_undead"));
        }

        public static final class Player {
            public static final SoundEvent MAGIC_UNLOCKED = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_magic_unlocked"));
            public static final SoundEvent MAGIC_LEVEL_UP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_magic_level_up"));
            public static final SoundEvent SPELL_CREATED = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_spell_created"));
            public static final SoundEvent MANAWEAVE_PATTERN_MATCH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_manaweave_pattern_match"));
            public static final SoundEvent WTF_BOOM = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_wtfboom"));
            public static final SoundEvent WING_FLAP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_flap"));
        }

        public static final class Ritual {
            public static final SoundEvent DEMON_SUMMON_END = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_demon_summon_end"));
            public static final SoundEvent DEMON_SUMMON_CHANNEL = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_demon_summon_channel"));
            public static final SoundEvent FAERIE_BLOW_KISS = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faerie_blow_kiss"));
            public static final SoundEvent FAERIE_SUMMON = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faerie_summon"));
            public static final SoundEvent FAERIE_GIGGLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faerie_giggle"));
            public static final SoundEvent FAERIE_LEAVE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faerie_leave"));
            public static final SoundEvent FAERIE_IMBUE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_faerie_imbue"));
            public static final SoundEvent ANCIENT_SUMMON = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_ancient_summon"));
            public static final SoundEvent ANCIENT_IMBUE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_ancient_imbue"));
            public static final SoundEvent ANCIENT_IMBUE_1 = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_ancient_imbue_1"));
            public static final SoundEvent ANCIENT_IMBUE_2 = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_ancient_imbue_2"));
            public static final SoundEvent ANCIENT_IMBUE_3 = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_ancient_imbue_3"));
            public static final SoundEvent COLD_DARK = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_cold_dark"));
            public static final SoundEvent IRON_BELL = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_iron_bell"));
        }
    }

    public static final class Gui {
        public static final SoundEvent PAGE_FLIP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_page_flip"));
        public static final SoundEvent CHISEL = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_chisel"));
        public static final SoundEvent PENCIL_WRITE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_pencil_write"));
        public static final SoundEvent CHARCOAL_SCRIBBLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_charcoal_scribble"));
        public static final SoundEvent BOOK_OPEN = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_book_open"));
        public static final SoundEvent BOOK_CLOSE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_book_close"));
        public static final SoundEvent PACK_OPEN = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_pack_open"));
        public static final SoundEvent PACK_CLOSE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "gui_pack_close"));
    }

    public static final class Loops {
        public static final SoundEvent AIR = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_air"));
        public static final SoundEvent ARCANE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_arcane"));
        public static final SoundEvent EARTH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_earth"));
        public static final SoundEvent EARTH_RUMBLE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_earth_rumble"));
        public static final SoundEvent ENDER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_ender"));
        public static final SoundEvent FIRE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_fire"));
        public static final SoundEvent LIGHTNING = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_lightning"));
        public static final SoundEvent WATER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_water"));
        public static final SoundEvent ICE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_ice"));
        public static final SoundEvent BLOOD = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_blood"));
        public static final SoundEvent MANAWEAVING = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_manaweaving"));
        public static final SoundEvent DEMON_SUMMON = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_demon_summon"));
        public static final SoundEvent ELDRIN_ALTAR = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_eldrin_altar"));
        public static final SoundEvent SHADOW_COPY = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_shadow_copy"));
        public static final SoundEvent ALTAR_OF_ARCANA = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "loop_altar_of_arcana"));
    }

    public static final class Ritual {
        public static final class Effects {
            public static final SoundEvent RITUAL_STARTED = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_ritual_started"));
            public static final SoundEvent RITUAL_POINT_APPEAR = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "event_ritual_point_appear"));
        }
    }

    public static final class Spell {
        public static final class Buff {
            public static final SoundEvent ARCANE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_arcane"));
            public static final SoundEvent EARTH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_earth"));
            public static final SoundEvent ENDER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_ender"));
            public static final SoundEvent FIRE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_fire"));
            public static final SoundEvent ICE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_ice"));
            public static final SoundEvent WATER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_water"));
            public static final SoundEvent WIND = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_wind"));
            public static final SoundEvent BLOOD = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "buff_blood"));
        }

        public static final class Cast {
            public static final SoundEvent ARCANE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_arcane"));
            public static final SoundEvent BRIAN = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_brian"));
            public static final SoundEvent BRIAN_2 = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_brian_2"));
            public static final SoundEvent EARTH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_earth"));
            public static final SoundEvent ENDER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_ender"));
            public static final SoundEvent FIRE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_fire"));
            public static final SoundEvent ICE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_ice"));
            public static final SoundEvent LIGHTNING = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_lightning"));
            public static final SoundEvent WATER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_water"));
            public static final SoundEvent WIND = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_wind"));
            public static final SoundEvent KABLAM = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_kablam"));
            public static final SoundEvent BLOOD = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "cast_blood"));

            public static SoundEvent ForAffinity(Affinity aff) {
                switch (aff) {
                    case ARCANE:
                        return ARCANE;
                    case EARTH:
                        return EARTH;
                    case ENDER:
                        return ENDER;
                    case FIRE:
                        return FIRE;
                    case WATER:
                        return WATER;
                    case WIND:
                        return WIND;
                    case LIGHTNING:
                        return LIGHTNING;
                    case ICE:
                        return ICE;
                    case BLOOD:
                        return BLOOD;
                    case UNKNOWN:
                    default:
                        return ARCANE;
                }
            }
        }

        public static final class Impact {
            public static final class AoE {
                public static final SoundEvent ARCANE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_arcane_aoe"));
                public static final SoundEvent EARTH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_earth_aoe"));
                public static final SoundEvent FIRE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_fire_aoe"));
                public static final SoundEvent WIND = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_wind_aoe"));
                public static final SoundEvent LIGHTNING = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_lightning_aoe"));
                public static final SoundEvent BLOOD = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_blood_aoe"));
            }

            public static final class Single {
                public static final SoundEvent ARCANE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_arcane"));
                public static final SoundEvent EARTH = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_earth"));
                public static final SoundEvent ENDER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_ender"));
                public static final SoundEvent FIRE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_fire"));
                public static final SoundEvent LIGHTNING = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_lightning"));
                public static final SoundEvent ICE = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_ice"));
                public static final SoundEvent WATER = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_water"));
                public static final SoundEvent WIND = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_wind"));
                public static final SoundEvent BLOOD = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_blood"));
                public static final SoundEvent CURSE_OF_AGONY = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_curse_of_agony"));
                public static final SoundEvent SOUL_TRAP = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "impact_soul_trap"));
            }
        }
    }
}
