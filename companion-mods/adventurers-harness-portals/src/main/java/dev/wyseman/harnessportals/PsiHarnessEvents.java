package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.WornHarness;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Runtime attribute management, Psi Capacitor charging, and Daemon origin
 * defensive/combat bonuses for the 3-tier Psi Adventurer's Harness line.
 */
@EventBusSubscriber(modid = AdventurersHarnessPortals.MOD_ID)
public final class PsiHarnessEvents {
    private static final ResourceLocation DAEMON_HEALTH_MOD =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psi_harness_daemon_health");
    private static final ResourceLocation DAEMON_MELEE_MOD =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psi_harness_daemon_melee");

    private PsiHarnessEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack worn = WornHarness.find(player);
        PsiHarnessTiered tiered = worn.getItem() instanceof PsiHarnessTiered t ? t : null;
        boolean isDaemon = tiered != null && DaemonOriginCompat.isDaemon(player);

        // Sync Psi & Daemon transient attribute modifiers (idempotent, negligible cost).
        PsiRuntimeBridge.syncPsiAttributes(player, tiered, isDaemon);

        double healthBonus = isDaemon ? tiered.daemonMaxHealthBonus() : 0.0D;
        double meleeBonus = isDaemon ? tiered.daemonMeleeCompensation() : 0.0D;

        boolean healthChanged = syncTransientModifier(
                player.getAttribute(Attributes.MAX_HEALTH),
                DAEMON_HEALTH_MOD,
                healthBonus,
                AttributeModifier.Operation.ADD_VALUE
        );
        if (healthChanged && player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }

        syncTransientModifier(
                player.getAttribute(Attributes.ATTACK_DAMAGE),
                DAEMON_MELEE_MOD,
                meleeBonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );

        // Once per second: trickle-charge harness fuel capacitor from surplus Psi.
        if (tiered != null && player.tickCount % 20 == 0) {
            PsiRuntimeBridge.tickCapacitor(player, worn, tiered, isDaemon);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Player player)) {
            return;
        }
        ItemStack worn = WornHarness.find(player);
        if (!(worn.getItem() instanceof PsiHarnessTiered tiered)) {
            return;
        }
        float ward = tiered.daemonVectorWard();
        if (ward <= 0.0F || !DaemonOriginCompat.isDaemon(player)) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)
                || event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.setAmount(event.getAmount() * (1.0F - ward));
        }
    }

    static boolean syncTransientModifier(
            AttributeInstance instance,
            ResourceLocation id,
            double amount,
            AttributeModifier.Operation operation
    ) {
        if (instance == null) {
            return false;
        }
        AttributeModifier existing = instance.getModifier(id);
        if (Math.abs(amount) < 1.0E-6D) {
            if (existing != null) {
                instance.removeModifier(id);
                return true;
            }
            return false;
        }
        if (existing != null && Math.abs(existing.amount() - amount) < 1.0E-6D && existing.operation() == operation) {
            return false;
        }
        if (existing != null) {
            instance.removeModifier(id);
        }
        instance.addTransientModifier(new AttributeModifier(id, amount, operation));
        return true;
    }

    public static void appendPsiTooltips(PsiHarnessTiered tiered, List<Component> tooltip) {
        int basePsi = (int) Math.round(tiered.baseMaxPsiBonus());
        int baseRegen = (int) Math.round(tiered.baseRegenBonus());
        int baseDiscount = Math.round(tiered.baseSpellCostReduction() * 100.0F);

        if (baseDiscount > 0) {
            tooltip.add(Component.translatable(
                    "tooltip.adventurers_harness_portals.psi_conduit_discount",
                    basePsi, baseRegen, baseDiscount
            ).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable(
                    "tooltip.adventurers_harness_portals.psi_conduit",
                    basePsi, baseRegen
            ).withStyle(ChatFormatting.AQUA));
        }

        tooltip.add(Component.translatable(
                "tooltip.adventurers_harness_portals.psi_fuel",
                tiered.capacitorCap()
        ).withStyle(ChatFormatting.BLUE));

        boolean daemonActive = DaemonOriginCompat.isLocalClientDaemon();
        ChatFormatting headerColor = daemonActive ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_PURPLE;
        ChatFormatting bodyColor = daemonActive ? ChatFormatting.GREEN : ChatFormatting.GRAY;

        tooltip.add(Component.translatable(
                daemonActive
                        ? "tooltip.adventurers_harness_portals.daemon_bonus_active"
                        : "tooltip.adventurers_harness_portals.daemon_bonus_header"
        ).withStyle(headerColor));

        int extraPsi = (int) Math.round(tiered.daemonMaxPsiBonus());
        int extraRegen = (int) Math.round(tiered.daemonRegenBonus());
        int totalDiscount = Math.round((tiered.baseSpellCostReduction() + tiered.daemonSpellCostReduction()) * 100.0F);
        tooltip.add(Component.translatable(
                "tooltip.adventurers_harness_portals.daemon_psi_stats",
                extraPsi, extraRegen, totalDiscount
        ).withStyle(bodyColor));

        int hearts = (int) Math.round(tiered.daemonMaxHealthBonus() / 2.0D);
        int cdRed = Math.round(tiered.daemonRegenCooldownReduction() * 100.0F);
        int meleePct = Math.round((float) (tiered.daemonMeleeCompensation() * 100.0D));
        int wardPct = Math.round(tiered.daemonVectorWard() * 100.0F);

        if (tiered.psiTier() == 1) {
            tooltip.add(Component.translatable(
                    "tooltip.adventurers_harness_portals.daemon_t1_extra",
                    hearts
            ).withStyle(bodyColor));
        } else if (tiered.psiTier() == 2) {
            tooltip.add(Component.translatable(
                    "tooltip.adventurers_harness_portals.daemon_t2_extra",
                    hearts, cdRed
            ).withStyle(bodyColor));
        } else {
            tooltip.add(Component.translatable(
                    "tooltip.adventurers_harness_portals.daemon_t3_extra",
                    hearts, meleePct, cdRed, wardPct
            ).withStyle(bodyColor));
        }
    }
}
