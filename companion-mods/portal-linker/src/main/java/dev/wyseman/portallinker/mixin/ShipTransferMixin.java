package dev.wyseman.portallinker.mixin;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import dev.wyseman.portallinker.Links;
import dev.wyseman.portallinker.PortalLinker;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.compat.sable_integration.IPSableBridge;

@Mixin(value = IPSableBridge.class, remap = false)
public abstract class ShipTransferMixin {
    // Both crossing paths, a restore to the source, and journal recovery use this overload.
    // Only a successful load knows which plot Sable actually allocated.
    @Inject(method = "reloadInDestination(ILnet/minecraft/server/level/ServerLevel;"
            + "Ldev/ryanhcode/sable/api/sublevel/ServerSubLevelContainer;"
            + "Ldev/ryanhcode/sable/sublevel/storage/serialization/SubLevelData;Z)"
            + "Lqouteall/imm_ptl/core/compat/sable_integration/IPSableBridge$Loaded;", at = @At("RETURN"))
    private static void portalLinker$onArrival(int minY, ServerLevel level, ServerSubLevelContainer container,
            SubLevelData data, boolean otherPlot, CallbackInfoReturnable<IPSableBridge.Loaded> cir) {
        var loaded = cir.getReturnValue();
        if (loaded == null) return;
        try {
            Links.get(level.getServer()).shipArrived(level, loaded.sub().getUniqueId(), loaded.shift());
        } catch (RuntimeException e) {
            // IP interprets an exception here as a failed ship load and would restore a duplicate.
            PortalLinker.LOG.error("Failed to update portal links for ship {}", data.uuid(), e);
        }
    }
}
