package dev.wyseman.portalmountfix.mixin;

import dev.wyseman.portalmountfix.SeatOffset;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.McHelper;

@Mixin(value = McHelper.class, remap = false)
public abstract class McHelperMixin {
    @Inject(method = "getVehicleOffsetFromPassenger", at = @At("HEAD"), cancellable = true)
    private static void portalmountfix$seatOffset(Entity vehicle, Entity rider, CallbackInfoReturnable<Vec3> cir) {
        var seat = SeatOffset.current();
        if (seat != null && seat.rider() == rider && seat.vehicleId().equals(vehicle.getUUID())) {
            cir.setReturnValue(seat.offset());
        }
    }
}
