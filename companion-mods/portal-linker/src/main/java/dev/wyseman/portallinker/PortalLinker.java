package dev.wyseman.portallinker;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(PortalLinker.ID)
public final class PortalLinker {
    public static final String ID = "portal_linker";
    public static final Logger LOG = LogUtils.getLogger();
    public static final TagKey<Block> FRAME_BLOCKS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ID, "portal_frames"));
    public static final TagKey<Block> CORNER_BLOCKS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ID, "portal_corners"));
    public static final TagKey<Item> LINKER_GATE = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ID, "linker_gate"));

    public PortalLinker(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        ModItems.register(modBus);
        modBus.addListener(PortalLinkerNet::register);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, PortalLinkerEvents::onJoin);
        NeoForge.EVENT_BUS.addListener(PortalLinkerEvents::onNeighbor);
        NeoForge.EVENT_BUS.addListener(PortalLinkerEvents::onTick);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            PortalLinkerClient.init();
        }
        LOG.info("Portal Linker loaded");
    }
}
