package dev.wyseman.portalmountfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wyseman.portalmountfix.AircraftBridge;
import dev.wyseman.portalmountfix.CobblemonPortalBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMountMixin {
    /**
     * The local IP transfer moves the existing vehicle. Vanilla then replaces it with the
     * server clone, removing its rider. Only bridge that exact replacement on the game
     * thread, after packet dispatch has selected the destination level.
     */
    @WrapOperation(method = "handleAddEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;addEntity(Lnet/minecraft/world/entity/Entity;)V"))
    private void portalmountfix$replaceVehicle(ClientLevel level, Entity replacement, Operation<Void> original) {
        var player = Minecraft.getInstance().player;
        Entity old = player == null ? null : player.getVehicle();
        boolean sameVehicle = old != null && old != replacement && old.level() == level
            && player.level() == level && old.getId() == replacement.getId()
            && old.getType() == replacement.getType() && old.getUUID().equals(replacement.getUUID());

        var ride = sameVehicle ? CobblemonPortalBridge.captureRide(old) : null;
        original.call(level, replacement);
        if (sameVehicle && level.getEntity(replacement.getId()) == replacement
            && (player.getVehicle() == old || !player.isPassenger())) {
            AircraftBridge.transfer(old, replacement);
            if (player.startRiding(replacement, true) && ride != null) ride.accept(replacement);
        }
    }

    // Vanilla ejects every rider before applying even an identical passenger list.
    // Repeated syncs would reset Cobblemon's active flight controller each time.
    @Inject(method = "handleSetEntityPassengersPacket", cancellable = true, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;ejectPassengers()V"))
    private void portalmountfix$skipRedundantSync(ClientboundSetPassengersPacket packet, CallbackInfo ci,
                                                  @Local Entity vehicle) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getVehicle() != vehicle) return;
        var riders = vehicle.getPassengers();
        int[] incoming = packet.getPassengers();
        if (riders.size() != incoming.length) return;
        for (int i = 0; i < incoming.length; i++) {
            Entity rider = riders.get(i);
            if (rider.getId() != incoming[i] || rider.getVehicle() != vehicle
                || vehicle.level().getEntity(incoming[i]) != rider) return;
        }
        ci.cancel();
    }
}
