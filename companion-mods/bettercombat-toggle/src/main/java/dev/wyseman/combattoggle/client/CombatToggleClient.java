package dev.wyseman.combattoggle.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wyseman.combattoggle.CombatToggle;
import dev.wyseman.combattoggle.CombatToggleState;
import dev.wyseman.combattoggle.ToggleStatePayload;
import java.lang.ref.WeakReference;
import net.bettercombat.client.BetterCombatClientMod;
import net.bettercombat.logic.WeaponSwing;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public final class CombatToggleClient {
    private static final ModConfigSpec.BooleanValue BETTER_COMBAT;
    private static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        BETTER_COMBAT = builder
            .comment("Remembered choice of the combat toggle keybind: true = Better Combat, false = vanilla combat.")
            .define("betterCombatEnabled", true);
        SPEC = builder.build();
    }

    public static final KeyMapping TOGGLE = new KeyMapping(
        "key.autisnautics_combat_toggle.toggle",
        KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        InputConstants.UNKNOWN.getValue(),
        "key.categories.autisnautics_combat_toggle"
    );

    /** True once the connected server has told Better Combat to switch itself on (its config sync arrived). */
    private static volatile boolean serverHasBetterCombat;
    private static WeakReference<LocalPlayer> lastPlayer = new WeakReference<>(null);
    private static int upswingOnlyStartTick = -1;

    private CombatToggleClient() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC, "autisnautics_combat_toggle-client.toml");
        modBus.addListener(CombatToggleClient::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(CombatToggleClient::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(CombatToggleClient::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(CombatToggleClient::onClientTick);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    private static boolean wantsBetterCombat() {
        try {
            return BETTER_COMBAT.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        LocalPlayer player = event.getPlayer();
        boolean on = wantsBetterCombat();
        clearState(Minecraft.getInstance(), player, false);
        lastPlayer = new WeakReference<>(player);
        CombatToggleState.setClient(player.getUUID(), on);
        applyBetterCombatFlag(on);
        PacketDistributor.sendToServer(new ToggleStatePayload(on));
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        clearState(mc, event.getPlayer() != null ? event.getPlayer() : mc.player, false);
        lastPlayer = new WeakReference<>(null);
        serverHasBetterCombat = false;
        CombatToggleState.clearClient();
    }

    /** Called by ClientNetworkMixin after Better Combat finished handling the server's config sync. */
    public static void onBetterCombatConfigSync() {
        serverHasBetterCombat = true;
        // Arrives in the configuration phase, before the player exists, so use the saved choice.
        applyBetterCombatFlag(wantsBetterCombat());
    }

    /**
     * Better Combat's own client master switch ({@code BetterCombatClientMod.ENABLED}) is what its
     * attack, mining and use-item hooks check first. Only raise it when the server really runs Better Combat.
     */
    private static void applyBetterCombatFlag(boolean on) {
        BetterCombatClientMod.ENABLED = on && serverHasBetterCombat;
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            if (lastPlayer.get() != null) {
                clearState(mc, null, false);
                lastPlayer = new WeakReference<>(null);
            }
            return;
        }
        if (lastPlayer.get() != player) {
            clearState(mc, player, false);
            lastPlayer = new WeakReference<>(player);
        }
        while (TOGGLE.consumeClick()) {
            toggle(mc, player);
        }
        checkStuckSwing(mc, player);
    }

    private static void checkStuckSwing(Minecraft mc, LocalPlayer player) {
        WeaponSwing ongoing = BetterCombatClientState.getOngoingSwing(mc);
        ItemStack upswing = BetterCombatClientState.getUpswingStack(mc);
        if (ongoing != null) {
            upswingOnlyStartTick = -1;
            int elapsed = player.tickCount - ongoing.startedAt();
            int limit = Math.max(ongoing.durationTicks() * 2, 40);
            if (!CombatToggleState.isBetterCombat(player) || elapsed < 0 || elapsed > limit) {
                clearState(mc, player, true);
            }
        } else if (upswing != null) {
            if (!CombatToggleState.isBetterCombat(player)) {
                clearState(mc, player, true);
            } else if (upswingOnlyStartTick < 0) {
                upswingOnlyStartTick = player.tickCount;
            } else {
                int elapsed = player.tickCount - upswingOnlyStartTick;
                if (elapsed < 0 || elapsed > 40) {
                    clearState(mc, player, true);
                }
            }
        } else {
            upswingOnlyStartTick = -1;
        }
    }

    private static void clearState(Minecraft mc, LocalPlayer player, boolean sendStopPacket) {
        upswingOnlyStartTick = -1;
        BetterCombatClientState.clearSwingState(mc, player, sendStopPacket);
    }

    private static void toggle(Minecraft mc, LocalPlayer player) {
        boolean on = !CombatToggleState.isBetterCombat(player);
        // Clear any leftover swing state when switching in either direction.
        clearState(mc, player, true);
        CombatToggleState.setClient(player.getUUID(), on);
        applyBetterCombatFlag(on);
        BETTER_COMBAT.set(on);
        SPEC.save();
        PacketDistributor.sendToServer(new ToggleStatePayload(on));
        player.resetAttackStrengthTicker();
        player.displayClientMessage(Component.translatable(
            on ? "message.autisnautics_combat_toggle.better_combat" : "message.autisnautics_combat_toggle.vanilla"), true);
    }
}
