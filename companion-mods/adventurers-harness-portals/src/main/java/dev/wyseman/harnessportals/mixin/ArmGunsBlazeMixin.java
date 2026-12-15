package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.arms.ArmLayout;
import com.kompot.adventurersharness.ranged.ArmGuns;
import dev.wyseman.harnessportals.BlazeArms;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Puts the Blaze Burner Harness' three cannons on the centre arm and the mirrored lower pair. The base mapping hands
 * out arms to alternating sides (two on the left, one on the right) so three guns would be lopsided.
 */
@Mixin(value = ArmGuns.class, remap = false)
public abstract class ArmGunsBlazeMixin {
    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lcom/kompot/adventurersharness/arms/ArmLayout;slotArms(IIZI)[I")
    )
    private static int[] harnessPortals$blazeSlotArms(
            int slots,
            int arms,
            boolean wings,
            int max,
            ServerPlayer player,
            @Coerce Object session,
            ItemStack harness,
            long now
    ) {
        if (harness.getItem() instanceof dev.wyseman.harnessportals.BlazeHarnessItem) {
            return BlazeArms.slotArms(slots, arms, max);
        }
        return ArmLayout.slotArms(slots, arms, wings, max);
    }
}
