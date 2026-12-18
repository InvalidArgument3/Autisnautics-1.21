package dev.wyseman.portalmountfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wyseman.portalmountfix.CobblemonPortalBridge;
import dev.wyseman.portalmountfix.PortalMountFixMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;

@Mixin(value = ServerTeleportationManager.class, remap = false)
public abstract class ServerTeleportationManagerMixin {
    /**
     * Re-binds live Cobblemon Pokemon state onto the destination PokemonEntity right after
     * its entity ID is copied and BEFORE oldVehicle.remove(CHANGED_DIMENSION) runs, so
     * Cobblemon does not recall the mount into its Pokeball during portal traversal.
     */
    @WrapOperation(
        method = "teleportVehicleAcrossDimensions",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;setId(I)V"
        )
    )
    private void portalmountfix$preservePokemonAcrossDimensions(
        Entity newVehicle,
        int id,
        Operation<Void> original,
        @Local(argsOnly = true) Entity oldVehicle
    ) {
        original.call(newVehicle, id);
        CobblemonPortalBridge.transferLivePokemon(oldVehicle, newVehicle);
    }

    /**
     * Immersive Portals calls ip_startRidingWithoutTeleportRequest() which skips sending
     * ClientboundSetPassengersPacket after spawning the cloned vehicle in the destination
     * dimension. Explicitly resync passengers so Immersive Aircraft, Cobblemon mounts, and
     * all other vehicles stay mounted on the client.
     */
    @Inject(method = "changePlayerDimension", at = @At("RETURN"))
    private void portalmountfix$resyncPassengersAfterDimensionChange(
        ServerPlayer player,
        ServerLevel fromWorld,
        ServerLevel toWorld,
        Vec3 newEyePos,
        CallbackInfo ci
    ) {
        Entity vehicle = player.getVehicle();
        if (vehicle != null && !vehicle.isRemoved()) {
            PortalMountFixMod.schedulePassengerSync(player, vehicle);
        }
    }
}
