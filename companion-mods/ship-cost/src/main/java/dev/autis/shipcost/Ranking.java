package dev.autis.shipcost;

import java.util.Comparator;
import java.util.List;

/** Orders ships by estimated physics cost. */
final class Ranking {
    static final int PAGE_SIZE = 8;

    // Fitted to the measured time of all ships in test scenes (README). Only the ratios matter.
    private static final double AWAKE = 30;
    private static final double AWAKE_PER_BLOCK = 0.03;
    private static final double AWAKE_IN_CONTACT = 100;
    private static final double AWAKE_PER_TOUCHING_BLOCK = 0.6;
    private static final double AWAKE_PER_BLOCK_AGAINST_SHIP = 1.9;
    /** Buoyancy is worked out for sleeping ships too, so this one counts at rest as well. */
    private static final double PER_BLOCK_IN_LIQUID = 1.2;

    record Entry(ShipStats ship, double cost, double share) {}

    private Ranking() {}

    static double cost(ShipStats ship) {
        double awake = AWAKE + AWAKE_PER_BLOCK * ship.blocks()
                + (ship.touching() > 0 ? AWAKE_IN_CONTACT : 0)
                + AWAKE_PER_TOUCHING_BLOCK * ship.touching()
                + AWAKE_PER_BLOCK_AGAINST_SHIP * ship.againstShips();
        return ship.awakeFraction() * awake + PER_BLOCK_IN_LIQUID * ship.inLiquid();
    }

    static List<Entry> rank(List<ShipStats> ships) {
        double total = ships.stream().mapToDouble(Ranking::cost).sum();
        return ships.stream()
                .map(ship -> new Entry(ship, cost(ship), total == 0 ? 0 : cost(ship) / total))
                .sorted(Comparator.comparingDouble(Entry::cost).reversed()
                        .thenComparing(entry -> entry.ship().blocks(), Comparator.reverseOrder()))
                .toList();
    }

    static int pages(int entries) {
        return Math.max(1, Math.ceilDiv(entries, PAGE_SIZE));
    }

    static List<Entry> page(List<Entry> ranked, int page) {
        int from = Math.min((page - 1) * PAGE_SIZE, ranked.size());
        return ranked.subList(from, Math.min(from + PAGE_SIZE, ranked.size()));
    }
}
