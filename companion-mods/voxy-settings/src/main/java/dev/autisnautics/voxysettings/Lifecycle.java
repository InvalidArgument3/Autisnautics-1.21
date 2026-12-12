package dev.autisnautics.voxysettings;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.autisnautics.voxysettings.mixin.PortalManagerAccessor;
import java.util.ArrayList;
import dev.autisnautics.voxysettings.mixin.UploadStreamAccessor;
import dev.autisnautics.voxysettings.mixin.ResourceReuseAccessor;
import me.cortex.voxy.client.core.gl.GlBuffer;
import me.cortex.voxy.client.core.gl.GlTexture;
import me.cortex.voxy.common.Logger;
import dev.autisnautics.voxysettings.mixin.DownloadStreamAccessor;
import me.cortex.voxy.client.core.rendering.util.UploadStream;
import me.cortex.voxy.client.core.rendering.util.DownloadStream;
import me.cortex.voxy.client.core.rendering.util.SharedIndexBuffer;
import dev.autisnautics.voxysettings.mixin.SharedIndexAccessor;
import org.lwjgl.opengl.GL11C;
import java.util.function.Consumer;
import me.cortex.voxy.client.core.gl.shader.PrintfInjector;
import dev.autisnautics.voxysettings.mixin.PrintfDebugAccessor;
import dev.autisnautics.voxysettings.mixin.PrintfInjectorAccessor;
import me.cortex.voxy.client.core.IGetVoxyRenderSystem;
import me.cortex.voxy.client.core.RenderResourceReuse;

/** Called on the render thread only, before Voxy shuts down its world instance. */
public final class Lifecycle {
    private Lifecycle() {}
    private static UploadStream upload;
    private static DownloadStream download;
    private static boolean released;
    private static boolean uploadReleased;
    private static boolean downloadReleased;
    private static PrintfInjector printf;
    private static Consumer<String> printfCallback;
    private static Runnable printfPreRun;
    private static int printfBinding;
    private static boolean printfReleased;
    public static void trackPrintf(PrintfInjector value) { printf = value; }
    private static boolean sharedIndexesLoaded;
    private static boolean sharedIndexesReleased;
    public static void trackSharedIndexes() { sharedIndexesLoaded = true; }
    public static void track(UploadStream value) { upload = value; }
    public static void track(DownloadStream value) { download = value; }
    public static void ensureStreams() {
        RenderSystem.assertOnRenderThread();
        if (!released) return;
        if (uploadReleased) { UploadStreamAccessor.voxySettings$instance(new UploadStream(64L * 1024 * 1024)); uploadReleased = false; }
        if (downloadReleased) { DownloadStreamAccessor.voxySettings$instance(new DownloadStream(32L * 1024 * 1024)); downloadReleased = false; }
        if (sharedIndexesReleased) {
            SharedIndexAccessor.voxySettings$instance(new SharedIndexBuffer());
            SharedIndexAccessor.voxySettings$byteInstance(SharedIndexAccessor.voxySettings$newByte(true));
            SharedIndexAccessor.voxySettings$bbInstance(SharedIndexAccessor.voxySettings$newBB(true, true));
            sharedIndexesReleased = false;
        }
        if (printfReleased) {
            printf = new PrintfInjector(50000, printfBinding, printfCallback, printfPreRun);
            PrintfDebugAccessor.voxySettings$object(printf);
            PrintfDebugAccessor.voxySettings$processor(printf);
            printfReleased = false;
        }
        released = false;
    }
    public static void flushUploads() {
        RenderSystem.assertOnRenderThread();
        if (upload != null) upload.tick();
    }
    public static void releaseStreams() {
        RenderSystem.assertOnRenderThread();
        // Never commit copies after their target buffers were destroyed.
        if (upload != null && !((UploadStreamAccessor) upload).voxySettings$pending().isEmpty()) {
            Logger.error("[voxy-settings] Pending uploads remain after teardown; retaining stream buffers safely");
            return;
        }
        GL11C.glFinish();
        if (upload != null) {
            upload.tick();
            var access = (UploadStreamAccessor) upload;
            if (!access.voxySettings$frames().isEmpty()) {
                Logger.error("[voxy-settings] Upload fences remain after glFinish; retaining stream buffers safely");
                return;
            }
            access.voxySettings$buffer().free();
            UploadStreamAccessor.voxySettings$instance(null);
            upload = null;
            uploadReleased = true;
        }
        if (download != null) download.flushWaitClear();
        if (printf != null) {
            var access = (PrintfInjectorAccessor)(Object) printf;
            printfCallback = access.voxySettings$callback();
            printfPreRun = access.voxySettings$preRun();
            printfBinding = access.voxySettings$binding();
            printf.free();
            PrintfDebugAccessor.voxySettings$object(null);
            PrintfDebugAccessor.voxySettings$processor(null);
            printf = null;
            printfReleased = true;
        }
        if (download != null) {
            ((DownloadStreamAccessor) download).voxySettings$buffer().free();
            DownloadStreamAccessor.voxySettings$instance(null);
            download = null;
            downloadReleased = true;
        }
        if (sharedIndexesLoaded && !sharedIndexesReleased) {
            ((SharedIndexAccessor)(Object) SharedIndexBuffer.INSTANCE).voxySettings$buffer().free();
            ((SharedIndexAccessor)(Object) SharedIndexBuffer.INSTANCE_BYTE).voxySettings$buffer().free();
            ((SharedIndexAccessor)(Object) SharedIndexBuffer.INSTANCE_BB_BYTE).voxySettings$buffer().free();
            SharedIndexAccessor.voxySettings$instance(null);
            SharedIndexAccessor.voxySettings$byteInstance(null);
            SharedIndexAccessor.voxySettings$bbInstance(null);
            sharedIndexesReleased = true;
        }
        released = true;
        Logger.info("[voxy-settings] Teardown: tracked GL buffers=" + GlBuffer.getCount()
                + ", tracked GL textures=" + GlTexture.getCount()
                + ", cached geometry=" + ResourceReuseAccessor.voxySettings$geometry().size()
                + ", cached atlases=" + ResourceReuseAccessor.voxySettings$atlases().size()
                + ", shader debug=" + (printf != null) + ", upload stream=" + (upload != null) + ", download stream=" + (download != null));
    }
    public static void shutdownSecondaries() {
        RenderSystem.assertOnRenderThread();
        PortalManagerAccessor.voxySettings$setPending(null);
        for (IGetVoxyRenderSystem owner : new ArrayList<>(PortalManagerAccessor.voxySettings$secondaries().keySet())) {
            owner.voxy$shutdownRenderer();
        }
    }
    public static void clearReturnedResources() {
        RenderSystem.assertOnRenderThread();
        RenderResourceReuse.clearResources();
    }
}
