package dev.wyseman.portalmountfix;

import com.cobblemon.mod.common.api.riding.RidingStyle;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.activestate.SentOutState;
import com.mojang.authlib.GameProfile;
import dev.wyseman.autisnauticsrifts.SkyBoundarySafetyNet;
import immersive_aircraft.entity.EngineVehicle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.ducks.IEEntity;
import qouteall.imm_ptl.core.portal.global_portals.GlobalPortalStorage;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal.ConnectorType;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@GameTestHolder("portalmountfix")
@PrefixGameTestTemplate(false)
public class MountTest {
    // Stay outside Sable plot space. GameTest's random origin can be in the shipyard.
    private static final BlockPos BASE = new BlockPos(520, 180, 392);

    // Only the source side of this portal has a chunk ticket.
    private static final BlockPos UNLOADED_EXIT = new BlockPos(4488, 180, 4488);
    public static EngineVehicle loopbackPlane;

    @GameTest(template = "pad", timeoutTicks = 600)
    public static void mountedCrossings(GameTestHelper h) {
        var world = h.getLevel();
        var sky = world.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.parse("autisnautics:sky_islands")));
        h.assertTrue(sky != null, "missing sky level");
        var checks = new ArrayList<Runnable>();
        var chunk = new ChunkPos(BASE);
        for (var level : List.of(world, sky)) {
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 3, BASE);
            level.getChunk(chunk.x, chunk.z);
        }
        var remote = new ChunkPos(UNLOADED_EXIT);
        sky.getChunkSource().addRegionTicket(TicketType.PORTAL, remote, 3, UNLOADED_EXIT);
        sky.getChunk(remote.x, remote.z);
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(sky.isPositionEntityTicking(UNLOADED_EXIT), "loading remote sky chunk");
            for (var level : List.of(world, sky)) {
                h.assertTrue(level.isPositionEntityTicking(BASE) && level.areEntitiesLoaded(chunk.toLong()), "loading");
            }
        }).thenExecute(() -> {
            var up = VerticalConnectingPortal.createConnectingPortal(world, ConnectorType.ceil, sky, 1, false, 0, -65, 800, 180, 384);
            var down = VerticalConnectingPortal.createConnectingPortal(sky, ConnectorType.floor, world, 1, false, 0, 180, 384, -65, 800);
            GlobalPortalStorage.get(world).addPortal(up);
            GlobalPortalStorage.get(sky).addPortal(down);
            try {
                testLoadingStop(h, sky, world, down);
                // Give a riderless Pokémon a surface to hit within the observation period.
                for (int x = -8; x < 8; x++) for (int z = -8; z < 8; z++) {
                    world.setBlockAndUpdate(new BlockPos(BASE.getX() + x, 288, BASE.getZ() + z), Blocks.STONE.defaultBlockState());
                }
                for (String type : List.of("minecraft:horse", "minecraft:boat", "immersive_aircraft:biplane",
                        "immersive_aircraft:airship", "immersive_aircraft:gyrodyne", "immersive_aircraft:quadrocopter",
                        "minecraft:minecart", "minecraft:pig", "cobblemon:pokemon")) {
                    for (boolean rescue : new boolean[]{false, true}) {
                        cross(h, checks, world, sky, up, type, rescue, 1);
                        cross(h, checks, sky, world, down, type, rescue, -1);
                    }
                }
            } finally {
                GlobalPortalStorage.get(world).removePortal(up);
                GlobalPortalStorage.get(sky).removePortal(down);
                sky.getChunkSource().removeRegionTicket(TicketType.PORTAL, remote, 3, UNLOADED_EXIT);
            }
        }).thenIdle(240).thenExecute(() -> {
            try {
                checks.forEach(Runnable::run);
            } finally {
                for (var level : List.of(world, sky)) {
                    level.getChunkSource().removeRegionTicket(TicketType.PORTAL, chunk, 3, BASE);
                }
            }
        }).thenSucceed();
    }

    private static void testLoadingStop(GameTestHelper h, ServerLevel sky, ServerLevel world, VerticalConnectingPortal down) {
        BlockPos pos = UNLOADED_EXIT;
        var plane = (EngineVehicle) BuiltInRegistries.ENTITY_TYPE
            .get(ResourceLocation.parse("immersive_aircraft:biplane")).create(sky);
        plane.setPos(Vec3.atBottomCenterOf(pos));
        sky.addFreshEntity(plane);
        var pilot = rider(sky, "TestPilot", plane.position());
        h.assertTrue(pilot.startRiding(plane, true), "board test aircraft");
        loopbackPlane = plane;
        try {
            h.assertTrue(!world.hasChunkAt(pos), "destination already loaded");
            ((IEEntity) plane).ip_notifyCollidingWithPortal(down);
            plane.setDeltaMovement(0, -2, 0);
            plane.move(MoverType.SELF, plane.getDeltaMovement());
            h.assertTrue(plane.verticalCollision && plane.getY() == pos.getY(), "loading barrier bypassed");
            h.assertTrue(plane.getHealth() == 1 && plane.isAlive(), "loading barrier damaged aircraft");

            // A collision on the very next move must still count.
            ((IEEntity) plane).ip_clearCollidingPortal();
            sky.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            plane.move(MoverType.SELF, new Vec3(0, -.25, 0));
            h.assertTrue(plane.getHealth() < 1, "solid block impact did not damage aircraft");
        } finally {
            loopbackPlane = null;
            sky.removeBlock(pos.below(), false);
            cleanup(sky, plane, pilot, null);
        }
    }

    private static ServerPlayer rider(ServerLevel level, String name, Vec3 pos) {
        var profile = new GameProfile(UUID.randomUUID(), name);
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        // FakePlayer refuses startRiding. Use only its no-network connection.
        player.connection = FakePlayerFactory.get(level, profile).connection;
        player.connection.player = player;
        player.setPos(pos);
        level.addNewPlayer(player);
        return player;
    }

    @SuppressWarnings("unchecked")
    private static void tickRescue(ServerPlayer player) {
        try {
            var field = PlayerList.class.getDeclaredField("players");
            field.setAccessible(true);
            var online = (List<ServerPlayer>) field.get(player.server.getPlayerList());
            online.add(player);
            try {
                SkyBoundarySafetyNet.onServerTick(new ServerTickEvent.Post(() -> true, player.server));
            } finally {
                online.remove(player);
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    // Cobblemon discards an owned Pokémon on the next tick if its trainer is offline.
    @SuppressWarnings("unchecked")
    private static Map<UUID, ServerPlayer> onlineById(ServerPlayer player) {
        try {
            var field = PlayerList.class.getDeclaredField("playersByUUID");
            field.setAccessible(true);
            return (Map<UUID, ServerPlayer>) field.get(player.server.getPlayerList());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void cross(GameTestHelper h, List<Runnable> checks, ServerLevel from, ServerLevel to,
                              VerticalConnectingPortal portal,
                              String type, boolean rescue, int direction) {
        String label = type + " " + (direction > 0 ? "up" : "down") + (rescue ? " rescue" : " crossing");
        int slot = checks.size() / 2;
        Vec3 start = new Vec3(BASE.getX() + (slot % 4) * 4 - 6,
            portal.getY() + direction * 4, BASE.getZ() + (slot / 4) * 5 - 5);
        var pilot = rider(from, "Pilot", start);
        Entity mount;
        if (type.equals("cobblemon:pokemon")) {
            var props = new PokemonProperties();
            props.setSpecies("charizard");
            var mon = props.createEntity(from);
            h.assertTrue(new PlayerPartyStore(pilot.getUUID()).add(mon.getPokemon()), "could not create test party");
            onlineById(pilot).put(pilot.getUUID(), pilot);
            mon.setOwnerUUID(pilot.getUUID());
            mon.getPokemon().setState(new SentOutState(mon));
            mount = mon;
        } else {
            mount = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type)).create(from);
        }
        mount.setPos(start);
        from.addFreshEntity(mount);
        h.assertTrue(pilot.startRiding(mount, true), label + " initial mount");
        mount.setDeltaMovement(0, direction, 0);
        if (mount instanceof EngineVehicle plane) {
            var tag = plane.saveWithoutId(new CompoundTag());
            tag.putInt("Fuel0", 1500);
            plane.load(tag);
            plane.setEngineTarget(.85f);
            plane.enginePower.reset(.75f);
            plane.setZRot(10);
            plane.setHealth(.79f);
        }
        ServerPlayer crew = null;
        if (type.endsWith("airship") || type.endsWith("boat")) {
            crew = rider(from, "Crew", start);
            h.assertTrue(crew.startRiding(mount, true), label + " initial passenger");
            mount.positionRider(crew);
        }
        mount.positionRider(pilot);
        if (mount instanceof PokemonEntity mon) {
            var controller = mon.getRidingController();
            controller.changeBehaviour(controller.getBehaviours().get(RidingStyle.AIR).getKey());
            var state = controller.getContext().getState();
            state.getStamina().set(.61f, true);
            state.getRideVelocity().set(mount.getDeltaMovement(), true);
        }
        var tm = ServerTeleportationManager.of(from.getServer());
        var first = crew != null ? crew : pilot;
        Vec3 eye = McHelper.getEyePos(first);
        if (rescue) tickRescue(first);
        else tm.onPlayerTeleportedInClient(first, from.dimension(), eye, portal.getUUID());

        Entity out = to.getEntity(mount.getUUID());
        h.assertTrue(out != null && from.getEntity(mount.getUUID()) == null, label + " missing or duplicate mount");
        h.assertTrue(pilot.level() == to && pilot.getVehicle() == out && out.hasPassenger(pilot), label + " lost pilot");
        h.assertTrue(out.position().distanceTo(portal.transformPoint(start)) < .01, label + " moved seat");
        h.assertTrue(out.getDeltaMovement().y == direction, label + " lost motion");
        if (crew != null) {
            h.assertTrue(crew.getVehicle() == out && out.getFirstPassenger() == pilot, label + " lost crew or swapped seats");
            Vec3 before = out.position();
            tm.onPlayerTeleportedInClient(pilot, from.dimension(), eye, portal.getUUID());
            h.assertTrue(out.position().equals(before) && pilot.getVehicle() == out, label + " replayed stale crossing");
        }
        if (out instanceof EngineVehicle plane) {
            h.assertTrue(plane.getEngineTarget() == .85f && plane.enginePower.getSmooth() == .75f
                && plane.getRoll() == 10 && plane.getHealth() == .79f, label + " lost power, roll or health");
            h.assertTrue(plane.getControllingPassenger() == pilot, label + " lost controls");
        }
        if (out instanceof PokemonEntity mon) {
            var context = mon.getRidingController().getContext();
            h.assertTrue(context != null && context.getStyle() == RidingStyle.AIR
                && context.getState().getStamina().get() == .61f
                && context.getState().getRideVelocity().get().y == direction, label + " lost flight state");
            h.assertTrue(mon.getPokemon().getEntity() == mon && mon.getControllingPassenger() == pilot
                && mon.getPokemon() == ((PokemonEntity) mount).getPokemon(), label + " lost Pokémon or driver");
        }
        // The released controller ejected the pilot on tick 11. Falling to Y288 takes much longer.
        if (out instanceof EngineVehicle || out instanceof PokemonEntity) {
            ServerPlayer other = crew;
            checks.add(() -> {
                h.assertTrue(pilot.getVehicle() == out && out.isAlive(), label + " separated or died after crossing");
                if (out instanceof EngineVehicle plane) h.assertTrue(plane.getHealth() >= .79f, label + " damaged aircraft");
                if (other != null) h.assertTrue(other.getVehicle() == out, label + " lost crew after crossing");
                cleanup(to, out, pilot, other);
            });
        } else {
            cleanup(to, out, pilot, crew);
        }
    }

    private static void cleanup(ServerLevel to, Entity out, ServerPlayer pilot, ServerPlayer crew) {
        out.ejectPassengers();
        if (out instanceof PokemonEntity) onlineById(pilot).remove(pilot.getUUID());
        out.discard();
        to.removePlayerImmediately(pilot, Entity.RemovalReason.DISCARDED);
        if (crew != null) to.removePlayerImmediately(crew, Entity.RemovalReason.DISCARDED);
    }
}
