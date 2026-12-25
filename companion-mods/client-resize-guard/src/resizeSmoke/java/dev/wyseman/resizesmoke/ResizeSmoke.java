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
    private record Sample(int width, int height, boolean renderThread) {}
    private static final CompletableFuture<Sample> rendered = new CompletableFuture<>();
    private static int width, height;
    static volatile boolean done;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        // The Shrink/Pocket scenario has its own client synchronization and rendering checks.
        if (Boolean.getBoolean("autis.shrinkSmoke") && (!Boolean.getBoolean("autis.pocketSmoke") || !PocketSmoke.done)) return;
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
                    // Sample immediately behind the final resize in the same FIFO. The worker
                    // finishing only proves submission, and later ticks may see a different window size.
                    RenderSystem.recordRenderCall(() -> rendered.complete(
                        new Sample(window.getWidth(), window.getHeight(), RenderSystem.isOnRenderThread())));
                } catch (Exception e) { throw new RuntimeException(e); }
            });
        }
        if (probe != null) {
            if (probe.isDone()) probe.join();
            if (!probe.isDone() || !rendered.isDone()) {
                if (ticks >= 680) throw new AssertionError("RESIZE_SMOKE FAIL: timeout waiting for "
                    + (probe.isDone() ? "render queue" : "callback worker"));
                return;
            }
            done=true;
            Sample result=rendered.join();
            if (!result.renderThread() || result.width()!=width || result.height()!=height)
                throw new AssertionError("RESIZE_SMOKE FAIL: expected " + width + "x" + height
                    + " on render thread, got " + result);
            LogUtils.getLogger().info("RESIZE_SMOKE PASS: 21 background-thread resize callbacks; restored dimensions; Java {}",System.getProperty("java.version"));
        }
    }
}
