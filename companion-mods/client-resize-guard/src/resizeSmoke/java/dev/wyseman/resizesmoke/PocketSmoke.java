package dev.wyseman.resizesmoke;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import qouteall.imm_ptl.core.api.PortalAPI;
import qouteall.imm_ptl.core.portal.Portal;

/** Real falling ship crosses a portal, then Pocket captures and deploys it in another dimension. */
public final class PocketSmoke {
    static int ticks; static int renderWait; static volatile int portalFrames; static volatile boolean done; static boolean coreDone; static UUID id,restoredId; static Portal portal;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError("POCKET_SMOKE FAIL: "+why);}
    static Object call(Object target,String name,Class<?>[] types,Object... args)throws Exception{return target.getClass().getMethod(name,types).invoke(target,args);}
    static Object api(String name)throws Exception{return Class.forName("com.misterblusky9.pym.api.Pym").getMethod(name).invoke(null);}
    static ServerSubLevel find(ServerLevel l){return SubLevelContainer.getContainer(l).getAllSubLevels().stream().filter(s->s.getUniqueId().equals(id)&&!s.isRemoved()).findFirst().orElse(null);}
    static double scale(ServerSubLevel s)throws Exception{return (double)call(api("scale"),"of",new Class<?>[]{dev.ryanhcode.sable.sublevel.SubLevel.class},s);}
    static void cargo(ServerSubLevel ship,String stage){
        var bounds=ship.getPlot().getBoundingBox();
        check(bounds.volume()>0 && bounds.volume()<100000,"bounded cargo plot at "+stage);
        int blocks=0,iron=0;
        for(var pos:BlockPos.betweenClosed(bounds.minX(),bounds.minY(),bounds.minZ(),bounds.maxX(),bounds.maxY(),bounds.maxZ())){
            var state=ship.getLevel().getBlockState(pos);if(!state.isAir())blocks++;if(state.is(Blocks.IRON_BLOCK))iron++;
        }
        check(blocks==1 && iron==1,stage+" cargo blocks="+blocks+" iron="+iron+" bounds="+bounds);
    }
    static void resize(ServerSubLevel s,double size)throws Exception{
        Object request=call(api("resize"),"request",new Class<?>[]{ServerSubLevel.class},s);
        call(request,"scaleTo",new Class<?>[]{double.class},size);call(request,"immediate",new Class<?>[0]);
        Object result=call(request,"submit",new Class<?>[0]);check((boolean)call(result,"accepted",new Class<?>[0]),"resize accepted: "+result);
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e)throws Exception{
        if(!Boolean.getBoolean("autis.pocketSmoke")||!ShrinkSmoke.done||done)return;
        if(coreDone){
            if(!MechanicsSmoke.done)MechanicsSmoke.tick(e);
            else if(!JointSmoke.done)JointSmoke.tick(e);
            else {done=true;LogUtils.getLogger().info("POCKET_REGRESSIONS PASS: existing ropes, docking joints, handles, springs and swivel bearings");}
            return;
        }
        var server=e.getServer();if(server.getPlayerList().getPlayers().isEmpty())return;
        var player=server.getPlayerList().getPlayers().getFirst();var src=server.overworld();var dst=server.getLevel(Level.NETHER);++ticks;
        if(ticks==1){
            check((boolean)Class.forName("qouteall.imm_ptl.core.compat.sable_physics.IPPhysicsBackend").getMethod("isOwnBackendActive").invoke(null),"IP shared physics active with Pym");
            var command=server.createCommandSourceStack().withLevel(src).withPosition(new Vec3(128,106,128));
            server.getCommands().getDispatcher().execute("sable spawn block minecraft:iron_block pocket_probe",command);
            var ship=SubLevelContainer.getContainer(src).getAllSubLevels().stream().filter(s->"pocket_probe".equals(s.getName())).findFirst().orElseThrow();id=ship.getUniqueId();
            resize(ship,0.25);
            portal=Portal.ENTITY_TYPE.create(src);portal.setOriginPos(new Vec3(128,101,128));portal.setOrientationAndSize(new Vec3(1,0,0),new Vec3(0,0,-1),12,12);
            PortalAPI.setPortalTransformation(portal,Level.NETHER,new Vec3(128,110,128),null,1);src.addFreshEntity(portal);
            player.connection.teleport(128,105,130,180,65);
            LogUtils.getLogger().info("POCKET_SMOKE START: shared physics active; falling quarter-size ship {}",id);
        }
        if(ticks==160){
            var ship=find(dst);check(ship!=null,"scaled ship crosses real portal plane under gravity");
            check(Math.abs(scale(ship)-0.25)<0.001,"crossing retains quarter scale");
            cargo(ship,"after portal crossing");
            resize(ship,2);LogUtils.getLogger().info("POCKET_SMOKE real portal crossing PASS");
        }
        if(ticks==200){var ship=find(dst);check(Math.abs(scale(ship)-2)<0.001,"grow after crossing");resize(ship,0.0625);}
        if(ticks==240 && portalFrames<60){check(++renderWait<1200,"timed out waiting for 60 rendered portal frames");ticks--;return;}
        if(ticks==240){
            var ship=find(dst);check(Math.abs(scale(ship)-0.0625)<0.001,"shrink to pocket size");
            PortalAPI.teleportEntity(player,dst,new Vec3(128,103,128));
            var bottle=new ItemStack(Items.GLASS_BOTTLE);player.setItemInHand(InteractionHand.MAIN_HAND,bottle);
            Class.forName("com.misterblusky9.pocket.pocket.PocketedSubLevelEvents").getMethod("capture",ServerLevel.class,Player.class,ServerSubLevel.class,ItemStack.class).invoke(null,dst,player,ship,bottle);
            var packed=player.getMainHandItem();check((boolean)Class.forName("com.misterblusky9.pocket.item.PocketCaseItem").getMethod("isFilled",ItemStack.class).invoke(null,packed),"bottle contains captured ship");
            check(find(dst)==null,"capture removes live ship");portal.discard();
            PortalAPI.teleportEntity(player,src,new Vec3(128,103,128));
            player.setShiftKeyDown(true);
            var result=packed.getItem().useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(new Vec3(130.5,100,128.5),Direction.UP,new BlockPos(130,99,128),false)));
            player.setShiftKeyDown(false);check(result.consumesAction(),"deploy bottle across dimensions: "+result);
            var deployed=SubLevelContainer.getContainer(src).getAllSubLevels().stream().filter(sub->"pocket_probe".equals(sub.getName())&&!sub.isRemoved()).toList();
            check(deployed.size()==1,"exactly one restored ship");restoredId=deployed.getFirst().getUniqueId();
            check(!restoredId.equals(id),"Pocket intentionally assigns a new UUID across dimensions");
        }
        if(ticks==300){
            var ship=SubLevelContainer.getContainer(src).getAllSubLevels().stream().filter(sub->restoredId.equals(sub.getUniqueId())&&!sub.isRemoved()).findFirst().orElse(null);
            check(ship!=null,"bottled ship remains restored");check(find(src)==null,"old ship identity absent in destination");
            cargo(ship,"after bottle restoration");
            var pos=ship.logicalPose().position();check(Double.isFinite(pos.x())&&Double.isFinite(pos.y())&&Double.isFinite(pos.z()),"finite restored physics");
            check(find(dst)==null,"no duplicate ship in source dimension");coreDone=true;
            LogUtils.getLogger().info("POCKET_SMOKE PASS: shared physics, real scaled portal crossing, resize, bottle capture and cross-dimension deploy; Java {}",System.getProperty("java.version"));
        }
    }
}
