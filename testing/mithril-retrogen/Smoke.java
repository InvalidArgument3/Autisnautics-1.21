package dev.wyseman.smoke;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.Blocks;
import java.nio.file.*;
import java.util.*;
@Mod("mithrilsmoke")
public class Smoke {
 int ticks=0; boolean started=false; ServerLevel level;
 String stage=System.getProperty("mithril.smoke.stage", "prepare");
 LevelChunk oldChunk,newChunk; List<BlockPos> baseline;
 public Smoke() {
  NeoForge.EVENT_BUS.addListener((ServerStartedEvent e)->{started=true;});
  NeoForge.EVENT_BUS.addListener(this::tick);
 }
 void require(boolean value,String message) {if(!value)throw new AssertionError(message);}
 @SuppressWarnings("unchecked") AttachmentType<Boolean> marker() {
  return (AttachmentType<Boolean>)NeoForgeRegistries.ATTACHMENT_TYPES.get(ResourceLocation.parse("mithrilretrogen:done_v1"));
 }
 List<BlockPos> ore(LevelChunk chunk) {
  List<BlockPos> found=new ArrayList<>();
  for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=-64;y<=-36;y++){
   BlockPos p=new BlockPos(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z);
   if(BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(p).getBlock()).toString().equals("irons_spellbooks:mithril_ore"))found.add(p);
  }
  return found;
 }
 void fixture(LevelChunk chunk) {
  var stone=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("undergarden:dreadrock")).defaultBlockState();
  for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=-64;y<=-36;y++)
   level.setBlock(new BlockPos(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z),stone,2);
  level.setBlock(new BlockPos(chunk.getPos().getMinBlockX()+5,-50,chunk.getPos().getMinBlockZ()+5),Blocks.OBSIDIAN.defaultBlockState(),2);
 }
 void tick(ServerTickEvent.Post e) {
  if(!started)return; ticks++;
  try {
   if(ticks==5){
    level=e.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse("undergarden:undergarden")));
    require(level!=null,"Undergarden loaded");
    oldChunk=level.getChunk(100,100);
    System.out.println("SMOKE stage="+stage+" biome="+level.getBiome(new BlockPos(1608,-50,1608)).unwrapKey());
    if(stage.equals("prepare")){
     fixture(oldChunk);require(ore(oldChunk).isEmpty(),"legacy fixture starts without mithril");
    } else if(stage.equals("apply")){
     newChunk=level.getChunk(104,100);
     // Clear normal generation output: a new chunk must NOT get a retrogen pass after this.
     fixture(newChunk);
    }
   }
   if(ticks==30){
    if(stage.equals("prepare")){System.out.println("SMOKE PASS prepare: legacy chunk saved without retrogen mod");}
    else if(stage.equals("apply")){
     require(oldChunk.getData(marker()),"old completion marker set");
     var found=ore(oldChunk);require(!found.isEmpty(),"old chunk receives mithril");require(found.size()<=21,"bounded placement count");
     for(var p:found)for(var dir:Direction.values())require(!oldChunk.getBlockState(p.relative(dir)).isAir(),"buried placement");
     require(newChunk.getData(marker()),"fresh completion marker set");require(ore(newChunk).isEmpty(),"fresh chunk receives no retrogen");
     require(oldChunk.getBlockState(new BlockPos(1605,-50,1605)).is(Blocks.OBSIDIAN),"protected obsidian untouched");
     var mined=found.getFirst();level.setBlock(mined,Blocks.AIR.defaultBlockState(),2);
     Properties state=new Properties();state.setProperty("mined",mined.getX()+","+mined.getY()+","+mined.getZ());state.setProperty("count",String.valueOf(found.size()-1));
     try(var out=Files.newOutputStream(Path.of("smoke-state.properties"))){state.store(out,"smoke only");}
     System.out.println("SMOKE PASS apply: "+found.size()+" ore blocks, old marked, fresh skipped, protected block intact, one ore mined");
    } else {
     Properties state=new Properties();try(var in=Files.newInputStream(Path.of("smoke-state.properties"))){state.load(in);}
     String[] xyz=state.getProperty("mined").split(",");var mined=new BlockPos(Integer.parseInt(xyz[0]),Integer.parseInt(xyz[1]),Integer.parseInt(xyz[2]));
     require(oldChunk.getData(marker()),"old marker survives restart");require(oldChunk.getBlockState(mined).isAir(),"mined ore not replenished");
     require(ore(oldChunk).size()==Integer.parseInt(state.getProperty("count")),"no extra ore on restart");
     newChunk=level.getChunk(104,100);require(newChunk.getData(marker()),"fresh marker survives restart");require(ore(newChunk).isEmpty(),"fresh chunk still skipped after restart");
     System.out.println("SMOKE PASS restart: both markers persist, mined ore remains absent, counts unchanged");
    }
    e.getServer().saveEverything(false,true,true);e.getServer().halt(false);started=false;
   }
  }catch(Throwable failure){failure.printStackTrace();System.out.println("SMOKE FAIL "+stage+": "+failure);e.getServer().halt(false);started=false;}
 }
}
