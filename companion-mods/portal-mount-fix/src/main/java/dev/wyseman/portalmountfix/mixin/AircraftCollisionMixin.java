package dev.wyseman.portalmountfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wyseman.portalmountfix.PortalLoadingStop;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "immersive_aircraft.entity.VehicleEntity", remap = false)
public abstract class AircraftCollisionMixin implements PortalLoadingStop {
    @Unique private Vec3 portalmountfix$blocked;

    @Inject(method = "move", at = @At("HEAD"))
    private void portalmountfix$beginMove(MoverType type, Vec3 movement, CallbackInfo ci) {
        portalmountfix$blocked = null;
    }

    @Override
    public void portalmountfix$recordStop(Vec3 attempted, Vec3 allowed) {
        portalmountfix$blocked = attempted.subtract(allowed);
    }

    // Aircraft computes crash severity from the distance between predicted and actual
    // positions. Ignore a discrepancy only if IP's loading stop explains the entire vector.
    @WrapOperation(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
    private double portalmountfix$impactDistance(Vec3 predicted, Vec3 actual, Operation<Double> original) {
        if (portalmountfix$blocked != null
            && predicted.subtract(actual).distanceToSqr(portalmountfix$blocked) < 1.0e-12) {
            return 0.0;
        }
        return original.call(predicted, actual);
    }
}
