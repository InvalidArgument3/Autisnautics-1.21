package dev.wyseman.resizesmoke;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Runs the addons' bundled tests only in the disposable compatibility instance. */
public final class WalkerSmoke {
    private static int ticks;
    private static MultipleTestTracker tracker;
    private static boolean reported;
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) throws Exception {
        if (++ticks == 220) {
            for (String name : new String[] {
                "dev.walkerpistons.gametest.PistonGameTests",
                "dev.walkerpistons.gametest.WalkerGameTests",
                "dev.walkerpistons.gametest.WirelessGameTests",
                "dev.walkerpistons.gametest.CopycatGameTests",
                "dev.walkerpistons.DynamicPistonGameTests",
                "dev.walkerconvoys.convoy.ConvoyGameTests"}) {
                GameTestRegistry.register(Class.forName(name));
            }
            var level=event.getServer().overworld();
            var infos=GameTestRegistry.getAllTestFunctions().stream()
                .filter(f -> f.structureName().startsWith("walkerpistons:") || f.structureName().startsWith("walkerconvoys:"))
                .map(f -> new GameTestInfo(f, Rotation.NONE, level, RetryOptions.noRetries())).toList();
            tracker=new MultipleTestTracker(infos);
            tracker.addFailureListener(info -> LogUtils.getLogger().error("WALKER_SMOKE FAIL: {}",info.getTestName(),info.getError()));
            var runner=GameTestRunner.Builder.fromInfo(infos,level)
                .newStructureSpawner(new StructureGridSpawner(new BlockPos(0,200,0),8,false)).build();
            runner.start();
            LogUtils.getLogger().info("WALKER_SMOKE START: {} bundled addon tests", infos.size());
        }
        // Production Minecraft doesn't tick the GameTest system automatically.
        if (tracker != null && !reported) {
            GameTestTicker.SINGLETON.tick();
            if (tracker.isDone()) {
                reported=true;
                if(tracker.getFailedRequiredCount()+tracker.getFailedOptionalCount()>0)
                    throw new AssertionError("WALKER_SMOKE FAIL: "+tracker);
                LogUtils.getLogger().info("WALKER_SMOKE PASS: {} bundled addon tests; Java {}",tracker.getTotalCount(),System.getProperty("java.version"));
            }
        }
    }
}
