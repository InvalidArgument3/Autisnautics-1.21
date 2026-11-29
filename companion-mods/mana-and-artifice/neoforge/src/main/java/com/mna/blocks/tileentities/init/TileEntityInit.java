package com.mna.blocks.tileentities.init;

import com.mna.api.blocks.tile.PotionEffectPylonTile;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.BookshelfTile;
import com.mna.blocks.tileentities.BrazierTile;
import com.mna.blocks.tileentities.ChalkRuneTile;
import com.mna.blocks.tileentities.CoffinTile;
import com.mna.blocks.tileentities.ConstructWorkbenchTile;
import com.mna.blocks.tileentities.EldrinAltarTile;
import com.mna.blocks.tileentities.EldrinConduitTile;
import com.mna.blocks.tileentities.EldrinMatrixTile;
import com.mna.blocks.tileentities.ElementalSentryTile;
import com.mna.blocks.tileentities.FluidJugTile;
import com.mna.blocks.tileentities.IceSpikeTile;
import com.mna.blocks.tileentities.IllusionBlockTile;
import com.mna.blocks.tileentities.ImpaleSpikeTile;
import com.mna.blocks.tileentities.LodestarTile;
import com.mna.blocks.tileentities.MagelightTile;
import com.mna.blocks.tileentities.ManaResevoirTile;
import com.mna.blocks.tileentities.ManaweaveCacheTile;
import com.mna.blocks.tileentities.ManaweaveProjectorTile;
import com.mna.blocks.tileentities.ManaweavingAltarTile;
import com.mna.blocks.tileentities.OcculusTile;
import com.mna.blocks.tileentities.OffsetBlockTile;
import com.mna.blocks.tileentities.ParticleEmitterTile;
import com.mna.blocks.tileentities.PedestalTile;
import com.mna.blocks.tileentities.RefractionLensTile;
import com.mna.blocks.tileentities.RuneForgeTile;
import com.mna.blocks.tileentities.RunicAnvilTile;
import com.mna.blocks.tileentities.RunicLightTile;
import com.mna.blocks.tileentities.SanctumTile;
import com.mna.blocks.tileentities.ScrollShelfTile;
import com.mna.blocks.tileentities.SeerStoneTile;
import com.mna.blocks.tileentities.SimpleSpectralTile;
import com.mna.blocks.tileentities.SlipstreamGeneratorTile;
import com.mna.blocks.tileentities.SpectralTile;
import com.mna.blocks.tileentities.TransitoryTile;
import com.mna.blocks.tileentities.TransitoryTunnelTile;
import com.mna.blocks.tileentities.WellspringPillarTile;
import com.mna.blocks.tileentities.pylon.FreezePylonTile;
import com.mna.blocks.tileentities.pylon.InterdictionPylonTile;
import com.mna.blocks.tileentities.pylon.LightPylonTile;
import com.mna.blocks.tileentities.pylon.ManaPylonTile;
import com.mna.blocks.tileentities.pylon.RechargePylonTile;
import com.mna.blocks.tileentities.wizard_lab.AffinityTinkerTile;
import com.mna.blocks.tileentities.wizard_lab.ArcanaAltarTile;
import com.mna.blocks.tileentities.wizard_lab.BookStandTile;
import com.mna.blocks.tileentities.wizard_lab.DisenchanterTile;
import com.mna.blocks.tileentities.wizard_lab.EldrinFumeTile;
import com.mna.blocks.tileentities.wizard_lab.FumeBellowsTile;
import com.mna.blocks.tileentities.wizard_lab.FumePrismTile;
import com.mna.blocks.tileentities.wizard_lab.InscriptionTableTile;
import com.mna.blocks.tileentities.wizard_lab.MagiciansWorkbenchTile;
import com.mna.blocks.tileentities.wizard_lab.RunescribingTableTile;
import com.mna.blocks.tileentities.wizard_lab.SpellSpecializationTile;
import com.mna.blocks.tileentities.wizard_lab.StudyDeskTile;
import com.mna.blocks.tileentities.wizard_lab.ThesisDeskTile;
import com.mna.blocks.tileentities.wizard_lab.TranscriptionTableTile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import com.mna.port.DeferredRegister;
import com.mna.port.RegistryObject;
import net.minecraft.core.registries.BuiltInRegistries;

public class TileEntityInit {
    public static final DeferredRegister<BlockEntityType<?>> TILE_ENTITY_TYPES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, "mna");
    public static final RegistryObject<BlockEntityType<ChalkRuneTile>> CHALK_RUNE = TILE_ENTITY_TYPES.register(
        "chalk_rune_tile_entity", () -> Builder.of(ChalkRuneTile::new, new Block[]{BlockInit.CHALK_RUNE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<PedestalTile>> PEDESTAL = TILE_ENTITY_TYPES.register(
        "pedestal_tile_entity",
        () -> Builder.of(PedestalTile::new, new Block[]{BlockInit.PEDESTAL.get(), BlockInit.PEDESTAL_WITH_SIGN.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<RuneForgeTile>> RUNEFORGE = TILE_ENTITY_TYPES.register(
        "runeforge_tile_entity", () -> Builder.of(RuneForgeTile::new, new Block[]{BlockInit.RUNEFORGE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ManaweavingAltarTile>> MANAWEAVING_ALTAR = TILE_ENTITY_TYPES.register(
        "manaweaving_altar_tile_entity", () -> Builder.of(ManaweavingAltarTile::new, new Block[]{BlockInit.MANAWEAVING_ALTAR.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ManaweaveCacheTile>> MANAWEAVE_CACHE = TILE_ENTITY_TYPES.register(
        "manaweave_cache_tile", () -> Builder.of(ManaweaveCacheTile::new, new Block[]{BlockInit.MANAWEAVE_CACHE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<InscriptionTableTile>> INSCRIPTION_TABLE = TILE_ENTITY_TYPES.register(
        "inscription_table_tile_entity", () -> Builder.of(InscriptionTableTile::new, new Block[]{BlockInit.INSCRIPTION_TABLE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<RunescribingTableTile>> RUNESCRIBING_TABLE = TILE_ENTITY_TYPES.register(
        "runescribing_table_tile_entity", () -> Builder.of(RunescribingTableTile::new, new Block[]{BlockInit.RUNESCRIBING_TABLE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<RunicAnvilTile>> RUNIC_ANVIL = TILE_ENTITY_TYPES.register(
        "runic_anvil_tile_entity", () -> Builder.of(RunicAnvilTile::new, new Block[]{BlockInit.RUNIC_ANVIL.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ParticleEmitterTile>> PARTICLE_EMITTER = TILE_ENTITY_TYPES.register(
        "particle_emitter_tile_entity", () -> Builder.of(ParticleEmitterTile::new, new Block[]{BlockInit.PARTICLE_EMITTER.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ManaweaveProjectorTile>> MANAWEAVE_PROJECTOR = TILE_ENTITY_TYPES.register(
        "manaweave_projector_tile_entity",
        () -> Builder.of(ManaweaveProjectorTile::new, new Block[]{BlockInit.MANAWEAVE_PROJECTOR.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ManaResevoirTile>> MANA_RESEVOIR = TILE_ENTITY_TYPES.register(
        "mana_resevoir_tile_entity", () -> Builder.of(ManaResevoirTile::new, new Block[]{BlockInit.MANA_RESEVOIR.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<TransitoryTunnelTile>> TRANSITORY_TUNNEL = TILE_ENTITY_TYPES.register(
        "transitory_tunnel_tile_entity", () -> Builder.of(TransitoryTunnelTile::new, new Block[]{BlockInit.TRANSITORY_TUNNEL.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<TransitoryTile>> TRANSITORY_TILE = TILE_ENTITY_TYPES.register(
        "transitory_tile_tile_entity", () -> Builder.of(TransitoryTile::new, new Block[]{BlockInit.TRANSITORY_TILE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<OcculusTile>> OCCULUS = TILE_ENTITY_TYPES.register(
        "occulus_tile_entity", () -> Builder.of(OcculusTile::new, new Block[]{BlockInit.OCCULUS.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<IceSpikeTile>> ICE_SPIKE = TILE_ENTITY_TYPES.register(
        "ice_spike_tile", () -> Builder.of(IceSpikeTile::new, new Block[]{BlockInit.ICE_SPIKE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ImpaleSpikeTile>> IMPALE_SPIKE = TILE_ENTITY_TYPES.register(
        "impale_spike_tile", () -> Builder.of(ImpaleSpikeTile::new, new Block[]{BlockInit.IMPALE_SPIKE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ElementalSentryTile>> ELEMENTAL_SENTRY = TILE_ENTITY_TYPES.register(
        "arcane_sentry_tile_entity",
        () -> Builder.of(
                ElementalSentryTile::new,
                new Block[]{
                    BlockInit.ARCANE_SENTRY.get(),
                    BlockInit.ENDER_SENTRY.get(),
                    BlockInit.FIRE_SENTRY.get(),
                    BlockInit.WATER_SENTRY.get(),
                    BlockInit.EARTH_SENTRY.get(),
                    BlockInit.WIND_SENTRY.get()
                }
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<SeerStoneTile>> SEER_STONE = TILE_ENTITY_TYPES.register(
        "seer_stone_tile_entity", () -> Builder.of(SeerStoneTile::new, new Block[]{BlockInit.SEER_STONE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ConstructWorkbenchTile>> CONSTRUCT_WORKBENCH = TILE_ENTITY_TYPES.register(
        "construct_workbench", () -> Builder.of(ConstructWorkbenchTile::new, new Block[]{BlockInit.CONSTRUCT_WORKBENCH.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<LodestarTile>> LODESTAR = TILE_ENTITY_TYPES.register(
        "lodestar", () -> Builder.of(LodestarTile::new, new Block[]{BlockInit.LODESTAR.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<MagelightTile>> MAGE_LIGHT = TILE_ENTITY_TYPES.register(
        "magelight", () -> Builder.of(MagelightTile::new, new Block[]{BlockInit.MAGE_LIGHT.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<BrazierTile>> BRAZIER = TILE_ENTITY_TYPES.register(
        "brazier", () -> Builder.of(BrazierTile::new, new Block[]{BlockInit.BRAZIER.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<SlipstreamGeneratorTile>> SLIPSTREAM_GENERATOR = TILE_ENTITY_TYPES.register(
        "slipstream_generator", () -> Builder.of(SlipstreamGeneratorTile::new, new Block[]{BlockInit.SLIPSTREAM_GENERATOR.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<SimpleSpectralTile>> SIMPLE_SPECTRAL_TILE = TILE_ENTITY_TYPES.register(
        "simple_spectral_tile",
        () -> Builder.of(
                SimpleSpectralTile::new, new Block[]{BlockInit.SPECTRAL_LADDER.get(), BlockInit.SPECTRAL_WEB.get(), BlockInit.SPECTRAL_FENCE.get()}
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<SpectralTile>> SPECTRAL_TILE = TILE_ENTITY_TYPES.register(
        "spectral_tile",
        () -> Builder.of(
                SpectralTile::new, new Block[]{BlockInit.SPECTRAL_CRAFTING_TABLE.get(), BlockInit.SPECTRAL_ANVIL.get(), BlockInit.SPECTRAL_STONECUTTER.get()}
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<SanctumTile>> CIRCLE_OF_POWER = TILE_ENTITY_TYPES.register(
        "circle_of_power", () -> Builder.of(SanctumTile::new, new Block[]{BlockInit.CIRCLE_OF_POWER.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<CoffinTile>> COFFIN = TILE_ENTITY_TYPES.register(
        "coffin", () -> Builder.of(CoffinTile::new, new Block[]{BlockInit.COFFIN.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<OffsetBlockTile>> FILLER_TILE = TILE_ENTITY_TYPES.register(
        "filler_tile", () -> Builder.of(OffsetBlockTile::new, new Block[]{BlockInit.EMPTY_FILLER_BLOCK.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<EldrinConduitTile>> ELDRIN_CONDUIT_TILE = TILE_ENTITY_TYPES.register(
        "eldrin_conduit_tile",
        () -> Builder.of(
                EldrinConduitTile::new,
                new Block[]{
                    BlockInit.ELDRIN_CONDUIT_FIRE.get(),
                    BlockInit.ELDRIN_CONDUIT_WATER.get(),
                    BlockInit.ELDRIN_CONDUIT_EARTH.get(),
                    BlockInit.ELDRIN_CONDUIT_AIR.get(),
                    BlockInit.ELDRIN_CONDUIT_ENDER.get(),
                    BlockInit.ELDRIN_CONDUIT_ARCANE.get(),
                    BlockInit.LESSER_ELDRIN_CONDUIT_FIRE.get(),
                    BlockInit.LESSER_ELDRIN_CONDUIT_WATER.get(),
                    BlockInit.LESSER_ELDRIN_CONDUIT_EARTH.get(),
                    BlockInit.LESSER_ELDRIN_CONDUIT_AIR.get(),
                    BlockInit.LESSER_ELDRIN_CONDUIT_ENDER.get(),
                    BlockInit.LESSER_ELDRIN_CONDUIT_ARCANE.get()
                }
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<EldrinAltarTile>> ELDRIN_ALTAR_TILE = TILE_ENTITY_TYPES.register(
        "runic_altar_tile", () -> Builder.of(EldrinAltarTile::new, new Block[]{BlockInit.ELDRIN_ALTAR.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<WellspringPillarTile>> WELLSPRING_PILLAR = TILE_ENTITY_TYPES.register(
        "wellspring_pillar", () -> Builder.of(WellspringPillarTile::new, new Block[]{BlockInit.WELLSPRING_PILLAR.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<MagiciansWorkbenchTile>> MAGICIANS_WORKBENCH = TILE_ENTITY_TYPES.register(
        "magicians_workbench", () -> Builder.of(MagiciansWorkbenchTile::new, new Block[]{BlockInit.MAGICIANS_WORKBENCH.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<FluidJugTile>> FLUID_JUG = TILE_ENTITY_TYPES.register(
        "fluid_jug",
        () -> Builder.of(
                FluidJugTile::new, new Block[]{BlockInit.FLUID_JUG.get(), BlockInit.FLUID_JUG_INFINITE_LAVA.get(), BlockInit.FLUID_JUG_INFINITE_WATER.get()}
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<IllusionBlockTile>> ILLUSION_BLOCK = TILE_ENTITY_TYPES.register(
        "illusion_block", () -> Builder.of(IllusionBlockTile::new, new Block[]{BlockInit.ILLUSION_BLOCK.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ThesisDeskTile>> THESIS_DESK = TILE_ENTITY_TYPES.register(
        "thesis_desk", () -> Builder.of(ThesisDeskTile::new, new Block[]{BlockInit.THESIS_DESK.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<TranscriptionTableTile>> TRANSCRIPTION_TABLE = TILE_ENTITY_TYPES.register(
        "transcription_table", () -> Builder.of(TranscriptionTableTile::new, new Block[]{BlockInit.TRANSCRIPTION_TABLE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<StudyDeskTile>> STUDY_DESK = TILE_ENTITY_TYPES.register(
        "study_desk", () -> Builder.of(StudyDeskTile::new, new Block[]{BlockInit.STUDY_DESK.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<SpellSpecializationTile>> SPELL_SPECIALIZAITON = TILE_ENTITY_TYPES.register(
        "spell_specialization", () -> Builder.of(SpellSpecializationTile::new, new Block[]{BlockInit.SPELL_SPECIALIZATION.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ArcanaAltarTile>> ALTAR_OF_ARCANA = TILE_ENTITY_TYPES.register(
        "altar_of_arcana", () -> Builder.of(ArcanaAltarTile::new, new Block[]{BlockInit.ALTAR_OF_ARCANA.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<FumeBellowsTile>> FUME_BELLOWS = TILE_ENTITY_TYPES.register(
        "fume_bellows", () -> Builder.of(FumeBellowsTile::new, new Block[]{BlockInit.FUME_BELLOWS.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<FumePrismTile>> FUME_PRISM = TILE_ENTITY_TYPES.register(
        "fume_prism", () -> Builder.of(FumePrismTile::new, new Block[]{BlockInit.FUME_PRISM.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<DisenchanterTile>> DISENCHANTER = TILE_ENTITY_TYPES.register(
        "disenchanter", () -> Builder.of(DisenchanterTile::new, new Block[]{BlockInit.DISENCHANTER.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<AffinityTinkerTile>> AFFINITY_TINKER = TILE_ENTITY_TYPES.register(
        "affinity_tinker", () -> Builder.of(AffinityTinkerTile::new, new Block[]{BlockInit.AFFINITY_TINKER.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<BookshelfTile>> BOOKSHELF = TILE_ENTITY_TYPES.register(
        "bookshelf", () -> Builder.of(BookshelfTile::new, new Block[]{BlockInit.BOOKSHELF.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<BookStandTile>> BOOK_STAND = TILE_ENTITY_TYPES.register(
        "book_stand", () -> Builder.of(BookStandTile::new, new Block[]{BlockInit.BOOK_STAND.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ScrollShelfTile>> SCROLLSHELF = TILE_ENTITY_TYPES.register(
        "scrollshelf", () -> Builder.of(ScrollShelfTile::new, new Block[]{BlockInit.SCROLLSHELF.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<EldrinFumeTile>> ELDRIN_FUME = TILE_ENTITY_TYPES.register(
        "eldrin_fume", () -> Builder.of(EldrinFumeTile::new, new Block[]{BlockInit.ELDRIN_FUME.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<EldrinMatrixTile>> ELDRIN_MATRIX = TILE_ENTITY_TYPES.register(
        "eldrin_matrix",
        () -> Builder.of(
                EldrinMatrixTile::new,
                new Block[]{
                    BlockInit.ELDRIN_MATRIX_ARCANE.get(),
                    BlockInit.ELDRIN_MATRIX_ENDER.get(),
                    BlockInit.ELDRIN_MATRIX_WATER.get(),
                    BlockInit.ELDRIN_MATRIX_FIRE.get(),
                    BlockInit.ELDRIN_MATRIX_EARTH.get(),
                    BlockInit.ELDRIN_MATRIX_WIND.get()
                }
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<RefractionLensTile>> REFRACTION_LENS = TILE_ENTITY_TYPES.register(
        "refraction_lens",
        () -> Builder.of(
                RefractionLensTile::new,
                new Block[]{
                    BlockInit.REFRACTION_LENS_ARCANE.get(),
                    BlockInit.REFRACTION_LENS_ENDER.get(),
                    BlockInit.REFRACTION_LENS_FIRE.get(),
                    BlockInit.REFRACTION_LENS_WATER.get(),
                    BlockInit.REFRACTION_LENS_WIND.get(),
                    BlockInit.REFRACTION_LENS_EARTH.get()
                }
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<PotionEffectPylonTile>> POTION_PYLON = TILE_ENTITY_TYPES.register(
        "pylon_potion",
        () -> Builder.of(
                PotionEffectPylonTile::new,
                new Block[]{
                    BlockInit.PYLON_BIND_WOUNDS.get(),
                    BlockInit.PYLON_CAMOUFLAGE.get(),
                    BlockInit.PYLON_ELYTRA_FLIGHT.get(),
                    BlockInit.PYLON_GROW.get(),
                    BlockInit.PYLON_HASTE.get(),
                    BlockInit.PYLON_INSIGHT.get(),
                    BlockInit.PYLON_LEAP.get(),
                    BlockInit.PYLON_LEVITATE.get(),
                    BlockInit.PYLON_LEVITATE_2.get(),
                    BlockInit.PYLON_NIGHT_VISION.get(),
                    BlockInit.PYLON_PILGRIM.get(),
                    BlockInit.PYLON_REPAIR.get(),
                    BlockInit.PYLON_SHRINK.get(),
                    BlockInit.PYLON_SLOWFALL.get(),
                    BlockInit.PYLON_SPIDER_CLIMB.get(),
                    BlockInit.PYLON_SWIFT_SWIM.get(),
                    BlockInit.PYLON_WATER_BREATHING.get(),
                    BlockInit.PYLON_WATER_WALKING.get()
                }
            )
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<RechargePylonTile>> RECHARGE_PYLON = TILE_ENTITY_TYPES.register(
        "pylon_recharge", () -> Builder.of(RechargePylonTile::new, new Block[]{BlockInit.PYLON_RECHARGE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<ManaPylonTile>> MANA_PYLON = TILE_ENTITY_TYPES.register(
        "pylon_mana", () -> Builder.of(ManaPylonTile::new, new Block[]{BlockInit.PYLON_MANA.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<InterdictionPylonTile>> INTERDICTION_PYLON = TILE_ENTITY_TYPES.register(
        "pylon_interdiction",
        () -> Builder.of(InterdictionPylonTile::new, new Block[]{BlockInit.PYLON_INTERDICTION_IN.get(), BlockInit.PYLON_INTERDICTION_OUT.get()})
            .build(null)
    );
    public static final RegistryObject<BlockEntityType<LightPylonTile>> LIGHT_PYLON = TILE_ENTITY_TYPES.register(
        "pylon_light", () -> Builder.of(LightPylonTile::new, new Block[]{BlockInit.PYLON_LIGHT.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<FreezePylonTile>> FREEZE_PYLON = TILE_ENTITY_TYPES.register(
        "pylon_freeze", () -> Builder.of(FreezePylonTile::new, new Block[]{BlockInit.PYLON_FREEZE.get()}).build(null)
    );
    public static final RegistryObject<BlockEntityType<RunicLightTile>> RUNIC_LIGHTS = TILE_ENTITY_TYPES.register(
        "runic_light", () -> Builder.of(RunicLightTile::new, new Block[]{BlockInit.RUNIC_LIGHT.get(), BlockInit.RUNIC_TORCH.get()}).build(null)
    );
}
