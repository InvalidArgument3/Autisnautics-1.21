package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.Harness;
import com.kompot.adventurersharness.harness.HarnessItem;
import com.kompot.adventurersharness.harness.HarnessTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Starter Copper Adventurer's Harness:
 * - 2 upper copper limbs
 * - Climbing & grapple only (no inventory, combat, mining, building, or utility)
 * - Powered by furnace fuel or a Create Backtank (right-click in inventory to insert)
 */
public class CopperHarnessItem extends HarnessItem {
    public static final int COPPER_ARMS = 2;

    private static final ResourceLocation COPPER_LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "copper");

    public CopperHarnessItem(Item.Properties properties) {
        super(HarnessTier.IRON, properties);
    }

    @Override
    public ResourceLocation looks() {
        return COPPER_LOOKS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int before = tooltip.size();
        Harness.appendTooltip(stack, tooltip);
        // Replace the generic "X arms, YxY selection, Z reach" line with copper-specific capability lines.
        if (tooltip.size() > before) {
            tooltip.remove(tooltip.size() - 1);
        }
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.copper_arms", COPPER_ARMS)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.copper_limits")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
