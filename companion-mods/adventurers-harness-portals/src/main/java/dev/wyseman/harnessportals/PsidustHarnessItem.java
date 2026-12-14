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
 * Tier 1 Starter Psidust Adventurer's Harness:
 * - Brushed iron & matte charcoal CAD frame with luminous Psidust conduits
 * - 3 articulated limbs (upper-left, upper-right, top-center triad)
 * - Mining, building, climbing, grapple & tool/block inventory (5x5 selection, 4 reach)
 * - No combat or ranged weapon slots
 * - Powered by furnace fuel, Backtanks, Psi catalysts (Psidust/Psigem/Substances),
 *   and a built-in Psi Capacitor trickle-charged from surplus player Psi.
 */
public class PsidustHarnessItem extends HarnessItem implements PsiHarnessTiered {
    public static final int PSIDUST_ARMS = 3;
    public static final int PSIDUST_SELECTION = 5;
    public static final int PSIDUST_REACH = 4;

    private static final ResourceLocation PSIDUST_LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psidust");

    public PsidustHarnessItem(Item.Properties properties) {
        super(HarnessTier.IRON, properties);
    }

    @Override
    public ResourceLocation looks() {
        return PSIDUST_LOOKS;
    }

    @Override
    public int psiTier() {
        return 1;
    }

    @Override
    public double baseMaxPsiBonus() {
        return 250.0D;
    }

    @Override
    public double daemonMaxPsiBonus() {
        return 500.0D;
    }

    @Override
    public double baseRegenBonus() {
        return 2.0D;
    }

    @Override
    public double daemonRegenBonus() {
        return 5.0D;
    }

    @Override
    public float baseSpellCostReduction() {
        return 0.0F;
    }

    @Override
    public float daemonSpellCostReduction() {
        return 0.10F;
    }

    @Override
    public float daemonRegenCooldownReduction() {
        return 0.0F;
    }

    @Override
    public float daemonOverflowRecoveryBonus() {
        return 0.0F;
    }

    @Override
    public double daemonMaxHealthBonus() {
        return 2.0D;
    }

    @Override
    public double daemonMeleeCompensation() {
        return 0.0D;
    }

    @Override
    public float daemonVectorWard() {
        return 0.0F;
    }

    @Override
    public int capacitorCap() {
        return 400;
    }

    @Override
    public int capacitorGainPerSec() {
        return 40;
    }

    @Override
    public int baseCapacitorPsiCost() {
        return 60;
    }

    @Override
    public int daemonCapacitorPsiCost() {
        return 40;
    }

    @Override
    public float capacitorPsiThreshold() {
        return 0.75F;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (PsiHarnessFuel.tryBundleInsertOnOther(stack, slot, action, player)) {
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
        if (PsiHarnessFuel.tryBundleInsertOtherOnMe(stack, other, slot, action, player, access)) {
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
                "tooltip.adventurers_harness_portals.psidust_arms",
                PSIDUST_ARMS,
                PSIDUST_SELECTION,
                PSIDUST_REACH
        ).withStyle(ChatFormatting.GOLD));
        PsiHarnessEvents.appendPsiTooltips(this, tooltip);
    }
}
