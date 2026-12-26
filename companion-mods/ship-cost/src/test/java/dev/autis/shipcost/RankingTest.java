package dev.autis.shipcost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RankingTest {
    private static ShipStats ship(String name, int blocks, int awakeTicks, double speed, int touching, int inLiquid) {
        return new ShipStats(name, "minecraft:overworld", 1, 2, 3, blocks, blocks, awakeTicks, 40, speed, touching,
                0, inLiquid, 0, true);
    }

    private static List<String> order(ShipStats... ships) {
        return Ranking.rank(List.of(ships)).stream().map(entry -> entry.ship().name()).toList();
    }

    @Test
    void awakeShipTouchingTerrainBeatsBiggerShipAtRest() {
        assertEquals(List.of("grinding", "flying", "parked"), order(
                ship("parked", 50_000, 0, 0, 9_000, 0),
                ship("flying", 500, 40, 12, 0, 0),
                ship("grinding", 500, 40, 0.01, 300, 0)));
    }

    @Test
    void shipAwakeForPartOfTheSampleCostsLess() {
        assertEquals(List.of("always", "briefly"), order(
                ship("briefly", 100, 4, 1, 100, 0),
                ship("always", 100, 40, 1, 100, 0)));
    }

    @Test
    void floatingShipCostsEvenAtRest() {
        assertEquals(List.of("floating", "flying", "parked"), order(
                ship("parked", 500, 0, 0, 500, 0),
                ship("flying", 500, 40, 12, 0, 0),
                ship("floating", 500, 0, 0, 0, 400)));
    }

    @Test
    void contactWithShipsCostsMoreThanWithTerrain() {
        ShipStats onTerrain = ship("onTerrain", 100, 40, 1, 100, 0);
        ShipStats onShip = new ShipStats("onShip", "minecraft:overworld", 1, 2, 3, 100, 100, 40, 40, 1, 100, 100, 0, 1,
                true);
        assertEquals(List.of("onShip", "onTerrain"), order(onTerrain, onShip));
    }

    @Test
    void sharesAddUpToOne() {
        List<Ranking.Entry> ranked = Ranking.rank(List.of(
                ship("a", 10, 40, 1, 5, 0), ship("b", 10, 20, 1, 50, 9), ship("c", 10, 0, 0, 50, 0)));
        assertEquals(1, ranked.stream().mapToDouble(Ranking.Entry::share).sum(), 1e-9);
    }

    @Test
    void allShipsAtRestHaveNoShareAndLargestIsFirst() {
        List<Ranking.Entry> ranked = Ranking.rank(List.of(ship("small", 1, 0, 0, 1, 0), ship("large", 9, 0, 0, 1, 0)));
        assertEquals("large", ranked.getFirst().ship().name());
        assertTrue(ranked.stream().allMatch(entry -> entry.share() == 0));
    }

    @Test
    void stateSeparatesMovingJitteringAndResting() {
        assertEquals("moving", ship("", 1, 40, 3, 0, 0).state());
        assertEquals("jittering", ship("", 1, 40, 0.001, 0, 0).state());
        assertEquals("at rest", ship("", 1, 0, 0, 0, 0).state());
    }

    @Test
    void pagesCoverEveryShipOnce() {
        List<Ranking.Entry> ranked = Ranking.rank(IntStream.range(0, 17)
                .mapToObj(i -> ship("s" + i, 1, 40, 1, i, 0)).toList());
        assertEquals(3, Ranking.pages(ranked.size()));
        assertEquals(ranked, IntStream.rangeClosed(1, 3).mapToObj(p -> Ranking.page(ranked, p))
                .flatMap(List::stream).toList());
        assertEquals(1, Ranking.pages(0));
        assertEquals(Collections.emptyList(), Ranking.page(List.of(), 1));
    }

    @Test
    void reportNumbersContinueAndUnscannedShipIsMarked() {
        ShipStats unscanned = new ShipStats("late", "minecraft:the_nether", 0, 0, 0, 0, 7, 40, 40, 1, 0, 0, 0, 0, false);
        List<ShipStats> ships = new java.util.ArrayList<>(Collections.nCopies(8, ship("near", 5, 40, 2, 30, 0)));
        ships.add(unscanned);
        List<Ranking.Entry> ranked = Ranking.rank(ships);
        List<String> lines = Report.lines(new ShipSampler.Result(ships, 40, 13.25, 2), ranked, 2);
        assertTrue(lines.get(0).contains("13.25 ms per tick"));
        assertTrue(lines.get(1).startsWith("Estimated"));
        assertTrue(lines.get(2).startsWith("9. ") && lines.get(2).contains("not checked in time"));
        assertTrue(lines.get(3).startsWith("2 ships unloaded"));
        assertTrue(Report.lines(new ShipSampler.Result(ships, 40, 1, 0), ranked, 1).getLast().endsWith("page 2"));
    }
}
