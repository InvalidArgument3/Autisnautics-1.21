package dev.wyseman.resizesmoke;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.api.PortalAPI;

/** Deliberately modifies only a disposable single-player render test world. */
public final class RenderSceneSmoke {
    private static boolean ready;
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) throws Exception {
        var server = event.getServer();
        if (ready || server.getPlayerList().getPlayers().isEmpty()) return;
        ready = true;
        var src = server.overworld(); var dst = server.getLevel(Level.NETHER);
        src.setChunkForced(8, 8, true); dst.setChunkForced(8, 8, true);
        for (int x=122;x<=134;x++) for (int z=118;z<=136;z++) {
            src.setBlockAndUpdate(new BlockPos(x,499,z),Blocks.WHITE_CONCRETE.defaultBlockState());
            dst.setBlockAndUpdate(new BlockPos(x,99,z),Blocks.SEA_LANTERN.defaultBlockState());
            for (int y=0;y<8;y++) {
                src.setBlockAndUpdate(new BlockPos(x,500+y,z),Blocks.AIR.defaultBlockState());
                dst.setBlockAndUpdate(new BlockPos(x,100+y,z),z==120?Blocks.LIME_CONCRETE.defaultBlockState():Blocks.AIR.defaultBlockState());
            }
        }
        Portal p=Portal.ENTITY_TYPE.create(src);
        p.setOriginPos(new Vec3(128,502,124));
        p.setOrientationAndSize(new Vec3(1,0,0),new Vec3(0,1,0),6,4);
        PortalAPI.setPortalTransformation(p,Level.NETHER,new Vec3(128,102,128),null,1);
        PortalAPI.spawnServerEntity(p);
        var player=server.getPlayerList().getPlayers().getFirst(); player.setGameMode(GameType.CREATIVE);
        server.getCommands().getDispatcher().execute("execute in minecraft:overworld run tp "+player.getGameProfile().getName()+" 128 500 130 180 0",server.createCommandSourceStack());
        LogUtils.getLogger().info("RENDER_SCENE_SMOKE READY: lime Nether wall through portal");
    }
}
