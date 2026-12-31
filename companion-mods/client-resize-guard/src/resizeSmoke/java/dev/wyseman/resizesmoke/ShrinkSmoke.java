package dev.wyseman.resizesmoke;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import qouteall.imm_ptl.core.api.PortalAPI;

/** Isolated-world probe: real Shrink item calls, attribute sync and IP dimension transfers. */
public final class ShrinkSmoke {
    static int ticks; static int syncWait; static volatile int smallFrames;
    static volatile boolean done;
    static ItemStack device;
    static Cow cow;
    static float normalWidth;
    static void check(boolean value,String why){if(!value)throw new AssertionError("SHRINK_SMOKE FAIL: "+why);}
    static void near(double value,double expected,String why){check(Math.abs(value-expected)<0.001,why+" actual="+value+" expected="+expected);}
    @SubscribeEvent public static void tick(ServerTickEvent.Post event)throws Exception {
        var server=event.getServer();
        if(done||server.getPlayerList().getPlayers().isEmpty())return;
        var p=server.getPlayerList().getPlayers().getFirst();++ticks;
        if(ticks==1){
            p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
            for(var l:java.util.List.of(server.overworld(),server.getLevel(Level.NETHER))){l.setChunkForced(8,8,true);for(int x=124;x<134;x++)for(int z=124;z<134;z++)l.setBlockAndUpdate(new BlockPos(x,99,z),Blocks.STONE.defaultBlockState());}
            PortalAPI.teleportEntity(p,server.overworld(),new Vec3(128,102,128));
            normalWidth=p.getBbWidth();
            device=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("shrink:shrinking_device")));
            check(!device.isEmpty(),"device registered");p.setItemInHand(InteractionHand.MAIN_HAND,device);
            device.getItem().getClass().getMethod("writeScale",ItemStack.class,double.class).invoke(device.getItem(),device,-0.75);
            p.setShiftKeyDown(true);device.getItem().use(p.level(),p,InteractionHand.MAIN_HAND);p.setShiftKeyDown(false);
            near(p.getAttributeValue(Attributes.SCALE),0.25,"device shrinks player");
            cow=EntityType.COW.create(server.overworld());cow.setPos(130,101,128);server.overworld().addFreshEntity(cow);
            device.getItem().interactLivingEntity(device,p,cow,InteractionHand.MAIN_HAND);
            near(cow.getAttributeValue(Attributes.SCALE),0.25,"device shrinks cow");
            CompoundTag data=new CompoundTag();cow.saveWithoutId(data);var restored=EntityType.COW.create(server.overworld());restored.load(data);near(restored.getAttributeValue(Attributes.SCALE),0.25,"cow scale survives NBT reload");
            LogUtils.getLogger().info("SHRINK_SMOKE device and entity persistence PASS Java {}",System.getProperty("java.version"));
        }
        if(ticks==40 && smallFrames<5){check(++syncWait<2400,"timed out waiting for client scale synchronization");ticks--;return;}
        if(ticks==40){near(p.getBbWidth(),normalWidth*0.25,"player collision width");PortalAPI.teleportEntity(p,server.getLevel(Level.NETHER),new Vec3(128,102,128));}
        if(ticks==80){near(p.getAttributeValue(Attributes.SCALE),0.25,"dimension transfer retains scale");PortalAPI.teleportEntity(p,server.overworld(),new Vec3(128,102,128));}
        if(ticks==120){
            near(p.getAttributeValue(Attributes.SCALE),0.25,"return retains scale");
            p.setShiftKeyDown(true);device.getItem().use(p.level(),p,InteractionHand.MAIN_HAND);p.setShiftKeyDown(false);
            near(p.getAttributeValue(Attributes.SCALE),1,"device restores player");
            device.getItem().interactLivingEntity(device,p,cow,InteractionHand.MAIN_HAND);near(cow.getAttributeValue(Attributes.SCALE),1,"device restores cow");
        }
        if(ticks==160){near(p.getBbWidth(),normalWidth,"restored collision width");done=true;LogUtils.getLogger().info("SHRINK_SMOKE PASS: device shrink/restore, cow NBT reload, collision dimensions, IP dimension round trip; Java {}",System.getProperty("java.version"));}
    }
}
