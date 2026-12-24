package dev.wyseman.autisnauticsclientperf.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.wyseman.autisnauticsclientperf.AutisnauticsClientPerfMod;
import dev.wyseman.autisnauticsclientperf.VoxyBakeryReleasable;
import me.cortex.voxy.client.core.model.bakery.SoftwareModelTextureBakery;
import me.cortex.voxy.client.core.model.bakery.SoftwareRasterizer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/**
 * Releases Voxy's 256 MiB CPU-side block-atlas copy (SoftwareRasterizer.samplerTexture)
 * when the bake queue has been idle, and lazily re-fetches it from OpenGL on demand
 * (dispatching setupTexture() onto the Render thread because AbstractTexture.getId()
 * asserts RenderSystem.isOnRenderThread()).
 */
@Mixin(value = SoftwareModelTextureBakery.class, remap = false)
public abstract class VoxySoftwareBakeryMixin implements VoxyBakeryReleasable {
    @Unique private static final int[] AUTIS$EMPTY_TEXTURE = new int[0];
    @Unique private static final boolean AUTIS$VOXY_LAZY_ENABLED =
            Boolean.parseBoolean(System.getProperty("autis.voxyLazy", "true"));

    @Shadow @Final private SoftwareRasterizer rasterizer;
    @Shadow public abstract void setupTexture();

    @Unique private volatile boolean autis$textureLoaded = false;
    @Unique private volatile long autis$lastUsedNanos = 0L;

    @Inject(method = "setupTexture", at = @At("TAIL"))
    private void autis$onSetupTexture(CallbackInfo ci) {
        this.autis$textureLoaded = true;
        this.autis$lastUsedNanos = System.nanoTime();
    }

    @Inject(method = "renderToOutput", at = @At("HEAD"))
    private void autis$ensureTextureBeforeBake(BlockState state, long outPtr, CallbackInfoReturnable<Integer> cir) {
        if (!AUTIS$VOXY_LAZY_ENABLED) return;
        synchronized (this) {
            if (!this.autis$textureLoaded) {
                if (RenderSystem.isOnRenderThread()) {
                    this.setupTexture();
                } else {
                    CompletableFuture<Void> fut = new CompletableFuture<>();
                    RenderSystem.recordRenderCall(() -> {
                        try {
                            this.setupTexture();
                            fut.complete(null);
                        } catch (Throwable t) {
                            fut.completeExceptionally(t);
                        }
                    });
                    fut.join();
                }
            }
            this.autis$lastUsedNanos = System.nanoTime();
        }
    }

    @Override
    public void autis$releaseIfIdle(long idleThresholdNanos) {
        if (!AUTIS$VOXY_LAZY_ENABLED || !this.autis$textureLoaded) {
            return;
        }
        synchronized (this) {
            if (!this.autis$textureLoaded) return;
            if (System.nanoTime() - this.autis$lastUsedNanos >= idleThresholdNanos) {
                this.rasterizer.setSamplerTexture(AUTIS$EMPTY_TEXTURE, 0, 0);
                this.autis$textureLoaded = false;
                AutisnauticsClientPerfMod.LOGGER.info("[AutisnauticsClientPerf] Released idle Voxy SoftwareRasterizer.samplerTexture");
            }
        }
    }
}
