package net.autisnautics.shipclaims.network;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.autisnautics.shipclaims.ShipClaims;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ConsoleStatePayload(
        BlockPos consolePos,
        ResourceLocation dimension,
        UUID shipId,
        String shipName,
        String ownerName,
        boolean isOwner,
        boolean isOp,
        boolean claimed,
        int accessMode,
        int protectedChunks,
        int expectedChunks,
        int maxChunksPerShip,
        int playerClaimedShips,
        int maxClaimedShips,
        boolean opsBypassLimit,
        boolean plotLoadingEnabled,
        boolean physicsTicketEnabled,
        boolean serverAllowsPlotLoading,
        boolean serverAllowsPhysicsTicket,
        int playerForceloadedShips,
        int maxForceloadedShips,
        String teamSummary,
        List<TrustedEntry> trustedPlayers,
        List<String> onlineSuggestions,
        boolean canManageOpacAllies,
        List<OpacPartyEntry> opacParties,
        String coverageError,
        String statusMessage,
        boolean statusIsError
) implements CustomPacketPayload {

    public static final Type<ConsoleStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ShipClaims.MOD_ID, "console_state"));

    public record TrustedEntry(UUID id, String name, boolean online) {}

    public record OpacPartyEntry(UUID partyId, String ownerName, boolean allied) {}

    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleStatePayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public ConsoleStatePayload decode(RegistryFriendlyByteBuf buf) {
                    BlockPos pos = buf.readBlockPos();
                    ResourceLocation dim = buf.readResourceLocation();
                    UUID shipId = buf.readUUID();
                    String shipName = buf.readUtf(64);
                    String ownerName = buf.readUtf(64);
                    boolean isOwner = buf.readBoolean();
                    boolean isOp = buf.readBoolean();
                    boolean claimed = buf.readBoolean();
                    int accessMode = buf.readVarInt();
                    int protectedChunks = buf.readVarInt();
                    int expectedChunks = buf.readVarInt();
                    int maxChunksPerShip = buf.readVarInt();
                    int playerClaimedShips = buf.readVarInt();
                    int maxClaimedShips = buf.readVarInt();
                    boolean opsBypassLimit = buf.readBoolean();
                    boolean plotLoadingEnabled = buf.readBoolean();
                    boolean physicsTicketEnabled = buf.readBoolean();
                    boolean serverAllowsPlotLoading = buf.readBoolean();
                    boolean serverAllowsPhysicsTicket = buf.readBoolean();
                    int playerForceloadedShips = buf.readVarInt();
                    int maxForceloadedShips = buf.readVarInt();
                    String teamSummary = buf.readUtf(128);

                    int trustedCount = Math.min(buf.readVarInt(), 64);
                    List<TrustedEntry> trusted = new ArrayList<>(trustedCount);
                    for (int i = 0; i < trustedCount; i++) {
                        trusted.add(new TrustedEntry(buf.readUUID(), buf.readUtf(64), buf.readBoolean()));
                    }

                    int suggestionCount = Math.min(buf.readVarInt(), 32);
                    List<String> suggestions = new ArrayList<>(suggestionCount);
                    for (int i = 0; i < suggestionCount; i++) {
                        suggestions.add(buf.readUtf(64));
                    }

                    boolean canManageOpacAllies = buf.readBoolean();
                    int partyCount = Math.min(buf.readVarInt(), 64);
                    List<OpacPartyEntry> parties = new ArrayList<>(partyCount);
                    for (int i = 0; i < partyCount; i++) {
                        parties.add(new OpacPartyEntry(buf.readUUID(), buf.readUtf(64), buf.readBoolean()));
                    }

                    String coverageError = buf.readUtf(256);
                    String statusMessage = buf.readUtf(256);
                    boolean statusIsError = buf.readBoolean();

                    return new ConsoleStatePayload(
                            pos, dim, shipId, shipName, ownerName,
                            isOwner, isOp, claimed, accessMode,
                            protectedChunks, expectedChunks, maxChunksPerShip,
                            playerClaimedShips, maxClaimedShips, opsBypassLimit,
                            plotLoadingEnabled, physicsTicketEnabled,
                            serverAllowsPlotLoading, serverAllowsPhysicsTicket,
                            playerForceloadedShips, maxForceloadedShips,
                            teamSummary, trusted, suggestions,
                            canManageOpacAllies, parties,
                            coverageError, statusMessage, statusIsError);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, ConsoleStatePayload p) {
                    buf.writeBlockPos(p.consolePos);
                    buf.writeResourceLocation(p.dimension);
                    buf.writeUUID(p.shipId);
                    buf.writeUtf(p.shipName == null ? "" : p.shipName, 64);
                    buf.writeUtf(p.ownerName == null ? "" : p.ownerName, 64);
                    buf.writeBoolean(p.isOwner);
                    buf.writeBoolean(p.isOp);
                    buf.writeBoolean(p.claimed);
                    buf.writeVarInt(p.accessMode);
                    buf.writeVarInt(p.protectedChunks);
                    buf.writeVarInt(p.expectedChunks);
                    buf.writeVarInt(p.maxChunksPerShip);
                    buf.writeVarInt(p.playerClaimedShips);
                    buf.writeVarInt(p.maxClaimedShips);
                    buf.writeBoolean(p.opsBypassLimit);
                    buf.writeBoolean(p.plotLoadingEnabled);
                    buf.writeBoolean(p.physicsTicketEnabled);
                    buf.writeBoolean(p.serverAllowsPlotLoading);
                    buf.writeBoolean(p.serverAllowsPhysicsTicket);
                    buf.writeVarInt(p.playerForceloadedShips);
                    buf.writeVarInt(p.maxForceloadedShips);
                    buf.writeUtf(p.teamSummary == null ? "" : p.teamSummary, 128);

                    int trustedCount = Math.min(p.trustedPlayers.size(), 64);
                    buf.writeVarInt(trustedCount);
                    for (int i = 0; i < trustedCount; i++) {
                        TrustedEntry e = p.trustedPlayers.get(i);
                        buf.writeUUID(e.id());
                        buf.writeUtf(e.name() == null ? "" : e.name(), 64);
                        buf.writeBoolean(e.online());
                    }

                    int suggestionCount = Math.min(p.onlineSuggestions.size(), 32);
                    buf.writeVarInt(suggestionCount);
                    for (int i = 0; i < suggestionCount; i++) {
                        buf.writeUtf(p.onlineSuggestions.get(i), 64);
                    }

                    buf.writeBoolean(p.canManageOpacAllies);
                    int partyCount = Math.min(p.opacParties.size(), 64);
                    buf.writeVarInt(partyCount);
                    for (int i = 0; i < partyCount; i++) {
                        OpacPartyEntry e = p.opacParties.get(i);
                        buf.writeUUID(e.partyId());
                        buf.writeUtf(e.ownerName() == null ? "" : e.ownerName(), 64);
                        buf.writeBoolean(e.allied());
                    }

                    buf.writeUtf(p.coverageError == null ? "" : p.coverageError, 256);
                    buf.writeUtf(p.statusMessage == null ? "" : p.statusMessage, 256);
                    buf.writeBoolean(p.statusIsError);
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
