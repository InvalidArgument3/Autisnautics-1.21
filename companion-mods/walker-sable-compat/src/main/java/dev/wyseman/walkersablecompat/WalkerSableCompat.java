package dev.wyseman.walkersablecompat;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;

/** Bounded compatibility admission. Dependency ranges are enforced before mod construction. */
@Mod("walker_sable_compat")
public final class WalkerSableCompat {
    public WalkerSableCompat() {
        LogUtils.getLogger().info("Walker Sable Compat: Walker Convoys 0.1.1 + Walker Pistons 0.2.2 / Sable 2.0.7");
    }
}
