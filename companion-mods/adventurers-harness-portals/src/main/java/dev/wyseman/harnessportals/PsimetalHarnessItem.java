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
 * Tier 2 Standard Psimetal Adventurer's Harness:
 * - Diamond-tier articulated harness (5 Psimetal & Psigem cyber-arcane limbs)
 * - Rotating geometric CAD spell-grid emitter, faceted Psigem core, twin capacitor pods,
 *   swept Psimetal stabilizer fins, and chest telemetry emitter.
 * - Grants Psi capacity, regen, spell efficiency, Psi Capacitor charging, and Daemon Uplink II.
 */
public class PsimetalHarnessItem extends HarnessItem implements PsiHarnessTiered {
    private static final ResourceLocation PSIMETAL_LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psimetal");

    public PsimetalHarnessItem(Item.Properties properties) {
        super(HarnessTier.DIAMOND, properties);
    }

    @Override
    public ResourceLocation looks() {
        return PSIMETAL_LOOKS;
    }

    @Override
    public int psiTier() {
        return 2;
    }

    @Override
    public double baseMaxPsiBonus() {
        return 500.0D;
    }

    @Override
    public double daemonMaxPsiBonus() {
        return 1000.0D;
    }

    @Override
    public double baseRegenBonus() {
        return 5.0D;
    }

    @Override
    public double daemonRegenBonus() {
        return 10.0D;
    }

    @Override
    public float baseSpellCostReduction() {
        return 0.05F;
    }

    @Override
    public float daemonSpellCostReduction() {
        return 0.10F;
    }

    @Override
    public float daemonRegenCooldownReduction() {
        return 0.25F;
    }

    @Override
    public float daemonOverflowRecoveryBonus() {
        return 0.50F;
    }

    @Override
    public double daemonMaxHealthBonus() {
        return 4.0D;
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
        return 800;
    }

    @Override
    public int capacitorGainPerSec() {
        return 60;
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
        return 0.65F;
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
        Harness.appendTooltip(stack, tooltip);
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.psimetal_motif")
                .withStyle(ChatFormatting.BLUE));
        PsiHarnessEvents.appendPsiTooltips(this, tooltip);
    }
}
