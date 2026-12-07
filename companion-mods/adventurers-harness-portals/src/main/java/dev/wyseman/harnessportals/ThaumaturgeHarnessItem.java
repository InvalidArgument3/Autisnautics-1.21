package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.Harness;
import com.kompot.adventurersharness.harness.HarnessItem;
import com.kompot.adventurersharness.harness.HarnessTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Mage-themed Thaumaturge's Harness prototype:
 * - Diamond-tier articulated harness (6 Thaumium & Alchemical Brass arcane arms)
 * - Custom Thaumium, Alchemical Brass, Greatwood, and Enchanted Fabric styling
 * - Custom 3D Thaumostatic astrolabe halo, Vis crystal core, flanking essentia phials,
 *   shoulder ward spires, and front Amulet of Vis clasp rendered via HarnessRenderHooks.
 * - Accepts standard harness fuels, Alumentum, and energy/fire Vis crystals (Ignis, Lux, Praecantatio, Potentia, Auram).
 */
public class ThaumaturgeHarnessItem extends HarnessItem {
    private static final ResourceLocation THAUMATURGE_LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "thaumaturge");

    public ThaumaturgeHarnessItem(Item.Properties properties) {
        super(HarnessTier.DIAMOND, properties);
    }

    @Override
    public ResourceLocation looks() {
        return THAUMATURGE_LOOKS;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (ThaumaturgeCrystalFuel.tryBundleInsertOnOther(stack, slot, action, player)) {
            return true;
        }
        return super.overrideStackedOnOther(stack, slot, action, player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(
            ItemStack stack,
            ItemStack other,
            Slot slot,
            ClickAction action,
            Player player,
            SlotAccess access
    ) {
        if (ThaumaturgeCrystalFuel.tryBundleInsertOtherOnMe(stack, other, slot, action, player, access)) {
            return true;
        }
        return super.overrideOtherStackedOnMe(stack, other, slot, action, player, access);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Harness.appendTooltip(stack, tooltip);
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_motif")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_crystal_fuel")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_fuel")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
