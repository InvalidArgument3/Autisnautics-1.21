package dev.wyseman.cobblemonsablecompat;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CobblemonSableCompatMod.MOD_ID)
public final class CobblemonSableCompatMod {
    public static final String MOD_ID = "cobblemon_sable_compat";
    public static final Logger LOGGER = LoggerFactory.getLogger("CobblemonSableCompat");

    public CobblemonSableCompatMod() {
        LOGGER.info("[CobblemonSableCompat] Initialized Cobblemon <-> Sable movement and riding compatibility.");
    }
}
