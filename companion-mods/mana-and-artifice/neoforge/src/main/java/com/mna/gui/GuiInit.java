package com.mna.gui;

import com.mna.ManaAndArtifice;
import com.mna.api.gui.GuiEldrinCapacitorPermissions;
import com.mna.gui.block.GuiAffinityTinker;
import com.mna.gui.block.GuiArcanaAltar;
import com.mna.gui.block.GuiBookshelf;
import com.mna.gui.block.GuiDisenchanter;
import com.mna.gui.block.GuiEldrinFume;
import com.mna.gui.block.GuiInscriptionTable;
import com.mna.gui.block.GuiLodestarV2;
import com.mna.gui.block.GuiMagiciansWorkbench;
import com.mna.gui.block.GuiOcculus;
import com.mna.gui.block.GuiParticleEmission;
import com.mna.gui.block.GuiPylon;
import com.mna.gui.block.GuiRunescribingTable;
import com.mna.gui.block.GuiScrollShelf;
import com.mna.gui.block.GuiSeerStone;
import com.mna.gui.block.GuiSpectralCraftingTable;
import com.mna.gui.block.GuiSpellSpecialization;
import com.mna.gui.block.GuiStudyDesk;
import com.mna.gui.block.GuiThesisDesk;
import com.mna.gui.block.GuiTranscriptionTable;
import com.mna.gui.containers.ContainerInit;
import com.mna.gui.entity.GuiRift;
import com.mna.gui.entity.GuiWanderingWizard;
import com.mna.gui.item.GuiAreaAdjust;
import com.mna.gui.item.GuiAstroBlade;
import com.mna.gui.item.GuiCantrips;
import com.mna.gui.item.GuiEnderDisc;
import com.mna.gui.item.GuiFilterItem;
import com.mna.gui.item.GuiGrimoire;
import com.mna.gui.item.GuiGuideBook;
import com.mna.gui.item.GuiMarkBook;
import com.mna.gui.item.GuiPhylacteryStaff;
import com.mna.gui.item.GuiPractitionersPouch;
import com.mna.gui.item.GuiRoteBook;
import com.mna.gui.item.GuiRunicMalus;
import com.mna.gui.item.GuiSpellAdjust;
import com.mna.gui.item.GuiSpellBook;
import com.mna.gui.item.GuiSpellNaming;
import com.mna.gui.item.GuiSpellRecipe;
import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public class GuiInit {
    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void onClientSetupEvent(FMLClientSetupEvent event) {






































        HUDOverlayRenderer.instance = new HUDOverlayRenderer();
        ManaAndArtifice.LOGGER.info("M&A -> Gui Screens Registered");
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ContainerInit.RITUAL_KIT.get(), GuiPractitionersPouch::new);
        event.register(ContainerInit.SPELL_BOOK.get(), GuiSpellBook::new);
        event.register(ContainerInit.GRIMOIRE.get(), GuiGrimoire::new);
        event.register(ContainerInit.ROTE_BOOK.get(), GuiRoteBook::new);
        event.register(ContainerInit.MARK_BOOK.get(), GuiMarkBook::new);
        event.register(ContainerInit.RUNIC_MALUS.get(), GuiRunicMalus::new);
        event.register(ContainerInit.ASTRO_BLADE.get(), GuiAstroBlade::new);
        event.register(ContainerInit.PHYLACTERY_STAFF.get(), GuiPhylacteryStaff::new);
        event.register(ContainerInit.FILTER_ITEM.get(), GuiFilterItem::new);
        event.register(ContainerInit.GUIDE_BOOK.get(), GuiGuideBook::new);
        event.register(ContainerInit.ENDER_DISC.get(), GuiEnderDisc::new);
        event.register(ContainerInit.SPELL_RECIPE_LIST.get(), GuiSpellRecipe::new);
        event.register(ContainerInit.CANTRIPS.get(), GuiCantrips::new);
        event.register(ContainerInit.SPELL_CUSTOMIZATION.get(), GuiSpellNaming::new);
        event.register(ContainerInit.SPELL_ADJUSTMENTS.get(), GuiSpellAdjust::new);
        event.register(ContainerInit.AREA_ADJUSTMENTS.get(), GuiAreaAdjust::new);
        event.register(ContainerInit.RIFT.get(), GuiRift::new);
        event.register(ContainerInit.WANDERING_WIZARD.get(), GuiWanderingWizard::new);
        event.register(ContainerInit.SPECTRAL_CRAFTING_TABLE.get(), GuiSpectralCraftingTable::new);
        event.register(ContainerInit.PARTICLE_EMITTER.get(), GuiParticleEmission::new);
        event.register(ContainerInit.OCCULUS.get(), GuiOcculus::new);
        event.register(ContainerInit.LODESTAR.get(), GuiLodestarV2::new);
        event.register(ContainerInit.SEER_STONE.get(), GuiSeerStone::new);
        event.register(ContainerInit.BOOKSHELF.get(), GuiBookshelf::new);
        event.register(ContainerInit.SCROLLSHELF.get(), GuiScrollShelf::new);
        event.register(ContainerInit.MAGICIANS_WORKBENCH.get(), GuiMagiciansWorkbench::new);
        event.register(ContainerInit.INSCRIPTION_TABLE.get(), GuiInscriptionTable::new);
        event.register(ContainerInit.RUNESCRIBING_TABLE.get(), GuiRunescribingTable::new);
        event.register(ContainerInit.THESIS_DESK.get(), GuiThesisDesk::new);
        event.register(ContainerInit.STUDY_DESK.get(), GuiStudyDesk::new);
        event.register(ContainerInit.DISENCHANTER.get(), GuiDisenchanter::new);
        event.register(ContainerInit.ELDRIN_FUME.get(), GuiEldrinFume::new);
        event.register(ContainerInit.AFFINITY_TINKER.get(), GuiAffinityTinker::new);
        event.register(ContainerInit.SPELL_SPECIALIZATION.get(), GuiSpellSpecialization::new);
        event.register(ContainerInit.TRANSCRIPTION_TABLE.get(), GuiTranscriptionTable::new);
        event.register(ContainerInit.ENSORCELLATION_STATION.get(), GuiArcanaAltar::new);
        event.register(ContainerInit.ELDRIN_PERMISSIONS.get(), GuiEldrinCapacitorPermissions::new);
        event.register(ContainerInit.PYLON.get(), GuiPylon::new);
    }
}
