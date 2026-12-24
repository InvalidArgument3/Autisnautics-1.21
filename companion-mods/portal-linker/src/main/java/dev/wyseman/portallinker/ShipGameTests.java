package dev.wyseman.portallinker;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelSerializer;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import qouteall.imm_ptl.core.compat.sable_integration.IPSableBridge;
import qouteall.imm_ptl.core.compat.ship_portals.IPShipPortalAnchors;
import qouteall.imm_ptl.core.compat.ship_portals.IPShipPortals;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;

@GameTestHolder(PortalLinker.ID)
@PrefixGameTestTemplate(false)
public class ShipGameTests {
    private static FrameGameTests.Built frame(GameTestHelper h, int x) {
        return FrameGameTests.placeMaterial(h, new BlockPos(x, 8, 8), Direction.Axis.Z, 2, 3, true);
    }

    private static ServerSubLevel assemble(ServerLevel level, FrameGameTests.Built frame) {
        return SubLevelAssemblyHelper.assembleBlocks(level, frame.click(), frame.frame(), BoundingBox3i.from(frame.frame()));
    }

    private static Links.Link link(GameTestHelper h, BlockPos from, BlockPos to) {
        var level = h.getLevel();
        var stack = new ItemStack(ModItems.LINKER.get());
        var first = LinkService.use(null, level, from, stack);
        h.assertTrue(first.success(), "first " + first.key());
        var second = LinkService.use(null, level, to, stack);
        h.assertTrue(second.success(), "second " + second.key());
        return Links.get(level.getServer()).link(second.linkId());
    }

    private static GeneralBreakablePortal face(GameTestHelper h, Links.Link link, int index) {
        var ref = link.portals.get(index);
        var portal = h.getLevel().getServer().getLevel(ref.dimension()).getEntity(ref.id());
        h.assertTrue(portal instanceof GeneralBreakablePortal && !portal.isRemoved(), "missing face " + index);
        return (GeneralBreakablePortal) portal;
    }

    private static void assertPair(GameTestHelper h, Links.Link link) {
        for (int i = 0; i < 4; i++) {
            var face = face(h, link, i);
            var end = i < 2 ? link.from : link.to;
            var level = h.getLevel().getServer().getLevel(end.dimension);
            h.assertTrue(face.level() == level && face.getDestDim() == (i < 2 ? link.to : link.from).dimension, "wrong dimension " + i);
            Vec3 center = end.shape().innerAreaBox.getCenterVec();
            if (end.carrier != null) {
                var ship = SubLevelContainer.getContainer(level).getSubLevel(end.carrier);
                center = ship.logicalPose().transformPosition(center);
            }
            h.assertTrue(face.getOriginPos().distanceTo(center) < 0.4, "wrong origin " + face.getOriginPos() + " expected " + center);
            h.assertTrue(face.getDestPos().distanceTo(face(h, link, i ^ 2).getOriginPos()) < 0.001, "stale destination " + i);
        }
    }

    @GameTest(template = "pad", timeoutTicks = 100)
    public static void shipToShip(GameTestHelper h) {
        var level = h.getLevel();
        var a = assemble(level, frame(h, 5));
        var b = assemble(level, frame(h, 20));
        var link = link(h, a.getPlot().getCenterBlock(), b.getPlot().getCenterBlock());
        var links = Links.get(level.getServer());
        var saved = Links.load(links.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
        var copy = saved.link(link.id);
        h.assertTrue(a.getUniqueId().equals(copy.from.carrier) && b.getUniqueId().equals(copy.to.carrier), "carrier save");
        h.assertTrue(saved.linkAt(level, a.getPlot().getCenterBlock()) == copy, "missing plot index");
        var holder = face(h, link, 0);
        h.assertTrue(a.getUniqueId().equals(IPShipPortals.ownSideCarrier(holder)), "source mount");
        h.assertTrue(b.getUniqueId().equals(IPShipPortals.farSideCarrier(holder)), "destination mount");
        assertPair(h, link);
        h.runAtTickTime(3, () -> {
            var pipeline = SubLevelContainer.getContainer(level).physicsSystem().getPipeline();
            pipeline.teleport(b, new Vector3d(b.logicalPose().position()).add(4, 0, 0), new Quaterniond().rotateY(Math.PI / 2));
        });
        h.runAtTickTime(9, () -> {
            links.sweep(level.getServer());
            assertPair(h, link);
            h.assertTrue(Math.abs(face(h, link, 2).getNormal().x) > 0.95, "ship did not turn its opening");
            h.assertTrue(LinkService.retune(null, level, link.from.anchor, 1).success(), "retune");
        });
        h.runAtTickTime(13, () -> {
            assertPair(h, link);
            level.setBlockAndUpdate(b.getPlot().getCenterBlock(), Blocks.AIR.defaultBlockState());
            links.sweep(level.getServer());
            h.assertTrue(links.linkAt(level, a.getPlot().getCenterBlock()) == null, "far index stayed");
            for (var ref : link.portals) h.assertTrue(level.getEntity(ref.id()) == null, "portal stayed");
            h.succeed();
        });
    }

    @GameTest(template = "pad", timeoutTicks = 100)
    public static void groundToShip(GameTestHelper h) {
        var level = h.getLevel();
        var ground = frame(h, 4);
        var ship = assemble(level, frame(h, 22));
        var link = link(h, ground.click(), ship.getPlot().getCenterBlock());
        h.runAtTickTime(12, () -> {
            Links.get(level.getServer()).sweep(level.getServer());
            assertPair(h, link);
            h.assertTrue(ship.getUniqueId().equals(IPShipPortals.farSideCarrier(face(h, link, 0))), "far carrier");
            level.setBlockAndUpdate(ground.click(), Blocks.AIR.defaultBlockState());
            h.assertTrue(level.getBlockState(link.to.anchor).isAir(), "ship placeholder stayed");
            h.succeed();
        });
    }

    @GameTest(template = "pad", timeoutTicks = 100)
    public static void assembleAndDisassembleLinkedFrame(GameTestHelper h) {
        var level = h.getLevel();
        var ground = frame(h, 4);
        var moving = frame(h, 22);
        var link = link(h, moving.click(), ground.click());
        var links = Links.get(level.getServer());
        h.runAtTickTime(3, () -> {
            var ship = assemble(level, moving);
            var plot = ship.getPlot().getCenterBlock();
            h.assertTrue(links.linkAt(level, plot) == link && links.linkAt(level, moving.click()) == null, "assembly index");
            h.runAtTickTime(9, () -> {
                links.sweep(level.getServer());
                assertPair(h, link);
                var transform = new SubLevelAssemblyHelper.AssemblyTransform(plot, moving.click(), 0, Rotation.NONE, level);
                SubLevelAssemblyHelper.moveBlocks(level, transform, link.from.frame);
                h.assertTrue(links.linkAt(level, moving.click()) == link && links.linkAt(level, plot) == null, "disassembly index");
            });
        });
        h.runAtTickTime(14, () -> {
            links.sweep(level.getServer());
            assertPair(h, link);
            h.assertFalse(link.mounted(), "disassembly kept carrier");
            h.succeed();
        });
    }

    @GameTest(template = "pad", timeoutTicks = 100)
    public static void reloadMountedLink(GameTestHelper h) {
        var level = h.getLevel();
        var ship = assemble(level, frame(h, 4));
        var ground = frame(h, 20);
        var link = link(h, ship.getPlot().getCenterBlock(), ground.click());
        var links = Links.get(level.getServer());
        h.runAtTickTime(4, () -> {
            var data = SubLevelSerializer.toData(ship, List.of());
            var faces = new ArrayList<CompoundTag>();
            for (int i = 0; i < 4; i++) {
                var portal = face(h, link, i);
                faces.add(portal.saveWithoutId(new CompoundTag()));
                portal.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            }
            SubLevelContainer.getContainer(level).removeSubLevel(ship, SubLevelRemovalReason.UNLOADED);
            links.sweep(level.getServer());
            h.assertTrue(links.linkAt(level, ground.click()) == link, "unload dismantled link");
            h.runAtTickTime(7, () -> {
                h.assertTrue(SubLevelSerializer.fullyLoad(level, data) != null, "ship restore");
                for (var saved : faces) {
                    var portal = GeneralBreakablePortal.ENTITY_TYPE.create(level);
                    portal.load(saved);
                    h.assertTrue(level.addFreshEntity(portal), "portal restore");
                }
            });
        });
        h.runAtTickTime(13, () -> {
            links.sweep(level.getServer());
            assertPair(h, link);
            var holder = face(h, link, 0);
            h.assertTrue(ship.getUniqueId().equals(IPShipPortals.ownSideCarrier(holder)), "lost saved driver");
            var saved = holder.saveWithoutId(new CompoundTag());
            holder.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            level.setBlockAndUpdate(ground.click(), Blocks.AIR.defaultBlockState());
            var late = GeneralBreakablePortal.ENTITY_TYPE.create(level);
            late.load(saved);
            var join = new net.neoforged.neoforge.event.entity.EntityJoinLevelEvent(late, level, true);
            PortalLinkerEvents.onJoin(join);
            h.assertTrue(join.isCanceled(), "unloaded portal survived teardown");
            h.succeed();
        });
    }

    private static UUID toss(GameTestHelper h, GeneralBreakablePortal portal) {
        var start = portal.getOriginPos().add(portal.getNormal().scale(0.7));
        var item = new ItemEntity(portal.level(), start.x, start.y, start.z, new ItemStack(Items.EMERALD));
        item.setOldPosAndRot();
        item.setNoGravity(true);
        item.setDeltaMovement(portal.getNormal().scale(-0.36));
        h.assertTrue(portal.canTeleportEntity(item) && portal.level().addFreshEntity(item), "could not launch item");
        return item.getUUID();
    }

    @GameTest(template = "pad", timeoutTicks = 400)
    public static void carryLinkThroughDimension(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var nether = server.getLevel(Level.NETHER);
        var arrival = new BlockPos(520, 162, 392);
        var chunk = new ChunkPos(arrival);
        nether.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 3, arrival);
        // The headless test runs faster than terrain generation. Prime the entity-ticking area.
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) nether.getChunk(chunk.x + x, chunk.z + z);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(nether.isPositionEntityTicking(arrival)
                && nether.areEntitiesLoaded(chunk.toLong()), "Nether not ready")).thenExecute(() -> {
            var a = assemble(level, frame(h, 5));
            var b = assemble(level, frame(h, 20));
            var link = link(h, a.getPlot().getCenterBlock(), b.getPlot().getCenterBlock());
            h.runAfterDelay(3, () -> crossAndReturn(h, link, a, b, nether, arrival));
        });
    }

    private static void crossAndReturn(GameTestHelper h, Links.Link link, ServerSubLevel a,
            ServerSubLevel b, ServerLevel nether, BlockPos arrival) {
        var level = h.getLevel();
        var links = Links.get(level.getServer());
        var old = link.to.anchor;
        var stale = face(h, link, 2).saveWithoutId(new CompoundTag());
        // Both the straddling and immediate crossing paths call this before committing.
        IPShipPortalAnchors.shatterCarriedPortals(b.getUniqueId(), "its ship is going through a portal");
        h.assertTrue(links.linkAt(level, old) == link, "starting a crossing destroyed the link");
        // Parallel frames with FRONT selected reverse travel, exercising the exit-side offset.
        var moved = IPSableBridge.moveThroughPortal(b, level, nether, arrival.getCenter(), null);
        h.assertTrue(moved != null, "Nether transfer refused");
        var shifted = old.offset(moved.shift());
        h.assertTrue(links.linkAt(level, old) == null && links.linkAt(nether, shifted) == link, "frame did not follow ship");
        h.runAfterDelay(4, () -> {
            assertPair(h, link);
            var saved = Links.load(links.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
            h.assertTrue(saved.link(link.id) != null && saved.linkAt(nether, shifted) == saved.link(link.id), "saved transfer index");
            var outbound = toss(h, face(h, link, 0));
            var inbound = toss(h, face(h, link, 2));
            for (int tick = 5; tick <= 8; tick++) {
                h.runAfterDelay(tick, () -> {
                    h.assertTrue(nether.getEntity(outbound) instanceof ItemEntity && level.getEntity(outbound) == null, "outbound item bounced");
                    h.assertTrue(level.getEntity(inbound) instanceof ItemEntity && nether.getEntity(inbound) == null, "inbound item bounced");
                });
            }
            h.runAfterDelay(9, () -> {
                h.assertTrue(LinkService.retune(null, nether, shifted, 1).success(), "retune after crossing");
                returnWhileUnloaded(h, link, a, moved.sub(), nether, stale);
                nether.getChunkSource().removeRegionTicket(TicketType.PORTAL, new ChunkPos(arrival), 3, arrival);
            });
        });
    }

    private static void returnWhileUnloaded(GameTestHelper h, Links.Link link, ServerSubLevel a,
            ServerSubLevel b, ServerLevel nether, CompoundTag stale) {
        var level = h.getLevel();
        var links = Links.get(level.getServer());
        var data = SubLevelSerializer.toData(a, List.of());
        var far = face(h, link, 0).getOriginPos();
        for (int i = 0; i < 2; i++) face(h, link, i).remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        SubLevelContainer.getContainer(level).removeSubLevel(a, SubLevelRemovalReason.UNLOADED);
        IPShipPortalAnchors.shatterCarriedPortals(b.getUniqueId(), "its ship is going through a portal");
        var home = h.absolutePos(new BlockPos(20, 9, 8)).getCenter();
        var back = IPSableBridge.moveThroughPortal(b, nether, level, home, null);
        h.assertTrue(back != null && link.to.dimension == Level.OVERWORLD, "return transfer");
        h.assertTrue(link.orientation == LinkOrientation.BACK, "lost exit mode on return");
        h.assertTrue(face(h, link, 2).getDestPos().distanceTo(far) < 0.01, "unloaded ship lost last pose");
        var late = GeneralBreakablePortal.ENTITY_TYPE.create(level);
        late.load(stale);
        var join = new net.neoforged.neoforge.event.entity.EntityJoinLevelEvent(late, level, true);
        PortalLinkerEvents.onJoin(join);
        h.assertTrue(join.isCanceled(), "old face resurrected after return");
        h.assertTrue(SubLevelSerializer.fullyLoad(level, data) != null, "failed to restore other ship");
        h.runAfterDelay(4, () -> {
            assertPair(h, link);
            level.setBlockAndUpdate(link.to.frame.iterator().next(), Blocks.AIR.defaultBlockState());
            links.sweep(level.getServer());
            h.assertTrue(links.linkAt(level, link.from.anchor) == null, "old link survived breaking");
            for (var ref : link.portals) h.assertTrue(level.getEntity(ref.id()) == null, "face survived");
            h.succeed();
        });
    }

    @GameTest(template = "pad", timeoutTicks = 100)
    public static void carryGroundLinkToNewPlot(GameTestHelper h) {
        var level = h.getLevel();
        var ship = assemble(level, frame(h, 5));
        var start = ship.getPlot().getCenterBlock();
        var link = link(h, start, frame(h, 22).click());
        // A 1.2 frame assembled onto a ship still has the IP tag but no NeoForge link marker.
        for (int i = 0; i < 4; i++) face(h, link, i).getPersistentData().remove(Links.ENTITY_LINK);
        h.runAfterDelay(3, () -> {
            var end = h.absolutePos(new BlockPos(11, 9, 8)).getCenter();
            IPShipPortalAnchors.shatterCarriedPortals(ship.getUniqueId(), "its ship is going through a portal");
            var moved = IPSableBridge.moveThroughPortal(ship, level, level, end, null);
            h.assertTrue(moved != null && !moved.shift().equals(BlockPos.ZERO), "no plot shift");
            var links = Links.get(level.getServer());
            h.assertTrue(links.linkAt(level, start) == null, "stale source index");
            h.assertTrue(links.linkAt(level, start.offset(moved.shift())) == link, "missing shifted index");
            h.runAfterDelay(4, () -> {
                assertPair(h, link);
                links.dismantle(level.getServer(), link.id);
                h.succeed();
            });
        });
    }
}
