package dev.wyseman.portalmountfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wyseman.portalmountfix.MountTest;
import immersive_aircraft.cobalt.network.Message;
import immersive_aircraft.entity.VehicleEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** GameTest only. Run the aircraft's client impact calculation and deliver its packet locally. */
@Mixin(value = VehicleEntity.class, remap = false)
public abstract class AircraftLoopbackMixin {
    @WrapOperation(method = "move", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/Level;isClientSide:Z"))
    private boolean testClientCollision(Level level, Operation<Boolean> original) {
        return (Object) this == MountTest.loopbackPlane || original.call(level);
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE",
        target = "Limmersive_aircraft/cobalt/network/NetworkHandler;sendToServer(Limmersive_aircraft/cobalt/network/Message;)V"))
    private void testCollisionPacket(Message message, Operation<Void> original) {
        var plane = (VehicleEntity) (Object) this;
        if (plane == MountTest.loopbackPlane) {
            message.receiveServer((ServerPlayer) plane.getControllingPassenger());
        } else {
            original.call(message);
        }
    }
}
