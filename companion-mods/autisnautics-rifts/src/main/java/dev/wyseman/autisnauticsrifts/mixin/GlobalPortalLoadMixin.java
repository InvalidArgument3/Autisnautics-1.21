package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.core.portal.global_portals.GlobalPortalStorage;

@Mixin(value = GlobalPortalStorage.class, remap = false)
public abstract class GlobalPortalLoadMixin {
    // The Overworld can deserialize before its destinations exist. StackMaintenance
    // runs this same validation for every level after all levels have loaded.
    @Redirect(method = "fromNbt", at = @At(value = "INVOKE",
        target = "Lqouteall/imm_ptl/core/portal/global_portals/GlobalPortalStorage;clearAbnormalPortals(Lnet/minecraft/server/MinecraftServer;)V"),
        require = 1)
    private void autisnautics$validateAfterLoad(GlobalPortalStorage storage, MinecraftServer server) {
        if (!server.isDedicatedServer() || server.getTickCount() > 0) {
            storage.clearAbnormalPortals(server);
        }
    }
}
