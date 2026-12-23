package net.autisnautics.shipclaims;

import static org.junit.jupiter.api.Assertions.*;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.autisnautics.shipclaims.network.ConsoleActionPayload;
import net.autisnautics.shipclaims.network.ConsoleStatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class ShipClaimsTest {

    @Test
    void fleetSavedDataRoundTripPreservesAllFields() {
        FleetSavedData fleet = new FleetSavedData();
        UUID shipId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        UUID friendA = UUID.randomUUID();
        UUID friendB = UUID.randomUUID();

        ShipRecord ship = new ShipRecord(owner, new BlockPos(-42, 125, 35));
        ship.name = "USS Enterprise";
        ship.mode = ShipRecord.MODE_ALLIES;
        ship.claimed = true;
        ship.load = true;
        ship.simulate = true;
        ship.chunks.addAll(List.of(34L, -6L, Long.MAX_VALUE));
        ship.trusted.add(friendA);
        ship.trusted.add(friendB);
        fleet.ships.put(shipId, ship);

        CompoundTag saved = fleet.save(new CompoundTag(), null);
        FleetSavedData restored = new FleetSavedData(saved, null);

        ShipRecord loaded = restored.ships.get(shipId);
        assertNotNull(loaded);
        assertEquals(owner, loaded.owner);
        assertEquals(ship.offset, loaded.offset);
        assertEquals("USS Enterprise", loaded.name);
        assertEquals(ShipRecord.MODE_ALLIES, loaded.mode);
        assertTrue(loaded.claimed);
        assertTrue(loaded.load);
        assertTrue(loaded.simulate);
        assertEquals(ship.chunks, loaded.chunks);
        assertEquals(ship.trusted, loaded.trusted);
        assertTrue(restored.index.isEmpty());
    }

    @Test
    void loadsLegacy011SavedDataCleanly() {
        UUID shipId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();

        CompoundTag legacyShip = new CompoundTag();
        legacyShip.putUUID("owner", owner);
        legacyShip.putLong("offset", new BlockPos(5, 10, -3).asLong());
        legacyShip.putInt("mode", 1);
        legacyShip.putBoolean("claimed", true);
        legacyShip.putBoolean("load", false);
        legacyShip.putBoolean("physics", false);
        legacyShip.putLongArray("chunks", new long[]{100L, 101L});

        CompoundTag root = new CompoundTag();
        root.put(shipId.toString(), legacyShip);

        FleetSavedData restored = new FleetSavedData(root, null);
        ShipRecord loaded = restored.ships.get(shipId);
        assertNotNull(loaded);
        assertEquals(owner, loaded.owner);
        assertEquals("", loaded.name);
        assertTrue(loaded.trusted.isEmpty());
        assertEquals(2, loaded.chunks.size());
        assertTrue(loaded.claimed);
    }

    @Test
    void virtualClaimOwnerUuidIsDeterministicAndDistinctFromPlayer() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();

        UUID virtualA1 = ShipRecord.virtualClaimOwnerId(playerA);
        UUID virtualA2 = ShipRecord.virtualClaimOwnerId(playerA);
        UUID virtualB = ShipRecord.virtualClaimOwnerId(playerB);

        assertEquals(virtualA1, virtualA2);
        assertNotEquals(playerA, virtualA1);
        assertNotEquals(virtualA1, virtualB);
    }

    @Test
    void separatePerPlayerShipClaimQuotaRules() {
        // Default 5 ships per player
        assertTrue(FleetSavedData.canClaimAnotherShip(0, 5, false, true));
        assertTrue(FleetSavedData.canClaimAnotherShip(4, 5, false, true));
        assertFalse(FleetSavedData.canClaimAnotherShip(5, 5, false, true));
        assertFalse(FleetSavedData.canClaimAnotherShip(7, 5, false, true));

        // Op bypass toggle
        assertTrue(FleetSavedData.canClaimAnotherShip(5, 5, true, true));
        assertFalse(FleetSavedData.canClaimAnotherShip(5, 5, true, false));

        // Unlimited (0)
        assertTrue(FleetSavedData.canClaimAnotherShip(50, 0, false, false));

        // Force-loaded ships cap
        assertTrue(FleetSavedData.canForceloadAnotherShip(0, 1, false, true));
        assertFalse(FleetSavedData.canForceloadAnotherShip(1, 1, false, true));
        assertTrue(FleetSavedData.canForceloadAnotherShip(1, 1, true, true));
    }

    @Test
    void accessModeAndTrustedListSemantics() {
        UUID owner = UUID.randomUUID();
        UUID trusted = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();

        ShipRecord ship = new ShipRecord(owner, BlockPos.ZERO);
        ship.mode = ShipRecord.MODE_PRIVATE;
        ship.trusted.add(trusted);

        assertTrue(ship.allowedByUuid(owner, null, null));
        assertTrue(ship.allowedByUuid(trusted, null, null));
        assertFalse(ship.allowedByUuid(stranger, null, null));

        ship.mode = ShipRecord.MODE_PUBLIC;
        assertTrue(ship.allowedByUuid(stranger, null, null));
    }

    @Test
    void sanitizeNameTrimsAndStripsControlCharacters() {
        assertEquals("Sky Galleon", ShipRecord.sanitizeName("  §6Sky \nGalleon\t  "));
        assertEquals(ShipRecord.MAX_NAME_LENGTH,
                ShipRecord.sanitizeName("A".repeat(80)).length());
        assertEquals("", ShipRecord.sanitizeName(null));
    }

    @Test
    void networkPayloadsRoundTripThroughStreamCodec() {
        UUID shipId = UUID.randomUUID();
        UUID friendId = UUID.randomUUID();
        UUID partyId = UUID.randomUUID();
        BlockPos pos = new BlockPos(12, 80, -34);

        ConsoleStatePayload state = new ConsoleStatePayload(
                pos,
                ResourceLocation.parse("minecraft:overworld"),
                shipId,
                "HMS Nautilus",
                "Phantomewzik",
                true,
                false,
                true,
                ShipRecord.MODE_ALLIES,
                14,
                14,
                256,
                2,
                5,
                true,
                false,
                false,
                false,
                false,
                0,
                1,
                "FTB Team: Skyworks (3 members, 2 allies)",
                List.of(new ConsoleStatePayload.TrustedEntry(friendId, "Regaccio", true)),
                List.of("Khrizto", "Bazul"),
                true,
                List.of(new ConsoleStatePayload.OpacPartyEntry(partyId, "AngelEnvy", true)),
                "",
                "Ship claimed — 14 plot chunks protected.",
                false
        );

        RegistryFriendlyByteBuf stateBuf = new RegistryFriendlyByteBuf(Unpooled.buffer(), null, null);
        ConsoleStatePayload.STREAM_CODEC.encode(stateBuf, state);
        ConsoleStatePayload decodedState = ConsoleStatePayload.STREAM_CODEC.decode(stateBuf);
        assertEquals(state, decodedState);

        ConsoleActionPayload action = ConsoleActionPayload.withText(pos, ConsoleActionPayload.ACTION_SET_NAME, "HMS Nautilus");
        RegistryFriendlyByteBuf actionBuf = new RegistryFriendlyByteBuf(Unpooled.buffer(), null, null);
        ConsoleActionPayload.STREAM_CODEC.encode(actionBuf, action);
        ConsoleActionPayload decodedAction = ConsoleActionPayload.STREAM_CODEC.decode(actionBuf);
        assertEquals(action, decodedAction);
    }
}
