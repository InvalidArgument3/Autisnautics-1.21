package dev.wyseman.walkerswimfix.mixin;

import dev.autisnautics.octolegs.content.controls.LegControlsBlockEntity;
import dev.letitwalk.content.WalkerCoreBlockEntity;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.wyseman.walkerswimfix.OctoPilotAccess;
import dev.wyseman.walkerswimfix.WalkerSwimFix;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.compat.sable_integration.IPSableBridge;
import qouteall.imm_ptl.core.compat.sable_integration.IPShipPortalTraversalImpl;
import qouteall.imm_ptl.core.compat.sable_integration.IPShipRagdollGuard;
import qouteall.imm_ptl.core.portal.Portal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mixin(value = IPShipPortalTraversalImpl.class, remap = false)
public abstract class IPShipPortalTraversalImplMixin {
    @Unique
    private static final Logger WALKERSWIMFIX_PORTAL_LOG = LoggerFactory.getLogger("walkerswimfix");

    @Shadow
    private static Map<UUID, Long> LAST_MOVE_TICK;

    @Shadow
    private static List<Portal> overlappingPortals(ServerLevel level, AABB aabb, java.util.function.Predicate<Portal> wanted) {
        return List.of();
    }

    @Shadow
    private static void moveThroughPortal(
        ServerLevel fromLevel,
        ServerLevel toLevel,
        ServerSubLevel ship,
        Portal portal,
        long tick
    ) {}

    @Inject(method = "considerShip", at = @At("HEAD"), cancellable = true)
    private static void walkerswimfix$transitionWithPilot(
        MinecraftServer server,
        ServerLevel fromLevel,
        ServerSubLevel ship,
        long tick,
        java.util.function.Predicate<Portal> wanted,
        CallbackInfo ci
    ) {
        if (server == null || fromLevel == null || ship == null || IPShipRagdollGuard.isRagdollSubLevel(ship)) {
            return;
        }
        if (qouteall.imm_ptl.core.compat.sable_integration.IPPymCompat.isHeldBuild(ship) || qouteall.imm_ptl.core.compat.sable_integration.IPPymCompat.isResizing(ship)) return;
        UUID shipId = ship.getUniqueId();
        Long last = LAST_MOVE_TICK.get(shipId);
        if (last != null && tick - last < 100L) {
            return;
        }

        List<ServerPlayer> crossDimPilots = null;
        for (BlockEntitySubLevelActor actor : ship.getPlot().getBlockEntityActors()) {
            UUID pilotId = null;
            if (actor instanceof LegControlsBlockEntity) {
                pilotId = ((OctoPilotAccess) actor).walkerswimfix$getDriver();
            } else if (actor instanceof WalkerCoreBlockEntity core) {
                pilotId = WalkerSwimFix.getActivePilot(core);
            }
            if (pilotId == null) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(pilotId);
            if (player != null && player.isAlive() && !player.isDeadOrDying() && player.level() != fromLevel) {
                if (crossDimPilots == null) {
                    crossDimPilots = new ArrayList<>(2);
                }
                crossDimPilots.add(player);
            }
        }
        if (crossDimPilots == null || crossDimPilots.isEmpty()) {
            return;
        }

        AABB aabb = IPSableBridge.worldAabb(ship).inflate(1.0);
        double volume = aabb.getXsize() * aabb.getYsize() * aabb.getZsize();
        if (volume > 2_000_000.0) {
            return;
        }
        List<Portal> overlapping = overlappingPortals(fromLevel, aabb, wanted);
        if (overlapping.isEmpty()) {
            return;
        }

        for (ServerPlayer pilot : crossDimPilots) {
            for (Portal portal : overlapping) {
                if (portal != null && pilot.level().dimension().equals(portal.getDestDim())) {
                    ServerLevel toLevel = server.getLevel(portal.getDestDim());
                    if (toLevel != null) {
                        WALKERSWIMFIX_PORTAL_LOG.info(
                            "[walkerswimfix] Pilot {} crossed portal to {}; moving ship {} immediately",
                            pilot.getScoreboardName(), portal.getDestDim().location(), shipId
                        );
                        moveThroughPortal(fromLevel, toLevel, ship, portal, tick);
                        ci.cancel();
                        return;
                    }
                }
            }
        }
    }
}
