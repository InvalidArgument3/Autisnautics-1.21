package dev.wyseman.resizesmoke;
import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import qouteall.imm_ptl.core.compat.sable_integration.IPSableBridge;
import java.util.UUID;


public final class SableSmoke {
    private static int ticks;
    private static UUID id;
    private static BlockPos block = BlockPos.ZERO;
    private static void require(boolean ok,String why) { if(!ok)throw new AssertionError("SABLE_SMOKE FAIL: "+why); }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) throws Exception {
        var server=event.getServer();
        var src=server.overworld(); var dst=server.getLevel(Level.NETHER);
        if(++ticks==1) LogUtils.getLogger().info("SABLE_SMOKE START");
        if(ticks==100) {
            src.setChunkForced(8,8,true); dst.setChunkForced(8,8,true);
            var command=server.createCommandSourceStack().withLevel(src).withPosition(new Vec3(128,100,128));
            int result=server.getCommands().getDispatcher().execute("sable spawn block minecraft:stone compat_probe",command);
            require(result>0,"spawn command");
            var sub=SubLevelContainer.getContainer(src).getAllSubLevels().stream().filter(s->"compat_probe".equals(s.getName())).findFirst().orElseThrow();
            id=sub.getUniqueId();
            block=sub.getPlot().getCenterBlock();
            require(src.getBlockState(block).is(Blocks.STONE),"source block");
        }
        if(ticks==120 || ticks==160) {
            var from=ticks==120?src:dst; var to=ticks==120?dst:src;
            var sub=SubLevelContainer.getContainer(from).getAllSubLevels().stream().filter(s->s.getUniqueId().equals(id)).findFirst().orElseThrow();
            var moved=IPSableBridge.moveThroughPortal(sub,from,to,new Vec3(128,100,128),null);
            require(moved!=null,"cross-dimension bridge result");
            require(moved.sub().getUniqueId().equals(id),"ship UUID preserved");
            require(SubLevelContainer.getContainer(to).getAllSubLevels().stream().anyMatch(s->s.getUniqueId().equals(id)),"destination contains ship");
            block = block.offset(moved.shift());
            require(to.getBlockState(block).is(Blocks.STONE),"destination block at shifted plot coordinates " + block);
            LogUtils.getLogger().info("SABLE_SMOKE TRANSFER PASS {} -> {}",from.dimension().location(),to.dimension().location());
        }
        if(ticks==200) LogUtils.getLogger().info("SABLE_SMOKE PASS: real IP ship-transfer bridge roundtrip; Java {}",System.getProperty("java.version"));
    }
}
