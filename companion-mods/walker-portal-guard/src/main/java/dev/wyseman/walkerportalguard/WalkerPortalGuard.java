package dev.wyseman.walkerportalguard;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(WalkerPortalGuard.MOD_ID)
public final class WalkerPortalGuard {
    public static final String MOD_ID = "walkerportalguard";
    public static final Logger LOGGER = LoggerFactory.getLogger("WalkerPortalGuard");

    public WalkerPortalGuard() {
        LOGGER.info("Walker Portal Guard loaded (guards Let it Walk! Sable constraints across dimensional boundaries)");
    }
}
