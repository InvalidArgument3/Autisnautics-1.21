package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.menu.HarnessMenu;
import dev.wyseman.harnessportals.CopperSlotControl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = HarnessMenu.Filtered.class, remap = false)
public abstract class HarnessMenuFilteredMixin implements CopperSlotControl {
    @Shadow
    @Final
    @Mutable
    private boolean enabled;

    @Override
    public void harnessportals$disable() {
        this.enabled = false;
    }
}
