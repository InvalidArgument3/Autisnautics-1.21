package dev.wyseman.cobblemonsablecompat.mixin;

import dev.ryanhcode.sable.Sable;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Mirrors Sable's ServerGamePacketListenerImplMixin for handleMoveVehicle() so players riding
 * Cobblemon (or other mounts) on moving Sable sublevels are not falsely snapped back by the
 * vanilla "moved too quickly" vehicle check.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerVehicleMixin extends ServerCommonPacketListenerImpl {

    @Shadow
    public ServerPlayer player;

    protected ServerGamePacketListenerVehicleMixin(MinecraftServer server, Connection connection, CommonListenerCookie cookie) {
        super(server, connection, cookie);
    }

    @Redirect(
        method = "handleMoveVehicle",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;isSingleplayerOwner()Z"
        )
    )
    private boolean cobblemonSable$allowVehicleMoveOnSubLevel(ServerGamePacketListenerImpl instance) {
        if (this.player != null) {
            Entity vehicle = this.player.getRootVehicle();
            if (Sable.HELPER.getTrackingSubLevel(vehicle) != null
                    || Sable.HELPER.getTrackingSubLevel(this.player) != null) {
                return true;
            }
        }
        return this.isSingleplayerOwner();
    }
}
