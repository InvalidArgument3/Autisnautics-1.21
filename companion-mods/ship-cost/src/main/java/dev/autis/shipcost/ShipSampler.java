package dev.autis.shipcost;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Watches every loaded ship for a short window. Reads only; holds no ships once finished. */
final class ShipSampler {
    static final int MIN_TICKS = 40;
    /** Stop here even if some ships have not been scanned. */
    private static final int MAX_TICKS = 200;
    private static final long SCAN_NANOS_PER_TICK = 2_000_000;

    record Result(List<ShipStats> ships, int ticks, double physicsMsPerTick, int unloaded) {}

    private static final class Tracked {
        final ServerSubLevel ship;
        final ServerSubLevelContainer container;
        final Vector3d position;
        final Quaterniond rotation;
        double travelled;
        int awakeTicks;
        TouchScan scan;

        Tracked(ServerSubLevel ship, ServerSubLevelContainer container) {
            this.ship = ship;
            this.container = container;
            this.position = new Vector3d(ship.logicalPose().position());
            this.rotation = new Quaterniond(ship.logicalPose().orientation());
        }

        void observe() {
            var pose = ship.logicalPose();
            if (!position.equals(pose.position()) || !rotation.equals(pose.orientation())) awakeTicks++;
            travelled += position.distance(pose.position());
            position.set(pose.position());
            rotation.set(pose.orientation());
        }
    }

    private final List<Tracked> tracked = new ArrayList<>();
    private final Consumer<Result> whenDone;
    private int ticks;
    private int nextScan;
    private int unloaded;

    ShipSampler(MinecraftServer server, Consumer<Result> whenDone) {
        this.whenDone = whenDone;
        for (ServerLevel level : server.getAllLevels()) {
            ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null) continue;
            for (ServerSubLevel ship : container.getAllSubLevels()) {
                if (!ship.isRemoved()) tracked.add(new Tracked(ship, container));
            }
        }
    }

    int shipCount() {
        return tracked.size();
    }

    /** @return true once the sample is finished and has been reported */
    boolean tick() {
        ticks++;
        for (int i = tracked.size() - 1; i >= 0; i--) {
            if (tracked.get(i).ship.isRemoved()) {
                tracked.remove(i);
                unloaded++;
                if (i < nextScan) nextScan--;
            } else {
                tracked.get(i).observe();
            }
        }

        long deadline = System.nanoTime() + SCAN_NANOS_PER_TICK;
        while (nextScan < tracked.size() && System.nanoTime() < deadline) {
            Tracked next = tracked.get(nextScan++);
            next.scan = TouchScan.of(next.ship, next.container);
        }

        if (ticks < MIN_TICKS || nextScan < tracked.size() && ticks < MAX_TICKS) return false;
        whenDone.accept(new Result(tracked.stream().map(this::stats).toList(), ticks,
                PhysicsTimer.nanos / 1e6 / ticks, unloaded));
        return true;
    }

    private ShipStats stats(Tracked t) {
        TouchScan scan = t.scan == null ? new TouchScan(0, 0, 0, 0, 0) : t.scan;
        String name = t.ship.getName();
        String id = t.ship.getUniqueId().toString();
        var mass = t.ship.getMassTracker();
        return new ShipStats(name == null || name.isBlank() ? id : name + " (" + id.substring(0, 8) + ")",
                t.container.getLevel().dimension().location().toString(),
                (int) Math.floor(t.position.x), (int) Math.floor(t.position.y), (int) Math.floor(t.position.z),
                scan.blocks(), mass == null ? 0 : mass.getMass(), t.awakeTicks, ticks, t.travelled / ticks * 20,
                scan.touching(), scan.againstShips(), scan.inLiquid(), scan.shipsTouched(), t.scan != null);
    }
}
