package dev.wyseman.autisnauticsclientperf.mixin;

import com.maxenonyme.highseas.BoatManager;
import com.maxenonyme.highseas.client.BoatManagerClient;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Throttles client-side BoatManagerClient.onClientTick() from 20 Hz to 5 Hz (every 4 ticks)
 * while in-world, cutting redundant client-side hold scans and compartment union rebuilds by 75%.
 */
@Mixin(value = BoatManagerClient.class, remap = false)
public abstract class BoatManagerClientMixin {

    @Inject(
        method = "onClientTick(Lnet/neoforged/neoforge/client/event/ClientTickEvent$Post;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void autisnautics$throttleClientTick(ClientTickEvent.Post event, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && BoatManager.isEnabled() && (mc.level.getGameTime() & 3L) != 0L) {
            ci.cancel();
        }
    }
}
