package dev.wyseman.resizesmoke;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid="autis_resize_smoke", value=Dist.CLIENT)
public final class ResizeSmoke {
    private static int ticks;
    private static CompletableFuture<Void> probe;
    private static int width, height;
    private static boolean done;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        if (done || mc.player == null || mc.level == null) return;
        if (++ticks == 80) {
            Window window=mc.getWindow(); width=window.getWidth(); height=window.getHeight();
            var callback=Window.class.getDeclaredMethod("onFramebufferResize",long.class,int.class,int.class);
            callback.setAccessible(true);
            probe=CompletableFuture.runAsync(() -> {
                try {
                    for (int i=0;i<20;i++) callback.invoke(window,window.getWindow(),width+1+(i%2),height+1+(i%2));
                    callback.invoke(window,window.getWindow(),width,height);
                } catch (Exception e) { throw new RuntimeException(e); }
            });
        }
        if (ticks==140) {
            done=true;
            if(probe==null || !probe.isDone()) throw new AssertionError("RESIZE_SMOKE FAIL: callback blocked");
            probe.join();
            if(!RenderSystem.isOnRenderThread() || mc.getWindow().getWidth()!=width || mc.getWindow().getHeight()!=height)
                throw new AssertionError("RESIZE_SMOKE FAIL: final framebuffer dimensions/thread");
            LogUtils.getLogger().info("RESIZE_SMOKE PASS: 21 background-thread resize callbacks; restored dimensions; Java {}",System.getProperty("java.version"));
        }
    }
}
