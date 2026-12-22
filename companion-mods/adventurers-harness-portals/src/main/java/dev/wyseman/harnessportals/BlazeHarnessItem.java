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
 * Blaze Burner Adventurer's Harness (Create late-game tier above the Brass Adventurer's Harness):
 * - Diamond-tier articulated harness (5 brass-and-blaze-rod limbs) with a Create-style blaze burner
 *   cage and a live blaze on its back.
 * - Three of its five arms each carry a Create Potato Cannon as an arm gun (centre arm + one mirrored pair), using the
 *   Adventurer's Harness ranged system with Create's own ammo, damage and reload; the other two stay utility arms.
 * - Burns normal furnace fuel; Blaze Cake / Blaze Roll / blaze rods and powder burn 1.5x as long.
 * - Heat levels: Kindled (any fuel) and Superheated (Blaze Cake or Blaze Roll loaded). See {@link BlazeHeat}
 *   and {@link BlazeHarnessEvents} for the bonuses.
 */
public class BlazeHarnessItem extends HarnessItem {
    /** Create potato cannons the harness carries: the centre arm and one mirrored pair of arms (see BlazeArms). */
    public static final int CANNON_SLOTS = 3;
    /** Ammo slots per cannon slot (the warrior ranged layout). */
    public static final int AMMO_COLUMNS = 2;

    private static final ResourceLocation BLAZE_LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "blaze");

    public BlazeHarnessItem(Item.Properties properties) {
        super(HarnessTier.DIAMOND, properties);
    }

    @Override
    public ResourceLocation looks() {
        return BLAZE_LOOKS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Harness.appendTooltip(stack, tooltip);
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.blaze_motif")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.blaze_kindled")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.blaze_superheated",
                BlazeHarnessEvents.SUPERHEAT_ARMOR, BlazeHarnessEvents.AURA_RADIUS)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.blaze_cannons", CANNON_SLOTS)
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.blaze_fuel")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        BlazeHeat.Level level = BlazeHeat.levelOf(stack);
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.blaze_heat."
                + level.name().toLowerCase(java.util.Locale.ROOT)).withStyle(switch (level) {
            case SUPERHEATED -> ChatFormatting.AQUA;
            case KINDLED -> ChatFormatting.GOLD;
            case COLD -> ChatFormatting.DARK_GRAY;
        }));
    }
}
