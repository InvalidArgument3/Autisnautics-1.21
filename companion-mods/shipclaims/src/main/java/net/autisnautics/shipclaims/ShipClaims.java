package net.autisnautics.shipclaims;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.autisnautics.shipclaims.network.ShipClaimsNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.claims.protection.override.api.ChunkAccessOverride;
import xaero.pac.common.server.claims.protection.override.api.ChunkAccessOverrideType;
import xaero.pac.common.server.claims.protection.override.api.IChunkAccessOverriderAPI;
import xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI;

@Mod(ShipClaims.MOD_ID)
public class ShipClaims implements IChunkAccessOverriderAPI {
    public static final String MOD_ID = "shipclaims";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredBlock<ConsoleBlock> BLOCK = BLOCKS.register("console", ConsoleBlock::new);
    public static final SubLevelLoadingTicketType<Boolean> TICKET = SubLevelLoadingTicketType.create(
            ResourceLocation.parse("shipclaims:physics"), com.mojang.serialization.Codec.BOOL);

    public static final Map<ResourceLocation, FleetSavedData> fleets = new HashMap<>();
    public static volatile OpenPACServerAPI api;

    public ShipClaims(IEventBus bus, ModContainer mod) {
        mod.registerConfig(ModConfig.Type.SERVER, ShipClaimConfig.SPEC);
        ITEMS.registerSimpleBlockItem(BLOCK);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(ShipClaimsNetwork::registerPayloads);

        var events = NeoForge.EVENT_BUS;
        events.addListener(ShipClaimsCommands::register);
        events.addListener((ServerStartedEvent e) -> {
            api = OpenPACServerAPI.get(e.getServer());
            api.getServerClaimsManager().getChunkAccessOverriderManager().register(this);
            for (ServerLevel l : e.getServer().getAllLevels()) {
                attach(l);
            }
        });
        events.addListener((ServerTickEvent.Post e) -> {
            if (api == null) return;
            for (ServerLevel l : e.getServer().getAllLevels()) {
                FleetSavedData f = attach(l);
                if (f != null && (f.pending || e.getServer().getTickCount() % 20 == 0)) {
                    f.refresh();
                }
            }
        });
        events.addListener((ServerStoppedEvent e) -> {
            fleets.clear();
            api = null;
        });
        events.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (!(e.getLevel() instanceof ServerLevel l) || !(e.getEntity() instanceof ServerPlayer p)) return;
            if (!isProtectedShipTool(e.getItemStack())) return;
            FleetSavedData f = fleets.get(l.dimension().location());
            ShipRecord a = f == null ? null : f.index.get(new ChunkPos(e.getPos()).toLong());
            if (a != null && a.claimed && !a.allowed(p, l.getServer(), api)) {
                e.setCancellationResult(InteractionResult.FAIL);
                e.setCanceled(true);
            }
        });
        events.addListener((PlayerInteractEvent.LeftClickBlock e) -> {
            if (!(e.getLevel() instanceof ServerLevel l) || !(e.getEntity() instanceof ServerPlayer p)) return;
            if (!isProtectedShipTool(e.getItemStack())) return;
            FleetSavedData f = fleets.get(l.dimension().location());
            ShipRecord a = f == null ? null : f.index.get(new ChunkPos(e.getPos()).toLong());
            if (a != null && a.claimed && !a.allowed(p, l.getServer(), api)) {
                e.setCanceled(true);
            }
        });
        events.addListener((BlockEvent.BreakEvent e) -> {
            if (e.getLevel() instanceof ServerLevel l && e.getState().is(BLOCK.get())) {
                ShipRecord a = find(l, e.getPos());
                if (a != null && !a.admin(e.getPlayer())) {
                    e.setCanceled(true);
                    if (e.getPlayer() instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.literal("Only the ship owner can break this claim console."), true);
                    }
                }
            }
        });
    }

    public static boolean isProtectedShipTool(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String ns = key.getNamespace();
        String path = key.getPath();
        if ("create".equals(ns) && ("wrench".equals(path) || "super_glue".equals(path))) {
            return true;
        }
        return "create_aeronautics_toolgun".equals(ns);
    }

    public static FleetSavedData attach(ServerLevel l) {
        ResourceLocation dim = l.dimension().location();
        FleetSavedData old = fleets.get(dim);
        if (old != null && old.level == l) return old;
        ServerSubLevelContainer c = SubLevelContainer.getContainer(l);
        if (c == null) return null;
        FleetSavedData f = l.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(FleetSavedData::new, FleetSavedData::new), "shipclaims");
        f.level = l;
        f.container = c;
        fleets.put(dim, f);
        c.addObserver(f);
        f.refresh();
        return f;
    }

    public static int countClaimedShips(MinecraftServer server, UUID owner) {
        if (server == null || owner == null) return 0;
        int total = 0;
        for (ServerLevel l : server.getAllLevels()) {
            FleetSavedData f = attach(l);
            if (f == null) continue;
            for (ShipRecord ship : f.ships.values()) {
                if (ship.claimed && owner.equals(ship.owner)) {
                    total++;
                }
            }
        }
        return total;
    }

    public static int countForceloadedShips(MinecraftServer server, UUID owner) {
        if (server == null || owner == null) return 0;
        int total = 0;
        for (ServerLevel l : server.getAllLevels()) {
            FleetSavedData f = attach(l);
            if (f == null) continue;
            for (ShipRecord ship : f.ships.values()) {
                if (ship.claimed && ship.load && owner.equals(ship.owner)) {
                    total++;
                }
            }
        }
        return total;
    }

    @Override
    public String getName() {
        return "Ship Claims";
    }

    @Override
    public ChunkAccessOverride overrideChunkAccess(
            ResourceLocation d, int x, int z, IPlayerConfigAPI cfg,
            Entity entity, UUID actor, MinecraftServer server, ChunkAccessOverride previous) {
        FleetSavedData f = fleets.get(d);
        ShipRecord a = f == null ? null : f.index.get(ChunkPos.asLong(x, z));
        if (a == null || !a.claimed || cfg == null || previous.getType() != ChunkAccessOverrideType.PASS) {
            return previous;
        }
        UUID cfgOwner = cfg.getPlayerId();
        if (!ShipRecord.virtualClaimOwnerId(a.owner).equals(cfgOwner) && !a.owner.equals(cfgOwner)) {
            return previous;
        }
        if (entity instanceof FakePlayer) {
            return previous;
        }
        if (entity instanceof ServerPlayer sp) {
            return new ChunkAccessOverride(a.allowed(sp, server, api)
                    ? ChunkAccessOverrideType.ALLOW : ChunkAccessOverrideType.PROTECT);
        }
        if (actor != null) {
            ServerPlayer online = server == null ? null : server.getPlayerList().getPlayer(actor);
            boolean allowed = online != null
                    ? a.allowed(online, server, api)
                    : a.allowedByUuid(actor, server, api);
            return new ChunkAccessOverride(allowed
                    ? ChunkAccessOverrideType.ALLOW : ChunkAccessOverrideType.PROTECT);
        }
        return previous;
    }

    public static ServerSubLevel ship(ServerLevel l, BlockPos pos) {
        ServerSubLevelContainer c = SubLevelContainer.getContainer(l);
        ChunkPos chunk = new ChunkPos(pos);
        if (c == null || !c.inBounds(chunk)) return null;
        var plot = c.getPlot(chunk);
        return plot == null ? null : (ServerSubLevel) plot.getSubLevel();
    }

    public static ShipRecord find(ServerLevel l, BlockPos pos) {
        ServerSubLevel s = ship(l, pos);
        FleetSavedData f = fleets.get(l.dimension().location());
        ShipRecord a = s == null || f == null ? null : f.ships.get(s.getUniqueId());
        return a != null && a.pos(s).equals(pos) ? a : null;
    }
}
