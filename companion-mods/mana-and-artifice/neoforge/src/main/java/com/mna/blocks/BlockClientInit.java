package com.mna.blocks;

import com.mna.ManaAndArtifice;
import com.mna.api.blocks.interfaces.ICutoutBlock;
import com.mna.api.blocks.interfaces.ITranslucentBlock;
import com.mna.api.tools.RLoc;
import com.mna.blocks.tileentities.models.AffinityTinkerModel;
import com.mna.blocks.tileentities.models.ArcanaAltarModel;
import com.mna.blocks.tileentities.models.DisenchanterModel;
import com.mna.blocks.tileentities.models.EldrinFumeModel;
import com.mna.blocks.tileentities.models.RunescribingTableModel;
import com.mna.blocks.tileentities.models.SpecializationDeskModel;
import com.mna.blocks.tileentities.models.ThesisDeskModel;
import com.mna.blocks.tileentities.models.TranscriptionTableModel;
import com.mna.blocks.tileentities.renderers.ConstructWorkbenchRenderer;
import com.mna.blocks.tileentities.renderers.EldrinMatrixRenderer;
import com.mna.blocks.tileentities.renderers.LodestarRenderer;
import com.mna.blocks.tileentities.renderers.ManaweaveCacheRenderer;
import com.mna.blocks.tileentities.renderers.PylonRenderer;
import com.mna.blocks.tileentities.renderers.RunicAnvilRenderer;
import com.mna.blocks.tileentities.renderers.RunicLightRenderer;
import com.mna.blocks.tileentities.renderers.ScrollShelfRenderer;
import com.mna.blocks.tileentities.renderers.SeerStoneRenderer;
import com.mna.blocks.tileentities.renderers.SpectralRenderer;
import com.mna.blocks.tileentities.renderers.wizard_lab.InscriptionTableRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import com.mna.port.RegistryObject;
import net.minecraft.client.resources.model.ModelResourceLocation;

public class BlockClientInit {
    @SubscribeEvent
    public static void onClientSetupEvent(FMLClientSetupEvent event) {
        BlockInit.BLOCKS.getEntries().stream().map(RegistryObject::get).forEach(block -> {
            if (block instanceof ICutoutBlock || block instanceof FlowerPotBlock) {
                ItemBlockRenderTypes.setRenderLayer(block, RenderType.cutout());
            } else if (block instanceof ITranslucentBlock) {
                ItemBlockRenderTypes.setRenderLayer(block, RenderType.translucent());
            }
        });
        ItemBlockRenderTypes.setRenderLayer(BlockInit.SLIPSTREAM_GENERATOR.get(), RenderType.cutoutMipped());
        ManaAndArtifice.LOGGER.info("M&A -> Block Render Layers Set");
    }

    @SubscribeEvent
    public static void onRegisterSpecialModels(RegisterAdditional event) {
        event.register(new ModelResourceLocation(RLoc.create("block/pedestal"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/mana_resevoir/full"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/mana_crystal"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/manaweaving_altar_crystal_a"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/manaweaving_altar_crystal_b"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/manaweaving_altar_crystal_c"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/occulus_eye_shell_interior"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/occulus_eye_shell"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/eldrin/wellspring_pillar_cap"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/eldrin/supplier_lower_exterior"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/eldrin/supplier_lower_interior"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/eldrin/supplier_upper"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/eldrin/receiver_crystal"), "standalone"));
        event.register(new ModelResourceLocation(ScrollShelfRenderer.scroll, "standalone"));
        event.register(new ModelResourceLocation(ScrollShelfRenderer.bottle, "standalone"));
        event.register(new ModelResourceLocation(ConstructWorkbenchRenderer.hook_arm, "standalone"));
        event.register(new ModelResourceLocation(ConstructWorkbenchRenderer.hook_head, "standalone"));
        event.register(new ModelResourceLocation(ConstructWorkbenchRenderer.hook_leg, "standalone"));
        event.register(new ModelResourceLocation(ConstructWorkbenchRenderer.hook_torso, "standalone"));
        event.register(new ModelResourceLocation(RunicAnvilRenderer.ring_small, "standalone"));
        event.register(new ModelResourceLocation(RunicAnvilRenderer.ring_large, "standalone"));
        event.register(new ModelResourceLocation(InscriptionTableRenderer.ash, "standalone"));
        event.register(new ModelResourceLocation(InscriptionTableRenderer.ink, "standalone"));
        event.register(new ModelResourceLocation(InscriptionTableRenderer.vellum, "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("block/illusion_block"), "standalone"));
        event.register(new ModelResourceLocation(SeerStoneRenderer.crystal, "standalone"));
        event.register(new ModelResourceLocation(SeerStoneRenderer.crystal_band, "standalone"));
        event.register(new ModelResourceLocation(LodestarRenderer.base, "standalone"));
        event.register(new ModelResourceLocation(LodestarRenderer.delegation_station, "standalone"));
        event.register(new ModelResourceLocation(LodestarRenderer.small_crystal, "standalone"));
        event.register(new ModelResourceLocation(LodestarRenderer.big_crystal, "standalone"));
        event.register(new ModelResourceLocation(LodestarRenderer.small_gear, "standalone"));
        event.register(new ModelResourceLocation(LodestarRenderer.stabilizer, "standalone"));
        event.register(new ModelResourceLocation(ManaweaveCacheRenderer.interior, "standalone"));
        event.register(new ModelResourceLocation(ManaweaveCacheRenderer.exterior, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.anvil_top, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.floating_bot, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.floating_mid, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.floating_runes, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.floating_top, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.stonecutter_blade, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.stonecutter_top, "standalone"));
        event.register(new ModelResourceLocation(SpectralRenderer.workbench_top, "standalone"));
        event.register(new ModelResourceLocation(ThesisDeskModel.ink, "standalone"));
        event.register(new ModelResourceLocation(ThesisDeskModel.vellum, "standalone"));
        event.register(new ModelResourceLocation(EldrinFumeModel.coal, "standalone"));
        event.register(new ModelResourceLocation(SpecializationDeskModel.crystal_back, "standalone"));
        event.register(new ModelResourceLocation(SpecializationDeskModel.crystal_left, "standalone"));
        event.register(new ModelResourceLocation(SpecializationDeskModel.crystal_right, "standalone"));
        event.register(new ModelResourceLocation(TranscriptionTableModel.ink, "standalone"));
        event.register(new ModelResourceLocation(TranscriptionTableModel.lapis, "standalone"));
        event.register(new ModelResourceLocation(RunescribingTableModel.water, "standalone"));
        event.register(new ModelResourceLocation(RunescribingTableModel.recipe, "standalone"));
        event.register(new ModelResourceLocation(DisenchanterModel.crystal, "standalone"));
        event.register(new ModelResourceLocation(AffinityTinkerModel.scroll, "standalone"));
        event.register(new ModelResourceLocation(ArcanaAltarModel.candle_short, "standalone"));
        event.register(new ModelResourceLocation(ArcanaAltarModel.candle_long, "standalone"));
        event.register(new ModelResourceLocation(PylonRenderer.crystal, "standalone"));
        event.register(new ModelResourceLocation(PylonRenderer.ring, "standalone"));
        event.register(new ModelResourceLocation(PylonRenderer.scroll, "standalone"));
        event.register(new ModelResourceLocation(EldrinMatrixRenderer.crystal, "standalone"));
        event.register(new ModelResourceLocation(EldrinMatrixRenderer.ring, "standalone"));
        event.register(new ModelResourceLocation(RunicLightRenderer.cube, "standalone"));
    }
}
