package dev.wyseman.packfixes.mixin;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
abstract class ProfilerPieChartMixin {
    @Shadow
    @Final
    private Window window;

    // Issue #435: Center the F3+1 profiler/memory breakdown piechart on screen for better visibility.
    @ModifyVariable(method = "renderFpsMeter", at = @At("STORE"), ordinal = 1)
    private int packfixes$centerPieChartX(int x) {
        return this.window.getWidth() / 2;
    }

    @ModifyVariable(method = "renderFpsMeter", at = @At("STORE"), ordinal = 2)
    private int packfixes$centerPieChartY(int y) {
        return this.window.getHeight() / 2;
    }
}
