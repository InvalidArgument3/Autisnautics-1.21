package com.murllo.beacon;

import com.murllo.beacon.network.BeaconWarpTargetsPayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.BeamEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(MurlloSBeacon.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeaconGameTests {
    @GameTest(template = "beacon_test", timeoutTicks = 120)
    public static void sharedPyramid(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos center = test.absolutePos(new BlockPos(15, 11, 15));
        List<BlockPos> bases = List.of(center, center.offset(4, 0, 4), center.offset(-4, 0, 4),
            center.offset(4, 0, -4), center.offset(-4, 0, -4));
        for (int t = 1; t <= 10; t++) {
            int d = 4 + t;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-d, -t, -d), center.offset(d, -t, d))) {
                level.setBlock(pos, Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        Block[] tops = {Blocks.NETHERITE_BLOCK, Blocks.EMERALD_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.GOLD_BLOCK, Blocks.IRON_BLOCK};
        for (int i = 0; i < bases.size(); i++) {
            BlockPos pos = bases.get(i);
            level.setBlockAndUpdate(pos.below(), tops[i].defaultBlockState());
            level.setBlockAndUpdate(pos, Blocks.BEACON.defaultBlockState());
            if (i != 0) level.setBlockAndUpdate(pos.above(5), Blocks.TINTED_GLASS.defaultBlockState());
        }
        level.setBlockAndUpdate(center.above(3), Blocks.RED_STAINED_GLASS.defaultBlockState());
        for (BlockPos pos : bases) {
            var beacon = (MurlloBeaconEntityAccess)level.getBlockEntity(pos);
            test.assertTrue(beacon != null && beacon.murllo$tryActivate(level, MobEffects.LUCK, 0, 1),
                "Activation refused at " + pos);
        }
        var side = (MurlloBeaconEntityAccess)level.getBlockEntity(bases.get(1));
        test.assertTrue(side.murllo$togglePause(level) && side.murllo$togglePause(level), "Pause and resume failed");
        var centerBeacon = (MurlloBeaconEntityAccess)level.getBlockEntity(center);
        BeaconVisualStyle customCenterStyle = new BeaconVisualStyle(
            true, true, true, true, true, true,
            true, true, BeaconVisualStyle.SHAPE_HEXAGON, BeaconVisualStyle.TINT_CUSTOM, 0xFF6B6B,
            true, true, true, true, true, BeaconVisualStyle.SHAPE_OCTAGON, BeaconVisualStyle.TINT_CUSTOM, 0xE855F5,
            true, true, true, BeaconVisualStyle.TINT_CUSTOM, 0x48FF91, 240, 1.5, 1.2, 0.6,
            true, true, true, true, true, true, BeaconVisualStyle.TINT_CUSTOM, 0xFFCE38, 80, 18.0, 0.35, 0.8,
            true, true, true, false, true, BeaconVisualStyle.AURORA_CUSTOM, 0x55FFCF, 0.35,
            false, true, true, false
        );
        test.assertTrue(centerBeacon.murllo$setVisualStyle(level, customCenterStyle, false), "Per-beacon visual style update failed");
        test.runAfterDelay(15, () -> {
            List<BeamEntry> entries = BeaconRegionData.get(level).createSyncPayload(level).beams();
            test.assertTrue(entries.size() == 5, "Expected all five active");
            test.assertTrue(entries.stream().allMatch(b -> b.pyramidLevels() == 10 && !b.paused()), "Wrong level or pause state");
            test.assertTrue(entries.stream().filter(b -> b.optics().beamLimit() == 5).count() == 4, "Outer caps missing");
            BeamEntry main = entries.stream().filter(b -> b.pos().equals(center)).findFirst().orElseThrow();
            test.assertTrue(main.optics().effectsLimit() == 0 && main.colorAtHeight(3) != -1, "Stained glass must color the center");
            test.assertTrue(main.visualStyle().equals(customCenterStyle), "Center beacon must sync its custom visual style");
            test.assertTrue(entries.stream().filter(b -> !b.pos().equals(center)).allMatch(b -> !b.visualStyle().customized()),
                "Other beacons must remain unaffected by center beacon customization");
            level.setBlockAndUpdate(bases.get(1).above(5), Blocks.GLASS.defaultBlockState());
            level.setBlockAndUpdate(bases.get(2).above(5), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(bases.get(3).above(5), Blocks.STONE.defaultBlockState());
            test.runAfterDelay(16, () -> {
                List<BeamEntry> changed = BeaconRegionData.get(level).createSyncPayload(level).beams();
                test.assertTrue(changed.size() == 5, "Opaque roofs must not disable beacons");
                test.assertTrue(changed.stream().anyMatch(b -> b.pos().equals(bases.get(3))
                    && b.optics().beamLimit() == 0 && b.optics().effectsLimit() == 0), "Roof must pass the beam by default");
                test.assertTrue(changed.stream().anyMatch(b -> b.pos().equals(bases.get(1))
                    && b.optics().effectsLimit() == 5 && b.optics().beamLimit() == 0), "Clear glass must only clip effects");
                test.assertTrue(changed.stream().anyMatch(b -> b.pos().equals(bases.get(2))
                    && b.optics().effectsLimit() == 0 && b.optics().beamLimit() == 0), "Cap removal failed");
                test.assertTrue(changed.stream().anyMatch(b -> b.pos().equals(center) && b.ageTicks() >= 30),
                    "A neighbor's change must not restart the center");
                var obstructedBeacon = (MurlloBeaconEntityAccess) level.getBlockEntity(bases.get(3));
                test.assertTrue(obstructedBeacon != null && obstructedBeacon.murllo$getPaidTier() >= 1,
                    "Roofed beacon must retain its paid tier");

                var stop = customCenterStyle.toTag();
                stop.putInt("flags", stop.getInt("flags") | Integer.MIN_VALUE);
                obstructedBeacon.murllo$setVisualStyle(level, BeaconVisualStyle.fromTag(stop), false);
                var roof = BeaconRegionData.get(level).createSyncPayload(level).beams().stream()
                    .filter(b -> b.pos().equals(bases.get(3))).findFirst().orElseThrow();
                test.assertTrue(roof.optics().clipBeam(256) == 5 && roof.optics().visibleAt(184)
                    && BeaconBridgeRules.canBridge(roof.optics()), "Only the beam should stop at the roof");
                // Isolate this corner for the two-beacon sharing checks below.
                stop.putInt("flags", stop.getInt("flags") & ~(1 << 27));
                obstructedBeacon.murllo$setVisualStyle(level, BeaconVisualStyle.fromTag(stop), false);

                // Waypoint naming, discovery tracking, and sky-bridge warp connectivity checks.
                centerBeacon.murllo$setWaypointName(level, "  Citadel Spire  ");
                test.assertTrue("Citadel Spire".equals(centerBeacon.murllo$getWaypointName()), "Waypoint name did not sanitize/persist");
                BeaconRegionData regionData = BeaconRegionData.get(level);
                UUID explorerId = UUID.randomUUID();
                test.assertFalse(regionData.hasDiscovered(center, explorerId), "Undiscovered beacon must start locked");

                // Center has matchingLinks=true and red glass, while bases.get(2) is white -> no link yet.
                BeaconWarpTargetsPayload mismatched = regionData.createWarpTargetsPayload(level, bases.get(2), "", explorerId);
                test.assertTrue(mismatched.canWarpFromOrigin() && mismatched.targets().isEmpty(),
                    "Mismatched color and glass-capped beacons must not appear as warp targets");

                // Disable matchingLinks on center: now center <-> bases.get(2) connect while glass-capped bases.get(1)/(4) stay excluded!
                BeaconVisualStyle unmatchingStyle = new BeaconVisualStyle(
                    true, true, true, true, true, true,
                    true, true, BeaconVisualStyle.SHAPE_HEXAGON, BeaconVisualStyle.TINT_CUSTOM, 0xFF6B6B,
                    true, true, true, true, true, BeaconVisualStyle.SHAPE_OCTAGON, BeaconVisualStyle.TINT_CUSTOM, 0xE855F5,
                    true, true, true, BeaconVisualStyle.TINT_CUSTOM, 0x48FF91, 240, 1.5, 1.2, 0.6,
                    true, true, true, true, true, true, BeaconVisualStyle.TINT_CUSTOM, 0xFFCE38, 80, 18.0, 0.35, 0.8,
                    true, true, true, false, true, BeaconVisualStyle.AURORA_CUSTOM, 0x55FFCF, 0.35,
                    false, true, false, false
                );
                test.assertTrue(centerBeacon.murllo$setVisualStyle(level, unmatchingStyle, false), "Disabling matchingLinks failed");
                BeaconWarpTargetsPayload beforeVisit = regionData.createWarpTargetsPayload(level, bases.get(2), "", explorerId);
                test.assertTrue(beforeVisit.targets().size() == 1
                    && beforeVisit.targets().get(0).pos().equals(center)
                    && "Citadel Spire".equals(beforeVisit.targets().get(0).name())
                    && beforeVisit.targets().get(0).discovered()
                    && beforeVisit.targets().get(0).xpCost() == 0,
                    "Connected network beacon must be immediately warpable without prior visit by default");

                test.assertTrue(regionData.markDiscovered(center, explorerId), "Marking discovery must return true once");
                test.assertFalse(regionData.markDiscovered(center, explorerId), "Duplicate discovery must return false");
                BeaconWarpTargetsPayload afterVisit = regionData.createWarpTargetsPayload(level, bases.get(2), "", explorerId);
                test.assertTrue(afterVisit.targets().size() == 1
                    && afterVisit.targets().get(0).discovered()
                    && afterVisit.targets().get(0).xpCost() == 0,
                    "Visited center beacon must remain unlocked for free warping");

                // Connected beacons with different effects share +1 level and sync inherited funnel rings.
                var regenCorner = (MurlloBeaconEntityAccess) level.getBlockEntity(bases.get(2));
                test.assertTrue(regenCorner != null && regenCorner.murllo$tryActivate(level, MobEffects.REGENERATION, 0, 3),
                    "Switching bases.get(2) to Regeneration failed");
                var networkShares = regionData.computeNetworkShares(level);
                test.assertTrue(networkShares.containsKey(center)
                    && Integer.valueOf(1).equals(networkShares.get(center).sharedLevelsByEffect().get(MobEffects.REGENERATION)),
                    "Center Luck beacon must receive +1 level of Regeneration from linked corner beacon");
                test.assertTrue(networkShares.containsKey(bases.get(2))
                    && Integer.valueOf(1).equals(networkShares.get(bases.get(2)).sharedLevelsByEffect().get(MobEffects.LUCK)),
                    "Corner Regen beacon must receive +1 level of Luck from linked center beacon");
                List<BeamEntry> sharedBeams = regionData.createSyncPayload(level).beams();
                BeamEntry cornerSynced = sharedBeams.stream().filter(b -> b.pos().equals(bases.get(2))).findFirst().orElseThrow();
                test.assertTrue(cornerSynced.effectIndex() == BeaconRules.getEffectIndex(MobEffects.REGENERATION),
                    "Corner beacon must sync its own Regeneration effect index");
                test.assertTrue(cornerSynced.inheritedFunnels().size() == 1
                    && cornerSynced.inheritedFunnels().get(0).shape() == BeaconVisualStyle.SHAPE_OCTAGON
                    && cornerSynced.inheritedFunnels().get(0).rgb() == 0xE855F5
                    && cornerSynced.inheritedFunnels().get(0).effectIndex() == BeaconRules.getEffectIndex(MobEffects.LUCK),
                    "Corner beacon must inherit center beacon's Octagon shape, custom color, and Luck spell circle");

                // Clear-glass-capped beacon cannot initiate warps because its sky bridge anchor is blocked.
                BeaconWarpTargetsPayload glassBlocked = regionData.createWarpTargetsPayload(level, bases.get(1), "", explorerId);
                test.assertFalse(glassBlocked.canWarpFromOrigin(), "Glass-capped beacon must not allow sky-bridge warping");

                // Dimensional Rift: 64-block cavern ceiling clearance + open-sky buildLimit+100 rift + Rift-to-Rift warping.
                BlockPos cavernPos = bases.get(3);
                var cavernBeacon = (MurlloBeaconEntityAccess) level.getBlockEntity(cavernPos);
                test.assertTrue(cavernBeacon != null, "Cavern beacon entity missing");
                cavernBeacon.murllo$setVisualStyle(level, BeaconVisualStyle.DEFAULT, false);
                level.setBlockAndUpdate(cavernPos.above(5), Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(cavernPos.above(63), Blocks.STONE.defaultBlockState());
                test.assertTrue(cavernBeacon.murllo$unlockDimensionalRift(level), "First Dimensional Rift unlock must succeed");
                test.assertFalse(cavernBeacon.murllo$unlockDimensionalRift(level), "Duplicate Dimensional Rift unlock must return false");
                test.assertTrue(cavernBeacon.murllo$tryActivate(level, MobEffects.LUCK, 0, 1),
                    "Low ceilings must allow activation");

                test.assertFalse(BeaconOptics.scan(level, cavernPos, true).optics().hasDimensionalRift(),
                    "Rifts still require 64 blocks of clearance");

                // Move roof to exactly +64 blocks to allow the rift.
                level.setBlockAndUpdate(cavernPos.above(63), Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(cavernPos.above(64), Blocks.STONE.defaultBlockState());
                test.assertTrue(cavernBeacon.murllo$tryActivate(level, MobEffects.LUCK, 0, 1),
                    "Dimensional Rift beacon with 64 blocks headroom must activate under solid roof");

                // Unlock Dimensional Rift on open-sky center beacon as well.
                test.assertTrue(centerBeacon.murllo$unlockDimensionalRift(level), "Center Dimensional Rift unlock must succeed");
                List<BeamEntry> riftEntries = regionData.createSyncPayload(level).beams();
                BeamEntry cavernEntry = riftEntries.stream().filter(b -> b.pos().equals(cavernPos)).findFirst().orElseThrow();
                BeamEntry centerRiftEntry = riftEntries.stream().filter(b -> b.pos().equals(center)).findFirst().orElseThrow();
                test.assertTrue(cavernEntry.dimensionalUnlocked() && cavernEntry.optics().riftHeight() == 64,
                    "Cavern Dimensional Rift must open right at the +64 ceiling block");
                int expectedSkyRift = (level.getMaxBuildHeight() + BeaconOptics.SKY_RIFT_ABOVE_BUILD_LIMIT) - center.getY();
                test.assertTrue(centerRiftEntry.dimensionalUnlocked() && centerRiftEntry.optics().riftHeight() == expectedSkyRift,
                    "Open-sky Dimensional Rift must open at 100 blocks above build limit");

                // Same-dimension Rift-unlocked cavern beacon still skybridges to the center beacon!
                BeaconWarpTargetsPayload cavernTargets = regionData.createWarpTargetsPayload(level, cavernPos, "", explorerId);
                test.assertTrue(cavernTargets.canWarpFromOrigin() && cavernTargets.originDimensionalUnlocked()
                    && cavernTargets.originRiftHeight() == 64
                    && cavernTargets.targets().stream().anyMatch(t -> t.pos().equals(center) && !t.dimensional() && t.discovered()),
                    "Same-dimension Dimensional Rift beacon must skybridge to other beacons in the same dimension");
                test.succeed();
            });
        });
    }
}
