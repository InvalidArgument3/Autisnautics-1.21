package dev.wyseman.cobblemonsablecompat;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CobblemonSableCompatMod.MOD_ID)
public final class CobblemonSableCompatMod {
    public static final String MOD_ID = "cobblemon_sable_compat";
    public static final Logger LOGGER = LoggerFactory.getLogger("CobblemonSableCompat");

    public CobblemonSableCompatMod(IEventBus modEventBus) {
        LOGGER.info("[CobblemonSableCompat] Initialized Cobblemon <-> Sable movement and riding compatibility.");
        modEventBus.addListener(this::onCommonSetup);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        if (ModList.get().isLoaded("create") && ModList.get().isLoaded("cobblemon")) {
            event.enqueueWork(() -> {
                try {
                    HarvesterPlants.registerMovementChecks();
                } catch (Throwable t) {
                    LOGGER.warn("[CobblemonSableCompat] Failed to register Create movement check for apricorns: {}", t.toString());
                }
            });
        }
        if (ModList.get().isLoaded("neovitae") && ModList.get().isLoaded("cobblemon")) {
            event.enqueueWork(() -> {
                try {
                    NeoVitaeBerryHarvestHandler.register();
                    LOGGER.info("[CobblemonSableCompat] Registered Neo Vitae Harvest Ritual handler for Cobblemon berries (#436).");
                } catch (Throwable t) {
                    LOGGER.warn("[CobblemonSableCompat] Failed to register Neo Vitae berry harvest handler: {}", t.toString());
                }
            });
        }
    }
}
