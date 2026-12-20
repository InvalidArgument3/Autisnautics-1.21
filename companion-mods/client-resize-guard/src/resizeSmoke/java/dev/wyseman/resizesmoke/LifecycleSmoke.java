package dev.wyseman.resizesmoke;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Disposable-world regression: pending split work must not tick a removed ship. */
public final class LifecycleSmoke {
    private static int ticks;
    private static ServerSubLevel ship;
    private static BlockPos center;
    private static ServerSubLevel liveShip;
    private static BlockPos liveCenter;
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) throws Exception {
        var server = event.getServer();
        var level = server.overworld();
        if (++ticks == 100) {
            level.setChunkForced(8, 8, true);
            var source = server.createCommandSourceStack().withLevel(level).withPosition(new Vec3(128, 100, 128));
            server.getCommands().getDispatcher().execute("sable spawn block minecraft:stone lifecycle_probe", source);
            ship = SubLevelContainer.getContainer(level).getAllSubLevels().stream()
                .filter(s -> "lifecycle_probe".equals(s.getName())).findFirst().orElseThrow();
            center = ship.getPlot().getCenterBlock();
            level.setBlockAndUpdate(center.west(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(center.east(), Blocks.STONE.defaultBlockState());
            server.getCommands().getDispatcher().execute("sable spawn block minecraft:stone live_split_probe",
                source.withPosition(new Vec3(144, 100, 128)));
            liveShip = SubLevelContainer.getContainer(level).getAllSubLevels().stream()
                .filter(s -> "live_split_probe".equals(s.getName())).findFirst().orElseThrow();
            liveCenter = liveShip.getPlot().getCenterBlock();
            level.setBlockAndUpdate(liveCenter.west(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(liveCenter.east(), Blocks.STONE.defaultBlockState());
        }
        if (ticks == 140) {
            level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
            ship.markRemoved();
            try {
                for (int i = 0; i < 100; i++) ship.tick();
            } catch (RuntimeException e) {
                LogUtils.getLogger().error("LIFECYCLE_SMOKE FAIL: removed ship ran pending split work", e);
                throw e;
            }
            var container = SubLevelContainer.getContainer(level);
            container.processSubLevelRemovals();
            if (container.getAllSubLevels().contains(ship)) throw new AssertionError("Removed ship retained");
            int before = container.getAllSubLevels().size();
            level.setBlockAndUpdate(liveCenter, Blocks.AIR.defaultBlockState());
            for (int i = 0; i < 100; i++) liveShip.tick();
            if (container.getAllSubLevels().size() <= before) throw new AssertionError("Active ship failed to split");
            LogUtils.getLogger().info("LIFECYCLE_SMOKE REMOVAL_AND_SPLIT_PASS");
        }
        if (ticks == 240) {
            var provider = Class.forName("qouteall.imm_ptl.core.compat.sable_physics.IPPhysicsPipelineProvider");
            if (!Boolean.TRUE.equals(provider.getMethod("isOwnBackendActive").invoke(null)))
                throw new AssertionError("IP shared physics backend is not active");
            LogUtils.getLogger().info("LIFECYCLE_SMOKE PASS: removed ship cleanup, active splitting, shared physics; Java {}", System.getProperty("java.version"));
            server.halt(false);
        }
    }
}
