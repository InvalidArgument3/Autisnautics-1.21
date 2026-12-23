package net.autisnautics.shipclaims;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class ShipClaimsCommands {
    private ShipClaimsCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("shipclaims")
                        .then(Commands.literal("list").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            return listShips(player);
                        }))
                        .then(Commands.literal("unclaim")
                                .then(Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String prefix = StringArgumentType.getString(ctx, "id");
                                    return unclaimByPrefix(player, prefix);
                                })))
                        .then(Commands.literal("unclaimall").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            return unclaimAll(player);
                        }))
        );
    }

    private static int listShips(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return 0;
        UUID playerId = player.getUUID();
        boolean isOp = player.hasPermissions(2);
        int claimed = ShipClaims.countClaimedShips(server, playerId);
        int maxShips = ShipClaimConfig.MAX_CLAIMED_SHIPS_PER_PLAYER.get();
        String quota = maxShips <= 0 ? claimed + " (Unlimited)" : claimed + " / " + maxShips;
        player.sendSystemMessage(Component.literal("Ship Claims — Your claimed ships: " + quota));

        int shown = 0;
        for (ServerLevel level : server.getAllLevels()) {
            FleetSavedData fleet = ShipClaims.attach(level);
            if (fleet == null) continue;
            for (Map.Entry<UUID, ShipRecord> entry : fleet.ships.entrySet()) {
                UUID id = entry.getKey();
                ShipRecord record = entry.getValue();
                if (!record.owner.equals(playerId)) continue;
                boolean loaded = fleet.container != null && fleet.container.getSubLevel(id) != null;
                String shortId = id.toString().substring(0, 8);
                String state = record.claimed
                        ? "Claimed (" + record.chunks.size() + " chunks, " + ShipRecord.MODE_LABELS[ShipRecord.clampMode(record.mode)] + ")"
                        : "Unclaimed";
                player.sendSystemMessage(Component.literal(
                        "  [" + shortId + "] " + record.displayName(id)
                                + " • " + level.dimension().location()
                                + " • " + state
                                + (loaded ? "" : " [unloaded]")));
                shown++;
            }
        }
        if (shown == 0) {
            player.sendSystemMessage(Component.literal("  No ship consoles registered. Place a Contraption Claim Console on an assembled ship."));
        } else if (isOp && ShipClaimConfig.OPS_BYPASS_SHIP_LIMIT.get()) {
            player.sendSystemMessage(Component.literal("  (Operator limit bypass is active.)"));
        }
        return shown;
    }

    private static int unclaimByPrefix(ServerPlayer player, String prefix) {
        MinecraftServer server = player.getServer();
        if (server == null) return 0;
        String needle = prefix.toLowerCase();
        UUID playerId = player.getUUID();
        boolean isOp = player.hasPermissions(2);

        for (ServerLevel level : server.getAllLevels()) {
            FleetSavedData fleet = ShipClaims.attach(level);
            if (fleet == null) continue;
            for (Map.Entry<UUID, ShipRecord> entry : fleet.ships.entrySet()) {
                UUID id = entry.getKey();
                ShipRecord record = entry.getValue();
                if (!record.owner.equals(playerId) && !isOp) continue;
                if (id.toString().toLowerCase().startsWith(needle)
                        || record.displayName(id).equalsIgnoreCase(prefix)) {
                    if (!record.claimed) {
                        player.sendSystemMessage(Component.literal("Ship " + record.displayName(id) + " is already unclaimed."));
                        return 0;
                    }
                    ServerSubLevel sub = fleet.container == null ? null : (ServerSubLevel) fleet.container.getSubLevel(id);
                    fleet.unclaimShip(sub, record);
                    player.sendSystemMessage(Component.literal("Unclaimed ship " + record.displayName(id) + " (" + id.toString().substring(0, 8) + ")."));
                    return 1;
                }
            }
        }
        player.sendSystemMessage(Component.literal("No matching ship found for '" + prefix + "'. Use /shipclaims list to view IDs."));
        return 0;
    }

    private static int unclaimAll(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return 0;
        UUID playerId = player.getUUID();
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            FleetSavedData fleet = ShipClaims.attach(level);
            if (fleet == null) continue;
            for (Map.Entry<UUID, ShipRecord> entry : fleet.ships.entrySet()) {
                ShipRecord record = entry.getValue();
                if (!record.owner.equals(playerId) || !record.claimed) continue;
                ServerSubLevel sub = fleet.container == null ? null : (ServerSubLevel) fleet.container.getSubLevel(entry.getKey());
                fleet.unclaimShip(sub, record);
                count++;
            }
        }
        player.sendSystemMessage(Component.literal(count == 0
                ? "You have no claimed ships."
                : "Unclaimed " + count + " ship" + (count == 1 ? "" : "s") + "."));
        return count;
    }
}
