package dev.wyseman.autisnauticsclientperf.mixin;

import com.cobblemon.mod.common.client.util.ClientDistributionUtilsKt;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches Cobblemon's ClientDistributionUtilsKt.exists(ResourceLocation) per ResourceManager
 * instance so PartyOverlay.render() does not scan 570 resource packs every frame.
 */
@Mixin(value = ClientDistributionUtilsKt.class, remap = false)
public abstract class CobblemonResourceExistsMixin {

    @Unique
    private static volatile ResourceManager autisnautics$lastResourceManager;

    @Unique
    private static final ConcurrentHashMap<ResourceLocation, Boolean> autisnautics$existsCache =
            new ConcurrentHashMap<>(512);

    @Inject(
        method = "exists(Lnet/minecraft/resources/ResourceLocation;)Z",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void autisnautics$cachedExists(ResourceLocation id, CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        ResourceManager rm = mc.getResourceManager();
        if (rm == null) {
            return;
        }
        if (rm != autisnautics$lastResourceManager) {
            autisnautics$existsCache.clear();
            autisnautics$lastResourceManager = rm;
        }
        Boolean cached = autisnautics$existsCache.get(id);
        if (cached != null) {
            cir.setReturnValue(cached);
            return;
        }
        boolean present = rm.getResource(id).isPresent();
        autisnautics$existsCache.put(id, present);
        cir.setReturnValue(present);
    }
}
