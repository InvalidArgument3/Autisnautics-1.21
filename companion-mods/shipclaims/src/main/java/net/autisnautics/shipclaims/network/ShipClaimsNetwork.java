package net.autisnautics.shipclaims.network;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.autisnautics.shipclaims.FleetSavedData;
import net.autisnautics.shipclaims.PartyAccessBridge;
import net.autisnautics.shipclaims.ShipClaimConfig;
import net.autisnautics.shipclaims.ShipClaims;
import net.autisnautics.shipclaims.ShipRecord;
import net.autisnautics.shipclaims.client.ShipClaimsClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ShipClaimsNetwork {
    private static final String PROTOCOL_VERSION = "2";

    private ShipClaimsNetwork() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(ConsoleStatePayload.TYPE, ConsoleStatePayload.STREAM_CODEC, ShipClaimsNetwork::handleClientState);
        registrar.playToServer(ConsoleActionPayload.TYPE, ConsoleActionPayload.STREAM_CODEC, ShipClaimsNetwork::handleServerAction);
    }

    private static void handleClientState(ConsoleStatePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ShipClaimsClient.handleStatePayload(payload);
            }
        });
    }

    private static void handleServerAction(ConsoleActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!(player.level() instanceof ServerLevel level)) return;
            BlockPos pos = payload.consolePos();
            if (!player.canInteractWithBlock(pos, 6.0)) {
                player.displayClientMessage(Component.literal("Move closer to the Contraption Claim Console."), true);
                return;
            }
            ServerSubLevel sub = ShipClaims.ship(level, pos);
            ShipRecord ship = ShipClaims.find(level, pos);
            FleetSavedData fleet = ShipClaims.attach(level);
            if (sub == null || ship == null || fleet == null || !ship.admin(player)) {
                return;
            }

            MinecraftServer server = level.getServer();
            boolean isOp = player.hasPermissions(2);
            boolean opsBypass = ShipClaimConfig.OPS_BYPASS_SHIP_LIMIT.get();
            String message = "";
            boolean isError = false;
            boolean initialClaim = false;

            switch (payload.actionType()) {
                case ConsoleActionPayload.ACTION_TOGGLE_CLAIM -> {
                    if (ship.claimed) {
                        fleet.unclaimShip(sub, ship);
                        message = "Ship unclaimed. Slot released.";
                    } else {
                        int used = ShipClaims.countClaimedShips(server, ship.owner);
                        int max = ShipClaimConfig.MAX_CLAIMED_SHIPS_PER_PLAYER.get();
                        if (!FleetSavedData.canClaimAnotherShip(used, max, isOp, opsBypass)) {
                            message = "Ship claim limit reached (" + used + " / " + max + "). Unclaim another ship first.";
                            isError = true;
                        } else {
                            ship.claimed = true;
                            initialClaim = true;
                        }
                    }
                }
                case ConsoleActionPayload.ACTION_SET_MODE -> {
                    int nextMode = ShipRecord.clampMode(payload.intValue());
                    ship.mode = nextMode;
                    message = "Access mode set to " + ShipRecord.MODE_LABELS[nextMode] + ".";
                }
                case ConsoleActionPayload.ACTION_TOGGLE_PLOT_LOAD -> {
                    if (!ShipClaimConfig.ALLOW_PLOT_CHUNK_FORCE_LOAD.get()) {
                        message = "Plot chunk loading is disabled in shipclaims-server.toml.";
                        isError = true;
                    } else if (!ship.claimed) {
                        message = "Claim this ship before enabling plot loading.";
                        isError = true;
                    } else if (ship.load) {
                        if (ship.simulate) {
                            fleet.container.removeForceLoadTicket(sub, ShipClaims.TICKET, true);
                            ship.simulate = false;
                        }
                        ship.load = false;
                        message = "Plot chunk loading disabled.";
                    } else {
                        int usedFl = ShipClaims.countForceloadedShips(server, ship.owner);
                        int maxFl = ShipClaimConfig.MAX_FORCELOADED_SHIPS_PER_PLAYER.get();
                        if (!FleetSavedData.canForceloadAnotherShip(usedFl, maxFl, isOp, opsBypass)) {
                            message = "Force-loaded ship limit reached (" + usedFl + " / " + maxFl + ").";
                            isError = true;
                        } else {
                            ship.load = true;
                            message = "Plot chunk loading enabled.";
                        }
                    }
                }
                case ConsoleActionPayload.ACTION_TOGGLE_PHYSICS -> {
                    if (!ShipClaimConfig.ALLOW_PHYSICS_FORCE_LOAD.get()) {
                        message = "Physics tickets are disabled in shipclaims-server.toml.";
                        isError = true;
                    } else if (!ship.claimed || !ship.load) {
                        message = "Claim the ship and enable plot loading first.";
                        isError = true;
                    } else if (ship.simulate) {
                        fleet.container.removeForceLoadTicket(sub, ShipClaims.TICKET, true);
                        ship.simulate = false;
                        message = "Physics simulation ticket disabled.";
                    } else {
                        ship.simulate = true;
                        message = "Physics simulation ticket enabled.";
                    }
                }
                case ConsoleActionPayload.ACTION_CHECK_COVERAGE -> {
                    if (!ship.claimed) {
                        int chunks = fleet.collectWantedChunks(sub, ship).size();
                        message = "Unclaimed (" + chunks + " plot chunk" + (chunks == 1 ? "" : "s") + " ready to protect).";
                    }
                }
                case ConsoleActionPayload.ACTION_SET_NAME -> {
                    String clean = ShipRecord.sanitizeName(payload.textValue());
                    ship.name = clean;
                    if (!clean.isEmpty()) {
                        sub.setName(clean);
                        message = "Ship renamed to \"" + clean + "\".";
                    } else {
                        message = "Custom ship name cleared.";
                    }
                }
                case ConsoleActionPayload.ACTION_ADD_TRUSTED -> {
                    if (ship.trusted.size() >= ShipRecord.MAX_TRUSTED_PLAYERS) {
                        message = "Trusted player list is full (" + ShipRecord.MAX_TRUSTED_PLAYERS + " max).";
                        isError = true;
                    } else {
                        Optional<GameProfile> targetOpt = PartyAccessBridge.lookupPlayerByName(server, payload.textValue());
                        if (targetOpt.isEmpty()) {
                            message = "Player \"" + payload.textValue().trim() + "\" not found (must be online or known to server).";
                            isError = true;
                        } else {
                            GameProfile target = targetOpt.get();
                            if (target.getId().equals(ship.owner)) {
                                message = "The ship owner already has full access.";
                                isError = true;
                            } else if (!ship.trusted.add(target.getId())) {
                                message = target.getName() + " is already trusted on this ship.";
                            } else {
                                message = "Added " + target.getName() + " to trusted players.";
                            }
                        }
                    }
                }
                case ConsoleActionPayload.ACTION_REMOVE_TRUSTED -> {
                    UUID targetId = payload.targetUuid();
                    if (ship.trusted.remove(targetId)) {
                        message = "Removed " + PartyAccessBridge.resolveUsername(server, targetId) + " from trusted players.";
                    } else {
                        message = "Player was not in the trusted list.";
                    }
                }
                case ConsoleActionPayload.ACTION_TOGGLE_OPAC_ALLY -> {
                    if (!player.getUUID().equals(ship.owner)) {
                        message = "Only the ship owner can change OPAC party alliances.";
                        isError = true;
                    } else {
                        message = PartyAccessBridge.toggleOpacPartyAlly(ShipClaims.api, ship.owner, payload.targetUuid());
                    }
                }
                case ConsoleActionPayload.ACTION_REFRESH -> {
                    // Pure state refresh
                }
                default -> {
                    return;
                }
            }

            if (ship.claimed) {
                String syncError = fleet.sync(sub, ship);
                if (syncError != null) {
                    message = syncError;
                    isError = true;
                    if (initialClaim) {
                        fleet.unclaimShip(sub, ship);
                    }
                } else if (initialClaim) {
                    int n = ship.chunks.size();
                    message = "Ship claimed — " + n + " plot chunk" + (n == 1 ? "" : "s") + " protected.";
                } else if (payload.actionType() == ConsoleActionPayload.ACTION_CHECK_COVERAGE) {
                    int n = ship.chunks.size();
                    message = "Coverage verified: " + n + " / " + fleet.collectWantedChunks(sub, ship).size() + " plot chunks protected.";
                }
            }

            fleet.setDirty();
            sendConsoleState(player, level, pos.immutable(), sub, ship, message, isError);
        });
    }

    public static void sendConsoleState(
            ServerPlayer viewer, ServerLevel level, BlockPos pos,
            ServerSubLevel sub, ShipRecord ship,
            String statusMessage, boolean statusIsError) {
        MinecraftServer server = level.getServer();
        FleetSavedData fleet = ShipClaims.attach(level);
        int expectedChunks = fleet == null ? 0 : fleet.collectWantedChunks(sub, ship).size();
        int protectedChunks = ship.claimed ? ship.chunks.size() : 0;

        List<ConsoleStatePayload.TrustedEntry> trustedEntries = new ArrayList<>();
        for (UUID id : ship.trusted) {
            boolean online = server.getPlayerList().getPlayer(id) != null;
            trustedEntries.add(new ConsoleStatePayload.TrustedEntry(id, PartyAccessBridge.resolveUsername(server, id), online));
        }
        trustedEntries.sort(Comparator.comparing(e -> e.name().toLowerCase()));

        List<String> onlineSuggestions = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            if (!id.equals(ship.owner) && !ship.trusted.contains(id)) {
                onlineSuggestions.add(p.getGameProfile().getName());
            }
        }
        onlineSuggestions.sort(String.CASE_INSENSITIVE_ORDER);
        if (onlineSuggestions.size() > 12) {
            onlineSuggestions = new ArrayList<>(onlineSuggestions.subList(0, 12));
        }

        boolean canManageOpacAllies = viewer.getUUID().equals(ship.owner)
                && PartyAccessBridge.isOpacPartyOwner(ShipClaims.api, ship.owner);
        List<ConsoleStatePayload.OpacPartyEntry> opacParties = new ArrayList<>();
        if (canManageOpacAllies) {
            for (var opt : PartyAccessBridge.listOpacPartyOptions(ShipClaims.api, ship.owner)) {
                opacParties.add(new ConsoleStatePayload.OpacPartyEntry(opt.partyId(), opt.ownerName(), opt.allied()));
            }
        }

        ConsoleStatePayload payload = new ConsoleStatePayload(
                pos,
                level.dimension().location(),
                sub.getUniqueId(),
                ship.name == null ? "" : ship.name,
                PartyAccessBridge.resolveUsername(server, ship.owner),
                viewer.getUUID().equals(ship.owner),
                viewer.hasPermissions(2),
                ship.claimed,
                ShipRecord.clampMode(ship.mode),
                protectedChunks,
                expectedChunks,
                ShipClaimConfig.MAX_CHUNKS_PER_SHIP.get(),
                ShipClaims.countClaimedShips(server, ship.owner),
                ShipClaimConfig.MAX_CLAIMED_SHIPS_PER_PLAYER.get(),
                ShipClaimConfig.OPS_BYPASS_SHIP_LIMIT.get(),
                ship.load,
                ship.simulate,
                ShipClaimConfig.ALLOW_PLOT_CHUNK_FORCE_LOAD.get(),
                ShipClaimConfig.ALLOW_PHYSICS_FORCE_LOAD.get(),
                ShipClaims.countForceloadedShips(server, ship.owner),
                ShipClaimConfig.MAX_FORCELOADED_SHIPS_PER_PLAYER.get(),
                PartyAccessBridge.describeTeamSummary(server, ShipClaims.api, ship.owner),
                trustedEntries,
                onlineSuggestions,
                canManageOpacAllies,
                opacParties,
                ship.lastError == null ? "" : ship.lastError,
                statusMessage == null ? "" : statusMessage,
                statusIsError
        );

        PacketDistributor.sendToPlayer(viewer, payload);
    }
}
