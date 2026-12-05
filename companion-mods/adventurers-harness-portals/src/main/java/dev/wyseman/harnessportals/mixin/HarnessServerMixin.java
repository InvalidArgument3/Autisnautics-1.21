package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.ability.HarnessServer;
import com.kompot.adventurersharness.harness.HarnessKinds;
import com.kompot.adventurersharness.harness.HarnessTier;
import com.kompot.adventurersharness.harness.WornHarness;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Ensures HarnessServer.onPlayerTick sizes the ArmSet from the actual worn ItemStack
 * (so CopperHarnessItem gets 2 upper arms instead of HarnessTier.IRON's default 6).
 */
@Mixin(value = HarnessServer.class, remap = false)
public abstract class HarnessServerMixin {
    @Redirect(
            method = "onPlayerTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/kompot/adventurersharness/harness/HarnessKinds;arms(Lcom/kompot/adventurersharness/harness/HarnessTier;Z)I"
            )
    )
    private static int harnessPortals$armsFromWornStack(HarnessTier tier, boolean warrior, PlayerTickEvent.Post event) {
        return HarnessKinds.arms(WornHarness.find(event.getEntity()));
    }
}
