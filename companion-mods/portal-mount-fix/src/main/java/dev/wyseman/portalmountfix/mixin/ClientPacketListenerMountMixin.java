package dev.wyseman.portalmountfix.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When Immersive Portals moves a player's ridden vehicle across dimensions on the client
 * and the server's ClientboundAddEntityPacket for the cloned destination vehicle arrives
 * with the same entity ID, vanilla ClientLevel.addEntity() replaces the client vehicle
 * instance with a fresh passenger-less entity, unmounting the local player.
 * <p>
 * Preserving the riding link across that same-ID replacement keeps Immersive Aircraft,
 * Cobblemon mounts, and all other vehicles seamlessly mounted with zero flicker.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMountMixin {
    @Shadow
    private ClientLevel level;

    @Unique
    private int portalmountfix$preservedVehicleId = -1;

    @Inject(method = "handleAddEntity", at = @At("HEAD"))
    private void portalmountfix$captureMountedVehicle(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        this.portalmountfix$preservedVehicleId = -1;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || this.level == null) {
            return;
        }
        Entity currentVehicle = mc.player.getVehicle();
        if (currentVehicle != null && currentVehicle.getId() == packet.getId()
            && currentVehicle.level() == this.level) {
            this.portalmountfix$preservedVehicleId = packet.getId();
        }
    }

    @Inject(method = "handleAddEntity", at = @At("TAIL"))
    private void portalmountfix$reattachMountedVehicle(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        int vehicleId = this.portalmountfix$preservedVehicleId;
        this.portalmountfix$preservedVehicleId = -1;
        if (vehicleId < 0 || this.level == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Entity replacement = this.level.getEntity(vehicleId);
        if (replacement != null && replacement != mc.player && mc.player.getVehicle() != replacement) {
            mc.player.startRiding(replacement, true);
        }
    }
}
