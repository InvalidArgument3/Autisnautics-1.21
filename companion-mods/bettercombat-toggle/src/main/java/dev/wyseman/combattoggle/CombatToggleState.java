package dev.wyseman.combattoggle;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Which combat system a player uses. Better Combat is the default for everyone.
 *
 * <p>Server side the choice is keyed by the connection's own player (never by a UUID inside the
 * packet), so one client cannot flip another player's mode. Client side only the local player has a
 * choice; every other client-side player entity is treated as Better Combat (the server decides what
 * they actually do).
 */
public final class CombatToggleState {
    private static final Set<UUID> SERVER_VANILLA = ConcurrentHashMap.newKeySet();

    private static volatile boolean clientBetterCombat = true;
    private static volatile UUID clientPlayerId;

    private CombatToggleState() {}

    public static boolean isBetterCombat(Player player) {
        if (player instanceof ServerPlayer) {
            return !SERVER_VANILLA.contains(player.getUUID());
        }
        if (player.level().isClientSide) {
            UUID local = clientPlayerId;
            return local == null || !local.equals(player.getUUID()) || clientBetterCombat;
        }
        return true;
    }

    /** @return true when the stored mode changed. */
    static boolean setServer(UUID id, boolean betterCombat) {
        return betterCombat ? SERVER_VANILLA.remove(id) : SERVER_VANILLA.add(id);
    }

    static void forgetServer(UUID id) {
        SERVER_VANILLA.remove(id);
    }

    static void clearServer() {
        SERVER_VANILLA.clear();
    }

    public static void setClient(UUID localPlayer, boolean betterCombat) {
        clientPlayerId = localPlayer;
        clientBetterCombat = betterCombat;
    }

    public static void clearClient() {
        clientPlayerId = null;
        clientBetterCombat = true;
    }
}
