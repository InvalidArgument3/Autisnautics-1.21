package dev.wyseman.harnessportals;

import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import com.cyberday1.neoorigins.client.ClientOriginState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.Map;

/**
 * Safe NeoOrigins integration for detecting the AutisOrigins Daemon origin
 * (autisorigins:daemon) on both server and client without risking classloading
 * client-only NeoOrigins classes on dedicated servers.
 */
public final class DaemonOriginCompat {
    public static final ResourceLocation DAEMON_ORIGIN =
            ResourceLocation.fromNamespaceAndPath("autisorigins", "daemon");

    private DaemonOriginCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded("neoorigins");
    }

    public static boolean isDaemon(Player player) {
        if (player == null || !isLoaded()) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            return ServerCheck.isDaemon(serverPlayer);
        }
        if (player.level().isClientSide() && FMLEnvironment.dist == Dist.CLIENT) {
            return ClientCheck.isLocalPlayerDaemon();
        }
        return false;
    }

    public static boolean isLocalClientDaemon() {
        if (!isLoaded() || FMLEnvironment.dist != Dist.CLIENT) {
            return false;
        }
        return ClientCheck.isLocalPlayerDaemon();
    }

    private static final class ServerCheck {
        private static boolean isDaemon(ServerPlayer player) {
            try {
                Map<ResourceLocation, ResourceLocation> origins = NeoOriginsAPI.getOrigins(player);
                return origins != null && origins.containsValue(DAEMON_ORIGIN);
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    private static final class ClientCheck {
        private static boolean isLocalPlayerDaemon() {
            try {
                Map<ResourceLocation, ResourceLocation> origins = ClientOriginState.getOrigins();
                return origins != null && origins.containsValue(DAEMON_ORIGIN);
            } catch (Throwable ignored) {
                return false;
            }
        }
    }
}
