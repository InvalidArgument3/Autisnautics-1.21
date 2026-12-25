package dev.wyseman.resizesmoke;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;
import qouteall.imm_ptl.core.compat.sable_integration.*;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.api.PortalAPI;

/** Disposable-world integration probe. Never ship in a player pack. */
public final class MechanicsSmoke {
    static int ticks; static volatile boolean done; static UUID a,b; static BlockPos pa,pb; static Portal portal;
    static IPSableBridge.Moved move(ServerSubLevel sub, ServerLevel from, ServerLevel to, Vec3 pos,
                                     org.joml.Quaterniond rotation, IPSableBridge.Velocity velocity, Set<UUID> group) {
        // Both supported bridges accept this flag. The legacy seven-argument overload defaults
        // to false and can carry the standing player back with the hull, invalidating the grip.
        return IPSableBridge.moveThroughPortal(sub, from, to, pos, rotation, velocity, group, true);
    }

    static void verifyGrip(ServerLevel level, BlockPos pos, UUID player, String stage) throws Exception {
        var handle = level.getBlockEntity(pos);
        check(handle != null, stage + " handle exists at " + pos);
        var players = handle.getClass().getDeclaredField("players");
        players.setAccessible(true);
        var grip = ((Map<?, ?>)players.get(handle)).get(player);
        check(grip != null, stage + " handle retains remote player");
        var joint = grip.getClass().getDeclaredField("constraintHandle");
        joint.setAccessible(true);
        var live = (dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle)joint.get(grip);
        check(live != null, stage + " handle creates a physical constraint");
        check(live.isValid(), stage + " handle physics constraint valid");
        LogUtils.getLogger().info("MECHANICS_SMOKE {} GRIP PASS {}",stage,level.dimension().location());
    }
    static void check(boolean ok,String text) { if(!ok)throw new AssertionError("MECHANICS_SMOKE FAIL: "+text); }
    static Object call(Object obj,String name,Class<?>[] types,Object... args) throws Exception {return obj.getClass().getMethod(name,types).invoke(obj,args);}
    static ServerSubLevel ship(ServerLevel level,UUID id) {return SubLevelContainer.getContainer(level).getAllSubLevels().stream().filter(s->s.getUniqueId().equals(id)).findFirst().orElseThrow();}
    static void block(ServerLevel level,BlockPos pos,String id) { var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("simulated:"+id));check(block!=Blocks.AIR,"registered "+id);level.setBlockAndUpdate(pos,block.defaultBlockState()); }
    static void verify(ServerLevel level) throws Exception {
        check(IPShipRopeCompat.describeRopes(level,a).contains("1 in physics"),"rope is active in physics");
        check(IPShipRopeCompat.ropeGroup(level,ship(level,a)).contains(b),"rope endpoints retain both ship UUIDs");
        var ca=level.getBlockEntity(pa.above());var cb=level.getBlockEntity(pb.above());
        check(ca!=null && cb!=null,"docking block entities survived");
        check(call(ca,"getOtherConnector",new Class<?>[0])==cb,"docking partner resolves after plot relocation");
        check(call(cb,"getOtherConnector",new Class<?>[0])==ca,"reciprocal docking partner");
        check(IPShipJoints.partners(ship(level,a)).contains(b),"live physics joint joins both ships");
        LogUtils.getLogger().info("MECHANICS_SMOKE ATTACHMENTS PASS {}: {}",level.dimension().location(),IPShipRopeCompat.describeRopes(level,a));
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) throws Exception {
        var server=event.getServer();if(done || server.getPlayerList().getPlayers().isEmpty())return;
        var player=server.getPlayerList().getPlayers().getFirst();var src=server.overworld();var dst=server.getLevel(Level.NETHER);
        ++ticks;
        if(ticks==1) {
            player.setGameMode(GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();
            for(var level:List.of(src,dst)) {level.setChunkForced(8,8,true);for(int x=120;x<140;x++)for(int z=120;z<140;z++)level.setBlockAndUpdate(new BlockPos(x,99,z),Blocks.STONE.defaultBlockState());}
            server.getCommands().getDispatcher().execute("tp "+player.getGameProfile().getName()+" 128 103 132 180 0",server.createCommandSourceStack());
            for(int i=0;i<2;i++) {
                String name="mechanics_"+i;var command=server.createCommandSourceStack().withLevel(src).withPosition(new Vec3(128+i*3,101,128));
                server.getCommands().getDispatcher().execute("sable spawn block simulated:rope_connector "+name,command);
                var sub=SubLevelContainer.getContainer(src).getAllSubLevels().stream().filter(s->name.equals(s.getName())).findFirst().orElseThrow();var pos=sub.getPlot().getCenterBlock();
                block(src,pos.above(),"docking_connector");src.setBlockAndUpdate(pos.above().west(),Blocks.REDSTONE_BLOCK.defaultBlockState());block(src,pos.above(2),"iron_handle");
                if(i==0){a=sub.getUniqueId();pa=pos;}else{b=sub.getUniqueId();pb=pos;}
            }
            portal=Portal.ENTITY_TYPE.create(src);portal.setOriginPos(new Vec3(128,101,128));portal.setOrientationAndSize(new Vec3(1,0,0),new Vec3(0,1,0),10,10);PortalAPI.setPortalTransformation(portal,Level.NETHER,new Vec3(128,101,128),null,1);
            LogUtils.getLogger().info("MECHANICS_SMOKE START Java {}",System.getProperty("java.version"));
        }
        if(ticks==60) {
            String error=IPShipRopeCompat.tie(src,pa,pb);check(error==null,"tie actual rope: "+error);
            var ca=src.getBlockEntity(pa.above());var cb=src.getBlockEntity(pb.above());call(ca,"pairTo",new Class<?>[]{ca.getClass()},cb);
        }
        if(ticks==80) {
            verify(src);
            IPHandlePortals.RemoteCallables.hold(player,a,src.dimension(),pa.above(2),new CompoundTag());
            call(src.getBlockEntity(pa.above(2)),"startGrabbingServer",new Class<?>[]{UUID.class,float.class},player.getUUID(),0f);
            check((Boolean)call(src.getBlockEntity(pa.above(2)),"hasPlayer",new Class<?>[0]),"handle grabbed");
            Map<UUID,BlockPos> shifts=new HashMap<>();BlockPos oldHandle=pa.above(2);
            for(UUID id:List.of(a,b)) {
                var moved=move(ship(src,id),src,dst,new Vec3(id.equals(a)?128:131,101,128),null,null,Set.of(a,b));check(moved!=null,"group transfer");shifts.put(id,moved.shift());
                IPHandlePortals.onShipMoved(src,dst,id,portal,moved);
            }
            IPShipRopeCompat.shiftLoadedAnchors(dst,shifts);IPShipJoints.shiftLoadedJoints(dst,shifts);pa=pa.offset(shifts.get(a));pb=pb.offset(shifts.get(b));
            check(IPHandlePortals.packetLevel(player,oldHandle,src)==dst,"handle packets follow ship dimension");check(IPHandlePortals.packetPos(player,oldHandle).equals(pa.above(2)),"handle packets follow relocated plot");
            var goal=new Vector3d(128,103,130);IPHandlePortals.mapGoal(player.getUUID(),ship(dst,a),goal);check(Double.isFinite(goal.x)&&Double.isFinite(goal.y)&&Double.isFinite(goal.z),"finite handle goal");
            LogUtils.getLogger().info("MECHANICS_SMOKE HANDLE ROUTING PASS");
        }
        if(ticks>80 && ticks<120) {
            // Replay the continuous grip updates that the normal client sends.
            call(dst.getBlockEntity(pa.above(2)),"startGrabbingServer",new Class<?>[]{UUID.class,float.class},player.getUUID(),3f);
        }
        if(ticks==119) {
            check(player.level()==src,"outbound handle player remains across portal");
            verifyGrip(dst,pa.above(2),player.getUUID(),"OUTBOUND");
        }
        if(ticks==120) {
            verify(dst);
            // Exercise the actual player dimension change plus the IP portal callback.
            PortalAPI.teleportEntity(player,dst,new Vec3(128,103,132));
            IPHandlePortals.onPlayerTeleported(player,src.dimension(),portal);
            check(IPHandlePortals.packetLevel(player,pa.above(2),src)==dst,"player crossing retains hold");
            LogUtils.getLogger().info("MECHANICS_SMOKE PLAYER CROSSING PASS");
        }
        if(ticks==140) {
            var reverse=Portal.ENTITY_TYPE.create(dst);reverse.setOriginPos(new Vec3(128,101,128));reverse.setOrientationAndSize(new Vec3(1,0,0),new Vec3(0,1,0),10,10);PortalAPI.setPortalTransformation(reverse,Level.OVERWORLD,new Vec3(128,101,128),null,1);
            Map<UUID,BlockPos> shifts=new HashMap<>();BlockPos oldHandle=pa.above(2);
            for(UUID id:List.of(a,b)) {
                var moved=move(ship(dst,id),dst,src,new Vec3(id.equals(a)?128:131,101,128),null,null,Set.of(a,b));check(moved!=null,"return group transfer");shifts.put(id,moved.shift());IPHandlePortals.onShipMoved(dst,src,id,reverse,moved);
            }
            IPShipRopeCompat.shiftLoadedAnchors(src,shifts);IPShipJoints.shiftLoadedJoints(src,shifts);pa=pa.offset(shifts.get(a));pb=pb.offset(shifts.get(b));
            check(IPHandlePortals.packetLevel(player,oldHandle,dst)==src,"return handle packet dimension");check(IPHandlePortals.packetPos(player,oldHandle).equals(pa.above(2)),"return handle packet plot");
        }
        if(ticks>140 && ticks<180) call(src.getBlockEntity(pa.above(2)),"startGrabbingServer",new Class<?>[]{UUID.class,float.class},player.getUUID(),3f);
        if(ticks==179) {
            check(player.level()==dst,"return handle player remains across portal");
            verifyGrip(src,pa.above(2),player.getUUID(),"RETURN");
        }
        if(ticks==180){verify(src);IPHandlePortals.onReleased(player,pa.above(2));call(src.getBlockEntity(pa.above(2)),"stopGrabbingServer",new Class<?>[]{UUID.class},player.getUUID());check(IPHandlePortals.packetLevel(player,pa.above(2),dst)==dst,"handle release clears routing");done=true;LogUtils.getLogger().info("MECHANICS_SMOKE PASS: active rope, live docking joint, physical handle, player crossing, round trip and release; Java {}",System.getProperty("java.version"));}
    }
}
