package dev.wyseman.combattoggle;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.bettercombat.api.CombatFlags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Which combat system a player uses. Better Combat is the default for everyone.
 *
 * <p>Server side the choice is keyed by the connection's own player (never by a UUID inside the
 * packet), so one client cannot flip another player's mode. The server mirrors the choice into bit 2
 * ({@code 0x04}) of Better Combat's synced {@link CombatFlags} byte so remote clients see the right
 * mode without colliding with Better Combat's {@link CombatFlags#TAG_DISABLED} ({@code 1}) or
 * {@link CombatFlags#API_DISABLED} ({@code 2}). Client side the local player's state is immediately
 * authoritative; remote players read the synced flag.
 */
public final class CombatToggleState {
    /**
     * Bit 2 ({@code 0x04}) in Better Combat's synced {@link CombatFlags} byte.
     * Bits 0 ({@code TAG_DISABLED = 1}, overwritten each server tick from entity tags) and 1
     * ({@code API_DISABLED = 2}, used by {@link CombatFlags#setAttacksDisabled}) are reserved by
     * Better Combat 2.4.0+1.21.1, and {@link CombatFlags#isAttackDisabled} only checks {@code & 3}.
     */
    public static final byte VANILLA_COMBAT_FLAG = 1 << 2;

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
            if (local != null && local.equals(player.getUUID())) {
                return clientBetterCombat;
            }
            return (CombatFlags.get(player) & VANILLA_COMBAT_FLAG) == 0;
        }
        return true;
    }

    /** @return true when the stored mode changed. */
    static boolean setServer(UUID id, boolean betterCombat) {
        return betterCombat ? SERVER_VANILLA.remove(id) : SERVER_VANILLA.add(id);
    }

    static boolean isServerBetterCombat(UUID id) {
        return !SERVER_VANILLA.contains(id);
    }

    static void syncCombatFlag(ServerPlayer player) {
        setCombatFlag(player, isServerBetterCombat(player.getUUID()));
    }

    static void setCombatFlag(ServerPlayer player, boolean betterCombat) {
        byte flags = CombatFlags.get(player);
        byte updated = betterCombat
            ? (byte) (flags & ~VANILLA_COMBAT_FLAG)
            : (byte) (flags | VANILLA_COMBAT_FLAG);
        if (updated != flags) {
            CombatFlags.set(player, updated);
        }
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
