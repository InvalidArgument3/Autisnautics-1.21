package dev.wyseman.packfixes.mixin;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.nred.nuclearcraft.radiation.RadiationRenders", remap = false)
abstract class RadHudMixin {
    // NuclearCraft NeoHaul does not check options.hideGui before drawing the rad counter overlay.
    @Inject(method = "addRadiationInfo", at = @At("HEAD"), cancellable = true)
    private void packfixes$hideWhenHudHidden(RenderGuiLayerEvent.Post event, CallbackInfo ci) {
        if (Minecraft.getInstance().options.hideGui) {
            ci.cancel();
        }
    }
}
