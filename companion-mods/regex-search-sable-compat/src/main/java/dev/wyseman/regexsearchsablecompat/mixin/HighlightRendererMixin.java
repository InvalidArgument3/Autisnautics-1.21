package dev.wyseman.regexsearchsablecompat.mixin;

import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.natte.regex_search.client.render.HighlightRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Projects regex_search result positions from Sable sub-level plot coordinates
 * into world space before rendering highlights on the client.
 */
@Mixin(value = HighlightRenderer.class, remap = false)
public abstract class HighlightRendererMixin {

    @Redirect(
        method = "updateRenderedItems",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private static Vec3 regexSearchSable$projectOutOfSubLevel(Vec3 blockPos, double dx, double dy, double dz) {
        Vec3 center = blockPos.add(dx, dy, dz);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return Sable.HELPER.projectOutOfSubLevel(mc.level, center);
        }
        return center;
    }
}
