package dev.wyseman.autisnauticsrifts;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.GlobalPortalStorage;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackEntry;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackInfo;

public final class StackMaintenance {
    private static final Logger LOG = LogUtils.getLogger();
    private static DimStackInfo expected;
    private static boolean paused;

    private StackMaintenance() {}

    private static Path marker(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("autisnautics-stack-disabled");
    }

    public static void command(ServerPlayer player, boolean enabled) {
        MinecraftServer server = player.getServer();
        if (server == null || !server.isDedicatedServer()) return;
        LOG.info("Dimension stack {} by {} ({})", enabled ? "applied" : "removed",
            player.getGameProfile().getName(), player.getUUID());
        paused = !enabled;
        try {
            if (enabled) Files.deleteIfExists(marker(server));
            else Files.writeString(marker(server), player.getUUID().toString());
        } catch (IOException e) {
            LOG.error("Could not persist dimension stack maintenance state", e);
        }
        if (enabled) audit(server);
    }

    static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        if (!server.isDedicatedServer()) return;
        for (ServerLevel level : server.getAllLevels()) {
            GlobalPortalStorage.get(level).clearAbnormalPortals(server);
        }
        paused = Files.exists(marker(server));
        expected = null;
        try (var reader = new InputStreamReader(StackMaintenance.class.getResourceAsStream(
                "/autisnautics-dimension-stack.json"), StandardCharsets.UTF_8)) {
            var preset = JsonParser.parseReader(reader).getAsJsonObject().get("dimStackPreset");
            expected = new Gson().fromJson(preset, DimStackInfo.class);
        } catch (IOException | RuntimeException e) {
            LOG.error("Cannot load bundled dimension stack", e);
            return;
        }
        if (paused) LOG.info("Dimension stack maintenance paused by administrator");
        else audit(server);
    }

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.isDedicatedServer() && !paused && server.getTickCount() % 1200 == 0) audit(server);
    }

    private static void audit(MinecraftServer server) {
        if (expected == null) return;
        for (int i = 1; i < expected.entries.size(); i++) {
            var upper = expected.entries.get(i - 1);
            var lower = expected.entries.get(i);
            try {
                reconcile(server, upper, lower);
            } catch (RuntimeException e) {
                LOG.error("Cannot check stack link {} to {}", upper.dimensionIdStr, lower.dimensionIdStr, e);
            }
        }
    }

    private record Inspection(StackFace.Action action, Portal portal) {}

    private static Inspection inspect(ServerLevel level, StackFace face, int normal) {
        Portal found = null;
        StackFace.Existing existing = null;
        for (Portal portal : GlobalPortalStorage.getGlobalPortals(level)) {
            if (portal.getNormal().y * normal > 0.99
                    && (portal instanceof VerticalConnectingPortal || portal.getY() == face.origin())) {
                if (found != null || !(portal instanceof VerticalConnectingPortal)) {
                    return new Inspection(StackFace.Action.CONFLICT, portal);
                }
                found = portal;
                existing = new StackFace.Existing(portal.dimensionTo.location().toString(),
                    portal.getY(), portal.getDestination().y);
            }
        }
        return new Inspection(face.check(existing), found);
    }

    private static void reconcile(MinecraftServer server, DimStackEntry upper, DimStackEntry lower) {
        var top = server.getLevel(upper.getDimension());
        var bottom = server.getLevel(lower.getDimension());
        if (top == null || bottom == null) {
            LOG.warn("Missing level for stack link {} to {}", upper.dimensionIdStr, lower.dimensionIdStr);
            return;
        }
        var down = inspect(top, new StackFace(upper.dimensionIdStr, upper.bottomY,
            lower.dimensionIdStr, lower.topY), 1);
        var up = inspect(bottom, new StackFace(lower.dimensionIdStr, lower.topY,
            upper.dimensionIdStr, upper.bottomY), -1);
        if (down.action == StackFace.Action.CONFLICT || up.action == StackFace.Action.CONFLICT) {
            LOG.warn("Leaving conflicting stack link unchanged: {} / {}", down.portal, up.portal);
            return;
        }
        if (down.action == StackFace.Action.KEEP && up.action == StackFace.Action.KEEP) return;
        LOG.warn("Repairing stack {} -> {} (down {}, up {})", upper.dimensionIdStr, lower.dimensionIdStr,
            down.action, up.action);
        if (down.action == StackFace.Action.MOVE) {
            down.portal.setDestination(down.portal.getDestination().with(Direction.Axis.Y, lower.topY));
            GlobalPortalStorage.get(top).onDataChanged();
        }
        if (up.action == StackFace.Action.MOVE) {
            up.portal.setOriginPos(up.portal.position().with(Direction.Axis.Y, lower.topY));
            GlobalPortalStorage.get(bottom).onDataChanged();
        }
        if (down.action == StackFace.Action.ADD || up.action == StackFace.Action.ADD) {
            // IP registers the two directions independently. Never duplicate the surviving half.
            var a = upper.copy();
            var b = lower.copy();
            a.connectsNext = down.action == StackFace.Action.ADD;
            b.connectsPrevious = up.action == StackFace.Action.ADD;
            DimStackInfo.createConnectionBetween(a, b, expected.gravityTransform);
        }
    }
}
