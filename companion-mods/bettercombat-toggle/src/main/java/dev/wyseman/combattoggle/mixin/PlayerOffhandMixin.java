package dev.wyseman.combattoggle.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.wyseman.combattoggle.CombatToggleState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Better Combat's {@code PlayerEntityMixin} injects at HEAD of {@code Player.getItemBySlot} (priority
 * 1000) and returns {@link ItemStack#EMPTY} for {@link EquipmentSlot#OFFHAND} while holding a
 * two-handed weapon. Because this mixin config uses priority 1500, wrapping here runs outside that
 * inject and returns the real offhand stack when the player is in vanilla mode.
 */
@Mixin(Player.class)
public abstract class PlayerOffhandMixin {
    @WrapMethod(method = "getItemBySlot")
    private ItemStack combattoggle$preserveOffhand(EquipmentSlot slot, Operation<ItemStack> original) {
        Player self = (Player) (Object) this;
        if (slot == EquipmentSlot.OFFHAND && !CombatToggleState.isBetterCombat(self)) {
            return self.getInventory().offhand.get(0);
        }
        return original.call(slot);
    }
}
