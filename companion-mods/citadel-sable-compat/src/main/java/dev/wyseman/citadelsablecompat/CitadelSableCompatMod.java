package dev.wyseman.citadelsablecompat;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CitadelSableCompatMod.MOD_ID)
public final class CitadelSableCompatMod {
    public static final String MOD_ID = "citadelsablecompat";
    public static final Logger LOGGER = LoggerFactory.getLogger("CitadelSableCompat");

    public CitadelSableCompatMod() {
        LOGGER.info("Loaded Citadel & Alex's Mobs Sable Compat (ChunkCache OOM guard + ship-bound Leafcutter Anthills)");
    }
}
