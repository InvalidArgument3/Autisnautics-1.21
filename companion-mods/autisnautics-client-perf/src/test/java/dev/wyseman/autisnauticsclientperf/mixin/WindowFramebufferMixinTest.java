package dev.wyseman.autisnauticsclientperf.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static org.junit.jupiter.api.Assertions.*;

class WindowFramebufferMixinTest {
    record Resize(long window, int width, int height, Thread thread) {}

    @Test
    void workerCallbacksWaitForReplayAndRenderCallbacksStayInline() throws Exception {
        RenderSystem.initRenderThread();
        Thread render = Thread.currentThread();
        List<Resize> calls = new ArrayList<>();
        var target = new WindowFramebufferMixin() {
            @Override protected void onFramebufferResize(long window, int width, int height) {
                var info = new CallbackInfo("onFramebufferResize", true);
                autisnautics$deferFramebufferResize(window, width, height, info);
                if (!info.isCancelled()) {
                    calls.add(new Resize(window, width, height, Thread.currentThread()));
                }
            }
        };
        target.onFramebufferResize(42L, 800, 600);
        assertEquals(List.of(new Resize(42L, 800, 600, render)), calls);
        calls.clear();
        var events = new FutureTask<Void>(() -> {
            target.onFramebufferResize(42L, 0, 0);
            target.onFramebufferResize(42L, 960, 720);
            return null;
        });
        // The vanilla thread assertion permits calls during initialization,
        // but a native GL context still belongs to the render thread alone.
        RenderSystem.beginInitialization();
        try {
            new Thread(events, "event poller").start();
            events.get();
            assertTrue(calls.isEmpty());
        } finally {
            RenderSystem.finishInitialization();
        }
        assertEquals(List.of(new Resize(42L, 0, 0, render), new Resize(42L, 960, 720, render)), calls);

        calls.clear();
        var later = new Thread(() -> target.onFramebufferResize(42L, 1024, 768));
        later.start();
        later.join();
        assertTrue(calls.isEmpty());
        RenderSystem.replayQueue();
        assertEquals(List.of(new Resize(42L, 1024, 768, render)), calls);
    }
}
