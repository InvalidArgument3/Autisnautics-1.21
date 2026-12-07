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
 * Starter Greatwood Thaumaturge's Harness:
 * - Carved Greatwood & Copper magic-wood frame with raw Amber/Vis crystal core
 * - 3 articulated Greatwood arcane limbs (upper-left, upper-right, top-center triad)
 * - Supports mining, building, climbing, grapple, and tool/block inventory (5x5 selection, 4 reach)
 * - No combat or ranged weapon slots
 * - Accepts burnables, Alumentum, and energy/fire Vis crystals (Ignis, Lux, Praecantatio, Potentia, Auram)
 */
public class GreatwoodHarnessItem extends HarnessItem {
    public static final int GREATWOOD_ARMS = 3;
    public static final int GREATWOOD_SELECTION = 5;
    public static final int GREATWOOD_REACH = 4;

    private static final ResourceLocation GREATWOOD_LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "greatwood");

    public GreatwoodHarnessItem(Item.Properties properties) {
        super(HarnessTier.IRON, properties);
    }

    @Override
    public ResourceLocation looks() {
        return GREATWOOD_LOOKS;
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
        int before = tooltip.size();
        Harness.appendTooltip(stack, tooltip);
        if (tooltip.size() > before) {
            tooltip.remove(tooltip.size() - 1);
        }
        tooltip.add(Component.translatable(
                "tooltip.adventurers_harness_portals.greatwood_arms",
                GREATWOOD_ARMS,
                GREATWOOD_SELECTION,
                GREATWOOD_REACH
        ).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_crystal_fuel")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.greatwood_fuel")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
