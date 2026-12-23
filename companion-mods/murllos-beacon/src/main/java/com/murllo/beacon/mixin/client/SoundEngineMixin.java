package com.murllo.beacon.mixin.client;

import com.murllo.beacon.client.DistantBeaconSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @Inject(method = "calculatePitch", at = @At("HEAD"), cancellable = true)
    private void murllo$allowDeepBeaconPitch(SoundInstance instance, CallbackInfoReturnable<Float> cir) {
        if (instance instanceof DistantBeaconSoundInstance) {
            cir.setReturnValue(Mth.clamp(instance.getPitch(), 0.25f, 2.0f));
        }
    }
}
