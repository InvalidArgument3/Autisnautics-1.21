package com.mna.apibridge;

import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.ManaAndArtificeMod;
import com.mna.cantrips.CantripRegistry;
import com.mna.capabilities.chunkdata.ChunkMagicProvider;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.magic.resources.CastingResourceGuiRegistry;
import com.mna.capabilities.playerdata.magic.resources.CastingResourceRegistry;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.config.SpellConfig;
import com.mna.config.SpellConfigProvider;
import com.mna.factions.Factions;
import com.mna.spells.SpellCaster;
import com.mna.tools.PortalHelper;
import com.mna.tools.SummonUtils;
import com.mna.tools.render.WorldRenderUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class APIBridge {
    public static void earlyInit() {
        ManaAndArtificeMod.setAPIHelper(new ConfigHelper());
    }

    @SubscribeEvent
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        ManaAndArtificeMod.setAPIHelper(new PortalHelper());
        ManaAndArtificeMod.setAPIHelper(new SpellCaster());
        ManaAndArtificeMod.setAPIHelper(new EntityHelper());
        ManaAndArtificeMod.setMagicCapability(com.mna.capabilities.MAttachments.PLAYER_MAGIC.get());
        ManaAndArtificeMod.setProgressionCapability(com.mna.capabilities.MAttachments.PROGRESSION.get());
        ManaAndArtificeMod.setWorldMagicCapability(com.mna.capabilities.MAttachments.WORLD_MAGIC.get());
        ManaAndArtificeMod.setChunkMagicCapability(com.mna.capabilities.MAttachments.CHUNK_MAGIC.get());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ManaAndArtificeMod.setAPIHelper(WorldRenderUtils.INSTANCE);
            ManaAndArtificeMod.setAPIHelper(new GuiRenderHelper());
            ManaAndArtificeMod.setAPIHelper(CastingResourceGuiRegistry.Instance);
        }
        ManaAndArtificeMod.setAPIHelper(new SummonUtils());
        ManaAndArtificeMod.setAPIHelper(Factions.INSTANCE);
        ManaAndArtificeMod.setAPIHelper(new InventoryHelper());
        ManaAndArtificeMod.setAPIHelper(new ParticleSerializerHelper());
        ManaAndArtificeMod.setAPIHelper(new AdvancementHelper());
        ManaAndArtificeMod.setAPIHelper(new ItemHelper());
        ManaAndArtificeMod.setAPIHelper(new ContainerHelper());
        ManaAndArtificeMod.setAPIHelper(new TileHelper());
        ManaAndArtificeMod.setAPIHelper(CastingResourceRegistry.Instance);
        ManaAndArtificeMod.setCantripRegistry(CantripRegistry.INSTANCE);
        SpellConfigProvider.initGeneralSpellConfigs(SpellConfig.SPELLS_CONFIG_BUILDER);
        Registries.Shape.get().forEach(s -> s.onRegistered());
        Registries.SpellEffect.get().forEach(s -> s.onRegistered());
        Registries.Modifier.get().forEach(s -> s.onRegistered());
        SpellConfig.finalizeServerConfig();
        Registries.ConstructTasks.get().forEach(t -> t.instantiateTask(null));
        ManaAndArtifice.LOGGER.info("M&A API initialized, it is now useable");
    }
}
