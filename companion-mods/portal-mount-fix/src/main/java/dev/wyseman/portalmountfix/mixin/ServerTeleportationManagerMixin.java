package dev.wyseman.portalmountfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wyseman.portalmountfix.CobblemonPortalBridge;
import dev.wyseman.portalmountfix.PassengerTransfer;
import dev.wyseman.portalmountfix.PortalMountFixMod;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;

import java.util.UUID;

@Mixin(value = ServerTeleportationManager.class, remap = false)
public abstract class ServerTeleportationManagerMixin {
    // Other riders can send their own crossing packet after the whole group has already
    // arrived. IP skips its dimension check for mounted players.
    @Inject(method = "onPlayerTeleportedInClient", at = @At("HEAD"), cancellable = true)
    private void portalmountfix$ignoreStaleCrossing(ServerPlayer player, ResourceKey<Level> source,
                                                    Vec3 eye, UUID portal, CallbackInfo ci) {
        if (player.isPassenger() && player.level().dimension() != source) ci.cancel();
    }

    // IP normally short-circuits validation for a mounted player. Moving the entire
    // group must still respect player-specific portal permissions.
    @Inject(method = "validatePlayerTeleportationAndGetReason", at = @At("RETURN"), cancellable = true)
    private void portalmountfix$checkRiders(ServerPlayer player, ResourceKey<Level> source, Vec3 feet,
                                           Portal portal, CallbackInfoReturnable<String> cir) {
        if (cir.getReturnValue() != null || !player.isPassenger()) return;
        if (player.getRootVehicle().getSelfAndPassengers().anyMatch(
                e -> e instanceof ServerPlayer && !portal.canTeleportEntity(e))) {
            cir.setReturnValue("a rider cannot use this portal");
        }
    }

    @WrapMethod(method = "teleportPlayer")
    private void portalmountfix$transfer(ServerPlayer player, ResourceKey<Level> target, Vec3 eye,
                                        Operation<Void> original) {
        PassengerTransfer.transfer((ServerTeleportationManager) (Object) this, player, target,
            () -> original.call(player, target, eye));
    }

    @WrapMethod(method = "forceTeleportPlayer(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/phys/Vec3;Z)V")
    private void portalmountfix$rescue(ServerPlayer player, ResourceKey<Level> target, Vec3 feet,
                                      boolean sendPacket, Operation<Void> original) {
        PassengerTransfer.transfer((ServerTeleportationManager) (Object) this, player, target,
            () -> original.call(player, target, feet, sendPacket));
    }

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
