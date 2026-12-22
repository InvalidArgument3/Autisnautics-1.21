package dev.wyseman.sablelodestonecompass;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SableLodestoneCompassMod.MOD_ID)
public final class SableLodestoneCompassMod {
    public static final String MOD_ID = "sablelodestonecompass";
    public static final Logger LOGGER = LoggerFactory.getLogger("SableLodestoneCompass");

    public SableLodestoneCompassMod() {
        LOGGER.info("Loaded Sable Lodestone Compass");
    }
}
