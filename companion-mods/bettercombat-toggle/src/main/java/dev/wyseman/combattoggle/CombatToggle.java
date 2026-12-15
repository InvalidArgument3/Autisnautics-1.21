package dev.wyseman.combattoggle;

import dev.wyseman.combattoggle.client.CombatToggleClient;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@Mod(CombatToggle.MODID)
public class CombatToggle {
    public static final String MODID = "autisnautics_combat_toggle";

    public CombatToggle(IEventBus modBus, ModContainer container) {
        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(CombatToggle::onLogin);
        NeoForge.EVENT_BUS.addListener(CombatToggle::onLogout);
        NeoForge.EVENT_BUS.addListener(CombatToggle::onServerStopped);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CombatToggleClient.init(modBus, container);
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        // Not .optional(): a client without this mod cannot join a server that has it, and vice versa.
        event.registrar("1").playToServer(
            ToggleStatePayload.TYPE,
            ToggleStatePayload.STREAM_CODEC,
            CombatToggle::handleToggle
        );
    }

    private static void handleToggle(ToggleStatePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (CombatToggleState.setServer(player.getUUID(), payload.betterCombat())) {
            // Switching mode resets the attack cooldown, so toggling cannot be used to dodge the swing timer.
            player.resetAttackStrengthTicker();
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatToggleState.forgetServer(player.getUUID());
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatToggleState.forgetServer(player.getUUID());
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        CombatToggleState.clearServer();
    }
}
