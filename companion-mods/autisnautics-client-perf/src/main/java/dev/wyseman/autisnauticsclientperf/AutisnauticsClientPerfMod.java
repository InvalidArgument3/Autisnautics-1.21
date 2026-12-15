package dev.wyseman.autisnauticsclientperf;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = AutisnauticsClientPerfMod.MOD_ID, dist = Dist.CLIENT)
public final class AutisnauticsClientPerfMod {
    public static final String MOD_ID = "autisnautics_client_perf";
    public static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsClientPerf");

    public AutisnauticsClientPerfMod() {
        LOGGER.info("[AutisnauticsClientPerf] Client performance optimizations initialized.");
    }
}
