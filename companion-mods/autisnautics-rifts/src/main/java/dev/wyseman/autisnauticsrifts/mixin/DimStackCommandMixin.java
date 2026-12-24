package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.StackMaintenance;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackInfo;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackManagement;

@Mixin(value = DimStackManagement.RemoteCallables.class, remap = false)
public abstract class DimStackCommandMixin {
    // The last RETURN follows IP's permission checks and preset write.
    @Inject(method = "serverRemoveDimStack", at = @At("TAIL"), require = 1)
    private static void autisnautics$removed(ServerPlayer player, CallbackInfo ci) {
        StackMaintenance.command(player, false);
    }

    @Inject(method = "serverSetupDimStack", at = @At("TAIL"), require = 1)
    private static void autisnautics$applied(ServerPlayer player, DimStackInfo stack, CallbackInfo ci) {
        StackMaintenance.command(player, true);
    }
}
