package dev.wyseman.renderflushguard.mixin;

import dev.latvian.mods.kubejs.client.highlight.HighlightRenderer;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import java.util.Set;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips KubeJS's per-frame depth blit when nothing is highlighted (#145
 * item 3).
 *
 * <p>{@code HighlightRenderer.renderAfterLevel} calls {@code updateDepth}
 * unconditionally, and each non-null shader chain's {@code clearDepth}
 * blits the main depth buffer into the post chain ({@code glBlitFramebuffer}).
 * The draw that consumes that depth, {@code renderAfterEntities}, already
 * returns early when no blocks or entities are highlighted and no shader is
 * loaded; {@code screen} likewise only draws hovered slots. When both
 * chains have nothing to draw, the blit is pure waste.
 */
@Mixin(value = HighlightRenderer.class, remap = false)
public class HighlightRendererMixin {

    @Shadow
    public HighlightRenderer.ShaderChain worldChain;

    @Shadow
    public HighlightRenderer.ShaderChain guiChain;

    @Shadow
    public ShaderInstance highlightShader;

    @Shadow
    public Set<Slot> hoveredSlots;

    @Shadow
    public Reference2IntMap<net.minecraft.world.entity.Entity> highlightedEntities;

    @Shadow
    public Long2IntMap highlightedBlocks;

    @Inject(method = "updateDepth", at = @At("HEAD"), cancellable = true, remap = false)
    private void renderflushguard$skipDepthWhenIdle(
        net.minecraft.client.Minecraft mc, CallbackInfo ci
    ) {
        boolean worldIdle = this.worldChain == null
            || this.highlightShader == null
            || (this.highlightedBlocks.isEmpty() && this.highlightedEntities.isEmpty());
        boolean guiIdle = this.guiChain == null || this.hoveredSlots.isEmpty();
        if (worldIdle && guiIdle) {
            ci.cancel();
        }
    }
}
