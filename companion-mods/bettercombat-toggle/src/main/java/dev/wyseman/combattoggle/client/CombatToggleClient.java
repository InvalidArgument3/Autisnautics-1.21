package dev.wyseman.combattoggle.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wyseman.combattoggle.CombatToggle;
import dev.wyseman.combattoggle.CombatToggleState;
import dev.wyseman.combattoggle.ToggleStatePayload;
import net.bettercombat.api.MinecraftClient_BetterCombat;
import net.bettercombat.client.BetterCombatClientMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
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
        boolean on = wantsBetterCombat();
        CombatToggleState.setClient(event.getPlayer().getUUID(), on);
        applyBetterCombatFlag(on);
        PacketDistributor.sendToServer(new ToggleStatePayload(on));
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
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
        while (TOGGLE.consumeClick()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null) {
                continue;
            }
            toggle(player);
        }
    }

    private static void toggle(LocalPlayer player) {
        boolean on = !CombatToggleState.isBetterCombat(player);
        if (!on) {
            // Drop any half-finished Better Combat swing so it cannot land after the switch.
            ((MinecraftClient_BetterCombat) Minecraft.getInstance()).cancelUpswing();
        }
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
