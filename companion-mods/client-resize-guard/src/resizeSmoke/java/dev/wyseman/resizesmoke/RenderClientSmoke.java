package dev.wyseman.resizesmoke;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import qouteall.imm_ptl.core.IPCGlobal;
import qouteall.imm_ptl.core.render.context_management.RenderStates;

@EventBusSubscriber(modid="autis_resize_smoke", value=Dist.CLIENT)
public final class RenderClientSmoke {
    private static int portalFrames;
    private static boolean done;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) throws Exception {
        if (Boolean.getBoolean("autis.shrinkSmoke")) {
            var client=Minecraft.getInstance();
            if(Boolean.getBoolean("autis.pocketSmoke") && PocketSmoke.portal!=null && RenderStates.portalRenderInfos.stream().flatMap(java.util.List::stream).anyMatch(ref -> ref.get()!=null && ref.get().getUUID().equals(PocketSmoke.portal.getUUID())))PocketSmoke.portalFrames++;
            if(client.player!=null && client.level!=null && client.getConnection()!=null){
                if(client.screen!=null && client.screen.getClass().getName().toLowerCase().contains("origin"))client.setScreen(null);
                if(client.player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE)<0.3){portalFrames++;ShrinkSmoke.smallFrames++;}
                if(!done && ShrinkSmoke.done && (!Boolean.getBoolean("autis.pocketSmoke") || PocketSmoke.done)){
                    if(portalFrames<5)throw new AssertionError("SHRINK_CLIENT FAIL: shrinking never synchronized to client");
                    if(Math.abs(client.player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE)-1)>0.001)return;
                    if(Boolean.getBoolean("autis.pocketSmoke")){
                        var apiClass=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                        var api=apiClass.getMethod("getInstance").invoke(null);
                        if(!Boolean.TRUE.equals(apiClass.getMethod("isShaderPackInUse").invoke(api)))throw new AssertionError("POCKET_CLIENT FAIL: shaders inactive");
                        if(!IPCGlobal.renderer.getClass().getSimpleName().equals("IrisCompatibilityPortalRenderer"))throw new AssertionError("POCKET_CLIENT FAIL: wrong renderer");
                        LogUtils.getLogger().info("POCKET_CLIENT PASS: {} portal frames with shaders and compatibility renderer",PocketSmoke.portalFrames);
                    }
                    done=true;LogUtils.getLogger().info("SHRINK_CLIENT PASS: {} rendered frames at small scale, restored scale synchronized; Java {}",portalFrames,System.getProperty("java.version"));
                    if(!Boolean.getBoolean("autis.pocketSmoke"))client.stop();
                }
                if(done && Boolean.getBoolean("autis.pocketSmoke") && ResizeSmoke.done)client.stop();
            }
            return;
        }
        if (Boolean.getBoolean("autis.jointSmoke")) {
            var client=Minecraft.getInstance();
            if(!done && JointSmoke.done && client.player!=null && client.level!=null && client.getConnection()!=null && ++portalFrames>=60){done=true;LogUtils.getLogger().info("JOINT_CLIENT PASS: connected for 60 frames after round trip; Java {}",System.getProperty("java.version"));}
            return;
        }
        if (Boolean.getBoolean("autis.mechanicsSmoke")) {
            var client=Minecraft.getInstance();
            if (!done && MechanicsSmoke.done && client.player!=null && client.level!=null && client.getConnection()!=null
                && client.level.dimension()==net.minecraft.world.level.Level.NETHER && ++portalFrames>=60) {
                done=true;
                LogUtils.getLogger().info("MECHANICS_CLIENT PASS: connected in destination for 60 frames after server round trip; Java {}",System.getProperty("java.version"));
            }
            return;
        }
        if (!Boolean.getBoolean("autis.renderSmoke") || done) return;
        var mc=Minecraft.getInstance();
        mc.options.hideGui=true; // The crosshair must not cover the sampled destination pixel.
        if (mc.player!=null && mc.screen!=null) mc.setScreen(null); // Test-only: dismiss first-login origin/config screens.
        if (mc.player==null || mc.level==null || mc.player.getY()<490 || RenderStates.portalsRenderedThisFrame==0) return;
        if (++portalFrames < 60) return;
        var apiClass=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        var api=apiClass.getMethod("getInstance").invoke(null);
        if (!Boolean.TRUE.equals(apiClass.getMethod("isShaderPackInUse").invoke(api)))
            throw new AssertionError("RENDER_SMOKE FAIL: no shader pack active");
        if (!IPCGlobal.renderer.getClass().getSimpleName().equals("IrisCompatibilityPortalRenderer"))
            throw new AssertionError("RENDER_SMOKE FAIL: wrong portal renderer "+IPCGlobal.renderer.getClass().getName());
        done=true;
        try (var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int color=shot.getPixelRGBA(shot.getWidth()/2,shot.getHeight()/2);
            int red=color&255, green=(color>>>8)&255, blue=(color>>>16)&255;
            shot.writeToFile(mc.gameDirectory.toPath().resolve("shader-compatibility.png"));
            if (green <= red || green <= blue || green < 24)
                throw new AssertionError("RENDER_SMOKE FAIL: expected lime destination wall; RGB="+red+","+green+","+blue);
            LogUtils.getLogger().info("RENDER_SMOKE PASS: shader pack, compatibility renderer, {} portal frames, destination RGB={},{},{}; Java {}",
                portalFrames,red,green,blue,System.getProperty("java.version"));
        }
    }
}
