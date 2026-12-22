package dev.wyseman.resizesmoke;
import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import qouteall.imm_ptl.core.compat.sable_integration.*;
/** Test-only: spring and assembled swivel-bearing round trips in a disposable world. */
public final class JointSmoke {
    static int ticks; static volatile boolean done; static UUID a,b,base,rotor; static BlockPos pa,pb,pc;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError("JOINT_SMOKE FAIL: "+why);}
    static Object call(Object o,String name,Class<?>[] types,Object... args)throws Exception{return o.getClass().getMethod(name,types).invoke(o,args);}
    static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static ServerSubLevel ship(ServerLevel l,UUID id){return MechanicsSmoke.ship(l,id);}
    static ServerSubLevel spawn(ServerLevel l,String block,String name,int x)throws Exception{
        var command=l.getServer().createCommandSourceStack().withLevel(l).withPosition(new Vec3(x,101,128));
        l.getServer().getCommands().getDispatcher().execute("sable spawn block "+block+" "+name,command);
        return SubLevelContainer.getContainer(l).getAllSubLevels().stream().filter(s->name.equals(s.getName())).findFirst().orElseThrow();
    }
    static void verify(ServerLevel l)throws Exception{
        var sa=l.getBlockEntity(pa);var sb=l.getBlockEntity(pb);check(sa!=null&&sb!=null,"spring endpoints survive");
        check(call(sa,"getPairedSpring",new Class<?>[0])==sb && call(sb,"getPairedSpring",new Class<?>[0])==sa,"spring reciprocal positions");
        check(call(sa,"getPartnerSubLevelID",new Class<?>[0]).equals(b)&&call(sb,"getPartnerSubLevelID",new Class<?>[0]).equals(a),"spring partner UUIDs");
        check(field(sa,"forceTotal")!=null&&field(sa,"partnerForceTotal")!=null,"spring physics applies to both ships");
        check(IPShipJoints.connected(ship(l,a)).contains(b),"spring dependency follows partner");
        var bearing=l.getBlockEntity(pc);check(bearing!=null&&(Boolean)call(bearing,"isAssembled",new Class<?>[0]),"swivel remains assembled");
        check(call(bearing,"getSubLevelID",new Class<?>[0]).equals(rotor),"rotor identity preserved");
        BlockPos plate=(BlockPos)call(bearing,"getPlatePos",new Class<?>[0]);check(l.getBlockEntity(plate)!=null,"relocated rotor plate exists");
        var handle=(PhysicsConstraintHandle)field(bearing,"handle");check(handle!=null&&handle.isValid(),"swivel physics constraint live");
        check(IPShipJoints.partners(ship(l,base)).contains(rotor),"swivel joins base and rotor");
        for(UUID id:List.of(a,b,base,rotor)){var pos=ship(l,id).logicalPose().position();check(Double.isFinite(pos.x())&&Double.isFinite(pos.y())&&Double.isFinite(pos.z()),"finite ship pose");}
        LogUtils.getLogger().info("JOINT_SMOKE VERIFY PASS {}: spring reciprocal links/forces, assembled swivel/rotor/live constraint",l.dimension().location());
    }
    static void move(ServerLevel from,ServerLevel to)throws Exception{
        Map<UUID,BlockPos> shifts=new HashMap<>();Set<UUID> travelling=Set.of(a,b,base,rotor);
        for(UUID id:List.of(a,b,base,rotor)){
            var sub=ship(from,id);var p=sub.logicalPose().position();
            var moved=IPSableBridge.moveThroughPortal(sub,from,to,new Vec3(p.x(),p.y(),p.z()),null,null,travelling);check(moved!=null,"ship transfer "+id);shifts.put(id,moved.shift());
        }
        IPShipJoints.shiftLoadedJoints(to,shifts);pa=pa.offset(shifts.get(a));pb=pb.offset(shifts.get(b));pc=pc.offset(shifts.get(base));
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e)throws Exception{
        var server=e.getServer();if(done||server.getPlayerList().getPlayers().isEmpty())return;var src=server.overworld();var dst=server.getLevel(Level.NETHER);++ticks;
        if(ticks==1){
            for(var l:List.of(src,dst)){l.setChunkForced(8,8,true);for(int x=120;x<144;x++)for(int z=120;z<140;z++)l.setBlockAndUpdate(new BlockPos(x,99,z),Blocks.STONE.defaultBlockState());}
            var aa=spawn(src,"minecraft:stone","spring_a",125);var bb=spawn(src,"minecraft:stone","spring_b",128);var cc=spawn(src,"simulated:swivel_bearing","swivel_base",136);
            a=aa.getUniqueId();b=bb.getUniqueId();base=cc.getUniqueId();pa=aa.getPlot().getCenterBlock().above();pb=bb.getPlot().getCenterBlock().above();pc=cc.getPlot().getCenterBlock();
            MechanicsSmoke.block(src,pa,"spring");MechanicsSmoke.block(src,pb,"spring");
            src.setBlockAndUpdate(pa,src.getBlockState(pa).setValue(BlockStateProperties.FACING,Direction.EAST));src.setBlockAndUpdate(pb,src.getBlockState(pb).setValue(BlockStateProperties.FACING,Direction.WEST));
            var sa=src.getBlockEntity(pa);var sb=src.getBlockEntity(pb);call(sa,"setPartnerPos",new Class<?>[]{BlockPos.class,UUID.class},pb,b);call(sb,"setPartnerPos",new Class<?>[]{BlockPos.class,UUID.class},pa,a);
            call(sa,"setController",new Class<?>[]{boolean.class},true);call(sb,"setController",new Class<?>[]{boolean.class},false);
            call(sa,"setDesiredLength",new Class<?>[]{double.class},3.75);call(sb,"setDesiredLength",new Class<?>[]{double.class},3.75);
            src.setBlockAndUpdate(pc,src.getBlockState(pc).setValue(BlockStateProperties.FACING,Direction.UP));src.setBlockAndUpdate(pc.above(),Blocks.STONE.defaultBlockState());
            LogUtils.getLogger().info("JOINT_SMOKE START Java {}",System.getProperty("java.version"));
        }
        if(ticks==20){var bearing=src.getBlockEntity(pc);call(bearing,"assemble",new Class<?>[0]);rotor=(UUID)call(bearing,"getSubLevelID",new Class<?>[0]);check(rotor!=null,"bearing assembles rotor: "+call(bearing,"getLastAssemblyException",new Class<?>[0]));}
        if(ticks==80){verify(src);move(src,dst);}
        if(ticks==120){verify(dst);move(dst,src);}
        if(ticks==160){verify(src);done=true;LogUtils.getLogger().info("JOINT_SMOKE PASS: spring and swivel-bearing physics round trip; Java {}",System.getProperty("java.version"));}
    }
}
