package dev.wyseman.walkerswimfix.mixin;

import com.mojang.logging.LogUtils;
import dev.letitwalk.content.WalkerCoreBlockEntity;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.wyseman.walkerswimfix.OctoPilotAccess;
import dev.wyseman.walkerswimfix.WalkerSwimFix;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.portal.Portal;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(targets = "qouteall.imm_ptl.core.compat.sable_straddle.IPStraddleController", remap = false)
public abstract class IPStraddleControllerMixin {
    @Unique
    private static final Logger walkerswimfix$LOGGER = LogUtils.getLogger();

    @Unique
    private static final Map<UUID, Long> walkerswimfix$LAST_HANDOFF = new ConcurrentHashMap<>();

    @Unique
    private static final long walkerswimfix$COOLDOWN_TICKS = 40L;

    @Unique
    private static Constructor<?> walkerswimfix$handoffCtor;

    @Unique
    private static boolean walkerswimfix$handoffCtorFailed = false;

    @Shadow
    private static List<Portal> nearbyPortals(ServerLevel level, ServerSubLevel ship, AABB bounds) {
        throw new AssertionError();
    }

    @Shadow
    private static String refusalReason(ServerSubLevel ship, ServerLevel level, Portal portal, long tick) {
        throw new AssertionError();
    }

    @Shadow
    private static Set<UUID> crossingGroup(ServerLevel level, ServerSubLevel ship, Portal portal, boolean[] hasJoints) {
        throw new AssertionError();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "considerShip", at = @At("HEAD"), cancellable = true)
    private static void walkerswimfix$onConsiderShip(
        ServerLevel level,
        ServerSubLevel ship,
        long tick,
        Set activeSessions,
        List handoffs,
        int arrivalHop,
        CallbackInfo ci
    ) {
        if (arrivalHop > 0 || qouteall.imm_ptl.core.compat.sable_integration.IPPymCompat.isHeldBuild(ship) || qouteall.imm_ptl.core.compat.sable_integration.IPPymCompat.isResizing(ship)) return;
        UUID shipId = ship.getUniqueId();
        Long last = walkerswimfix$LAST_HANDOFF.get(shipId);
        if (last != null) {
            if (tick >= last && tick - last < walkerswimfix$COOLDOWN_TICKS) {
                ci.cancel();
                return;
            }
            if (tick < last || tick - last >= walkerswimfix$COOLDOWN_TICKS) {
                walkerswimfix$LAST_HANDOFF.remove(shipId, last);
            }
        }

        BoundingBox3ic box = ship.getPlot().getBoundingBox();
        if (box == BoundingBox3i.EMPTY) {
            return;
        }

        ServerPlayer pilot = walkerswimfix$findActivePilot(level, ship);
        if (pilot == null || pilot.serverLevel() == level) {
            return;
        }

        AABB worldBounds = walkerswimfix$getShipWorldAABB(ship, box);
        List<Portal> portals = nearbyPortals(level, ship, worldBounds.inflate(8.0));
        if (portals.isEmpty()) {
            return;
        }

        for (Portal portal : portals) {
            if (!portal.getDestDim().equals(pilot.level().dimension())) {
                continue;
            }
            if (refusalReason(ship, level, portal, tick) != null) {
                continue;
            }
            Set<UUID> groupIds = crossingGroup(level, ship, portal, new boolean[1]);
            List<ServerSubLevel> groupShips = new ArrayList<>();
            groupShips.add(ship);
            ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
            boolean groupBlocked = false;
            if (container != null && groupIds.size() > 1) {
                for (UUID memberId : groupIds) {
                    if (memberId.equals(shipId)) {
                        continue;
                    }
                    SubLevel memberSub = container.getSubLevel(memberId);
                    if (!(memberSub instanceof ServerSubLevel memberServerSub) || memberServerSub.isRemoved()) {
                        continue;
                    }
                    if (refusalReason(memberServerSub, level, portal, tick) != null) {
                        groupBlocked = true;
                        break;
                    }
                    groupShips.add(memberServerSub);
                }
            }
            if (groupBlocked) {
                continue;
            }

            List<Object> queued = new ArrayList<>(groupShips.size());
            for (ServerSubLevel member : groupShips) {
                Object handoff = walkerswimfix$newHandoff(member, level, portal);
                if (handoff == null) {
                    queued.clear();
                    break;
                }
                queued.add(handoff);
            }
            if (!queued.isEmpty()) {
                handoffs.addAll(queued);
                for (ServerSubLevel member : groupShips) {
                    walkerswimfix$LAST_HANDOFF.put(member.getUniqueId(), tick);
                }
                walkerswimfix$LOGGER.info(
                    "[walkerswimfix] Pilot {} crossed {} -> {}; triggering immediate IPStraddle handoff for ship {} (group size {})",
                    pilot.getScoreboardName(),
                    level.dimension().location(),
                    pilot.level().dimension().location(),
                    shipId,
                    groupShips.size()
                );
                ci.cancel();
                return;
            }
        }
    }

    @Unique
    private static ServerPlayer walkerswimfix$findActivePilot(ServerLevel level, ServerSubLevel ship) {
        if (level.getServer() == null) {
            return null;
        }
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            LevelChunk chunk = holder.getChunk();
            if (chunk == null) continue;
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                UUID pilotId = null;
                if (be instanceof WalkerCoreBlockEntity core) {
                    pilotId = WalkerSwimFix.getActivePilot(core);
                } else if (be instanceof OctoPilotAccess access) {
                    pilotId = access.walkerswimfix$getDriver();
                }
                if (pilotId != null) {
                    ServerPlayer player = level.getServer().getPlayerList().getPlayer(pilotId);
                    if (player != null) {
                        return player;
                    }
                }
            }
        }
        return null;
    }

    @Unique
    private static AABB walkerswimfix$getShipWorldAABB(ServerSubLevel ship, BoundingBox3ic box) {
        Pose3dc pose = ship.logicalPose();
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        double[] xs = { box.minX(), box.maxX() + 1.0 };
        double[] ys = { box.minY(), box.maxY() + 1.0 };
        double[] zs = { box.minZ(), box.maxZ() + 1.0 };
        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    Vec3 p = pose.transformPosition(new Vec3(x, y, z));
                    if (p.x < minX) minX = p.x;
                    if (p.y < minY) minY = p.y;
                    if (p.z < minZ) minZ = p.z;
                    if (p.x > maxX) maxX = p.x;
                    if (p.y > maxY) maxY = p.y;
                    if (p.z > maxZ) maxZ = p.z;
                }
            }
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Unique
    private static Object walkerswimfix$newHandoff(ServerSubLevel ship, ServerLevel level, Portal portal) {
        if (walkerswimfix$handoffCtorFailed) {
            return null;
        }
        try {
            if (walkerswimfix$handoffCtor == null) {
                Class<?> handoffClass = Class.forName(
                    "qouteall.imm_ptl.core.compat.sable_straddle.IPStraddleController$Handoff"
                );
                Constructor<?> ctor = handoffClass.getDeclaredConstructor(
                    ServerSubLevel.class,
                    ServerLevel.class,
                    Portal.class
                );
                ctor.setAccessible(true);
                walkerswimfix$handoffCtor = ctor;
            }
            return walkerswimfix$handoffCtor.newInstance(ship, level, portal);
        } catch (Throwable t) {
            walkerswimfix$handoffCtorFailed = true;
            walkerswimfix$LOGGER.error("[walkerswimfix] Failed to construct IPStraddleController$Handoff", t);
            return null;
        }
    }
}
