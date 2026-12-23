package net.autisnautics.shipclaims;

import com.mojang.authlib.GameProfile;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamManager;
import dev.ftb.mods.ftbteams.api.TeamRank;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import xaero.pac.common.server.IServerData;
import xaero.pac.common.server.ServerData;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.parties.party.api.IServerPartyAPI;
import xaero.pac.common.server.parties.system.IPlayerPartySystemManager;

public final class PartyAccessBridge {
    private PartyAccessBridge() {}

    public record OpacPartyOption(UUID partyId, String ownerName, boolean allied) {}

    public static boolean isTeammateOrAlly(MinecraftServer server, OpenPACServerAPI api, UUID owner, UUID actor) {
        if (owner == null || actor == null) return false;
        if (owner.equals(actor)) return true;

        // 1. Check OPAC's unified party system manager (covers primaryPartySystem = ftb_teams, OPAC parties, etc.)
        if (server != null) {
            try {
                IServerData<?, ?> data = ServerData.from(server);
                if (data != null) {
                    IPlayerPartySystemManager psm = data.getPlayerPartySystemManager();
                    if (psm != null && (psm.areInSameParty(owner, actor) || psm.isPlayerAllying(owner, actor))) {
                        return true;
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        // 2. Direct FTB Teams check (handles party members/officers + team allies consistently)
        if (isFtbTeamsLoaded()) {
            try {
                if (FtbTeamsCompat.isTeammateOrAlly(owner, actor)) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }

        // 3. Fallback: OPAC built-in party manager
        if (api != null) {
            try {
                var parties = api.getPartyManager();
                var own = parties.getPartyByMember(owner);
                var other = parties.getPartyByMember(actor);
                if (own != null && other != null && (own.getId().equals(other.getId()) || own.isAlly(other.getId()))) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    public static String describeTeamSummary(MinecraftServer server, OpenPACServerAPI api, UUID owner) {
        if (isFtbTeamsLoaded()) {
            try {
                String ftb = FtbTeamsCompat.describeTeam(owner);
                if (ftb != null && !ftb.isEmpty()) return ftb;
            } catch (Throwable ignored) {
            }
        }
        if (api != null) {
            try {
                IServerPartyAPI party = api.getPartyManager().getPartyByMember(owner);
                if (party != null) {
                    String ownerName = party.getOwner().getUsername();
                    int allies = party.getAllyCount();
                    int members = party.getMemberCount();
                    return "OPAC Party: " + ownerName + " (" + members + " member" + (members == 1 ? "" : "s")
                            + ", " + allies + " all" + (allies == 1 ? "y" : "ies") + ")";
                }
            } catch (Throwable ignored) {
            }
        }
        return "No team or party (using solo / trusted list)";
    }

    public static boolean isOpacPartyOwner(OpenPACServerAPI api, UUID owner) {
        if (api == null || owner == null) return false;
        try {
            IServerPartyAPI own = api.getPartyManager().getPartyByMember(owner);
            return own != null && own.getOwner().getUUID().equals(owner);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static List<OpacPartyOption> listOpacPartyOptions(OpenPACServerAPI api, UUID owner) {
        List<OpacPartyOption> out = new ArrayList<>();
        if (api == null || owner == null) return out;
        try {
            IServerPartyAPI own = api.getPartyManager().getPartyByMember(owner);
            if (own == null || !own.getOwner().getUUID().equals(owner)) return out;
            var others = api.getPartyManager().getAllStream()
                    .filter(p -> !p.getId().equals(own.getId()))
                    .sorted(Comparator.comparing(p -> p.getOwner().getUsername().toLowerCase()))
                    .toList();
            for (var other : others) {
                out.add(new OpacPartyOption(other.getId(), other.getOwner().getUsername(), own.isAlly(other.getId())));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static String toggleOpacPartyAlly(OpenPACServerAPI api, UUID owner, UUID targetPartyId) {
        if (api == null || owner == null || targetPartyId == null) return "OPAC party API unavailable.";
        try {
            IServerPartyAPI own = api.getPartyManager().getPartyByOwner(owner);
            IServerPartyAPI target = api.getPartyManager().getPartyById(targetPartyId);
            if (own == null) return "Only an OPAC party owner can manage OPAC alliances.";
            if (target == null) return "Target OPAC party no longer exists.";
            if (own.isAlly(targetPartyId)) {
                own.removeAllyParty(targetPartyId);
                return "Removed OPAC alliance with " + target.getOwner().getUsername() + ".";
            } else {
                own.addAllyParty(targetPartyId);
                return "Allied OPAC party with " + target.getOwner().getUsername() + ".";
            }
        } catch (Throwable t) {
            return "Failed to update OPAC alliance.";
        }
    }

    public static String resolveUsername(MinecraftServer server, UUID uuid) {
        if (uuid == null) return "Unknown";
        if (server != null) {
            ServerPlayer online = server.getPlayerList().getPlayer(uuid);
            if (online != null) return online.getGameProfile().getName();
            var cache = server.getProfileCache();
            if (cache != null) {
                Optional<GameProfile> cached = cache.get(uuid);
                if (cached.isPresent() && cached.get().getName() != null && !cached.get().getName().isBlank()) {
                    return cached.get().getName();
                }
            }
        }
        return uuid.toString().substring(0, 8);
    }

    public static Optional<GameProfile> lookupPlayerByName(MinecraftServer server, String rawName) {
        if (server == null || rawName == null) return Optional.empty();
        String trimmed = rawName.trim();
        if (trimmed.isEmpty()) return Optional.empty();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            if (online.getGameProfile().getName().equalsIgnoreCase(trimmed)) {
                return Optional.of(online.getGameProfile());
            }
        }
        var cache = server.getProfileCache();
        if (cache != null) {
            Optional<GameProfile> cached = cache.get(trimmed);
            if (cached.isPresent()) return cached;
        }
        return Optional.empty();
    }

    private static boolean isFtbTeamsLoaded() {
        try {
            return ModList.get() != null && ModList.get().isLoaded("ftbteams");
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class FtbTeamsCompat {
        static boolean isTeammateOrAlly(UUID owner, UUID actor) {
            if (!FTBTeamsAPI.api().isManagerLoaded()) return false;
            TeamManager mgr = FTBTeamsAPI.api().getManager();
            if (mgr.arePlayersInSameTeam(owner, actor)) return true;
            Optional<Team> ownerTeamOpt = mgr.getTeamForPlayerID(owner);
            if (ownerTeamOpt.isEmpty()) return false;
            Team ownerTeam = ownerTeamOpt.get();
            TeamRank rank = ownerTeam.getRankForPlayer(actor);
            return rank != null && rank.isAllyOrBetter();
        }

        static String describeTeam(UUID owner) {
            if (!FTBTeamsAPI.api().isManagerLoaded()) return null;
            TeamManager mgr = FTBTeamsAPI.api().getManager();
            Optional<Team> teamOpt = mgr.getTeamForPlayerID(owner);
            if (teamOpt.isEmpty()) return null;
            Team team = teamOpt.get();
            int members = team.getMembers().size();
            int allies = team.getPlayersByRank(TeamRank.ALLY).size();
            String label = team.isPartyTeam() ? "FTB Team: " : "FTB Solo: ";
            String teamName = team.getName().getString();
            if (teamName == null || teamName.isBlank()) teamName = team.getShortName();
            return label + teamName + " (" + members + " member" + (members == 1 ? "" : "s")
                    + ", " + allies + " all" + (allies == 1 ? "y" : "ies") + ")";
        }
    }
}
