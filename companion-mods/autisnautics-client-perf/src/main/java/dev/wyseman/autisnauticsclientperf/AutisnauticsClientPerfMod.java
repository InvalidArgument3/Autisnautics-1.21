package dev.wyseman.autisnauticsclientperf;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = AutisnauticsClientPerfMod.MOD_ID, dist = Dist.CLIENT)
public final class AutisnauticsClientPerfMod {
    public static final String MOD_ID = "autisnautics_client_perf";
    public static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsClientPerf");

    public AutisnauticsClientPerfMod(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(EmiTransformationCache::install));
        modBus.addListener(this::onLoadComplete);
        LOGGER.info("[AutisnauticsClientPerf] Client performance optimizations initialized.");
    }

    private void onLoadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(ModFileScanDataCleanup::runOnce);
    }
}
