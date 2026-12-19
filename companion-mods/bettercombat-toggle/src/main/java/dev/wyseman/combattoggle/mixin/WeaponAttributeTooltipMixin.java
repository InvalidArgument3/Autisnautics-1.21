package dev.wyseman.combattoggle.mixin;

import dev.wyseman.combattoggle.CombatToggleState;
import java.util.List;
import net.bettercombat.client.WeaponAttributeTooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hide Better Combat's weapon range tooltip while the local player is in vanilla mode. */
@Mixin(value = WeaponAttributeTooltip.class, remap = false)
public abstract class WeaponAttributeTooltipMixin {
    @Inject(method = "modifyTooltip", at = @At("HEAD"), cancellable = true)
    private static void combattoggle$hideRangeTooltip(ItemStack stack, List<Component> tooltip, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !CombatToggleState.isBetterCombat(player)) {
            ci.cancel();
        }
    }
}
