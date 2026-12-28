package dev.wyseman.sablexaeromapslogguard.mixin;

import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * SableXaeroMaps logs "world contraption {} left tracking while anchored;
 * holding its map image" at INFO every time an anchored contraption leaves the
 * client tracking set while {@code entry.frozen} is false. Downgrade it to
 * DEBUG so it stops spamming client logs without changing map behavior.
 */
@Mixin(targets = "com.sablexaeromaps.WorldContraptionMaps", remap = false)
public class WorldContraptionMapsMixin {
    @Redirect(
        method = "sweepUntracked",
        at = @At(
            value = "INVOKE",
            target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;)V"
        ),
        remap = false
    )
    private static void sablexaeromaps$downgradeHoldLog(Logger logger, String message, Object id) {
        logger.debug(message, id);
    }
}
