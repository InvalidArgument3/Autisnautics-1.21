package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.HarnessData;
import com.kompot.adventurersharness.harness.WornHarness;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import vazkii.psi.api.cad.RegenPsiEvent;
import vazkii.psi.api.event.PsiEvents;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.common.attribute.base.ModAttributes;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PsiPlayerData;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Isolated Psi runtime bridge for PsiEvents listeners, Psi attribute syncing,
 * and Psi Capacitor trickle-charging. Only loaded when Psi is installed.
 */
public final class PsiRuntimeBridge {
    private static final ResourceLocation TOTAL_PSI_MOD =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psi_harness_total_psi");
    private static final ResourceLocation REGEN_PSI_MOD =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psi_harness_regen");

    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);

    private PsiRuntimeBridge() {
    }

    public static void registerPsiEvents() {
        if (!ModList.get().isLoaded("psi") || !REGISTERED.compareAndSet(false, true)) {
            return;
        }
        Inner.register();
    }

    public static void syncPsiAttributes(ServerPlayer player, PsiHarnessTiered tiered, boolean isDaemon) {
        if (!ModList.get().isLoaded("psi")) {
            return;
        }
        Inner.syncAttributes(player, tiered, isDaemon);
    }

    public static void tickCapacitor(ServerPlayer player, ItemStack worn, PsiHarnessTiered tiered, boolean isDaemon) {
        if (!ModList.get().isLoaded("psi")) {
            return;
        }
        Inner.tickCapacitor(player, worn, tiered, isDaemon);
    }

    private static final class Inner {
        private static void register() {
            PsiEvents.register(PreSpellCastEvent.class, Inner::onPreSpellCast);
            PsiEvents.register(RegenPsiEvent.class, Inner::onRegenPsi);
        }

        private static void onPreSpellCast(PreSpellCastEvent event) {
            Player player = event.getPlayer();
            if (player == null) {
                return;
            }
            ItemStack worn = WornHarness.find(player);
            if (!(worn.getItem() instanceof PsiHarnessTiered tiered)) {
                return;
            }
            boolean isDaemon = DaemonOriginCompat.isDaemon(player);

            float costReduction = tiered.baseSpellCostReduction()
                    + (isDaemon ? tiered.daemonSpellCostReduction() : 0.0F);
            int cost = event.getCost();
            if (cost > 0 && costReduction > 0.0F) {
                int reduced = Math.max(1, Math.round(cost * (1.0F - costReduction)));
                event.setCost(reduced);
            }

            if (isDaemon && tiered.daemonRegenCooldownReduction() > 0.0F) {
                int cd = event.getCooldown();
                if (cd > 0) {
                    int reducedCd = Math.max(0, Math.round(cd * (1.0F - tiered.daemonRegenCooldownReduction())));
                    event.setCooldown(reducedCd);
                }
            }
        }

        private static void onRegenPsi(RegenPsiEvent event) {
            Player player = event.getPlayer();
            if (player == null) {
                return;
            }
            ItemStack worn = WornHarness.find(player);
            if (!(worn.getItem() instanceof PsiHarnessTiered tiered)) {
                return;
            }
            if (!DaemonOriginCompat.isDaemon(player)) {
                return;
            }

            // Accelerate overflow lockout recovery for Daemon wearers on Tier 2/3.
            float overflowBonus = tiered.daemonOverflowRecoveryBonus();
            if (event.wasOverflowed() && overflowBonus > 0.0F && event.getRegenCooldown() <= 0) {
                int extra = Math.max(1, Math.round(event.getBaseRegenRate() * overflowBonus));
                event.addRegen(extra);
            }

            // Trim extra regen cooldown ticks (e.g. from taking damage or casting) on Tier 2/3.
            float cdReduction = tiered.daemonRegenCooldownReduction();
            int cd = event.getRegenCooldown();
            if (cd > 1 && cdReduction > 0.0F) {
                int interval = cdReduction >= 0.35F ? 3 : 4;
                if (player.tickCount % interval == 0) {
                    event.setRegenCooldown(cd - 1);
                }
            }
        }

        private static void syncAttributes(ServerPlayer player, PsiHarnessTiered tiered, boolean isDaemon) {
            double totalBonus = tiered != null
                    ? tiered.baseMaxPsiBonus() + (isDaemon ? tiered.daemonMaxPsiBonus() : 0.0D)
                    : 0.0D;
            double regenBonus = tiered != null
                    ? tiered.baseRegenBonus() + (isDaemon ? tiered.daemonRegenBonus() : 0.0D)
                    : 0.0D;

            PsiHarnessEvents.syncTransientModifier(
                    player.getAttribute(ModAttributes.TOTAL_PSI.holder()),
                    TOTAL_PSI_MOD,
                    totalBonus,
                    AttributeModifier.Operation.ADD_VALUE
            );
            PsiHarnessEvents.syncTransientModifier(
                    player.getAttribute(ModAttributes.REGEN.holder()),
                    REGEN_PSI_MOD,
                    regenBonus,
                    AttributeModifier.Operation.ADD_VALUE
            );
        }

        private static void tickCapacitor(ServerPlayer player, ItemStack worn, PsiHarnessTiered tiered, boolean isDaemon) {
            if (player.isCreative() || player.isSpectator()) {
                return;
            }
            int cap = tiered.capacitorCap();
            int currentCharge = HarnessData.charge(worn);
            if (currentCharge >= cap) {
                return;
            }
            PlayerData data = PsiPlayerData.get(player);
            if (data == null || data.isOverflowed()) {
                return;
            }
            int totalPsi = data.getTotalPsi();
            int availPsi = data.getAvailablePsi();
            float threshold = Math.max(0.25F, tiered.capacitorPsiThreshold() - (isDaemon ? 0.10F : 0.0F));
            int psiCost = isDaemon ? tiered.daemonCapacitorPsiCost() : tiered.baseCapacitorPsiCost();
            if (totalPsi <= 0 || availPsi < Math.round(totalPsi * threshold) || availPsi <= psiCost) {
                return;
            }

            int gain = isDaemon ? Math.round(tiered.capacitorGainPerSec() * 1.5F) : tiered.capacitorGainPerSec();
            int nextCharge = Math.min(cap, currentCharge + gain);
            int nextMax = Math.max(HarnessData.chargeMax(worn), cap);
            data.deductPsi(psiCost, 0, true);
            HarnessData.setCharge(worn, nextCharge, nextMax);
        }
    }
}
