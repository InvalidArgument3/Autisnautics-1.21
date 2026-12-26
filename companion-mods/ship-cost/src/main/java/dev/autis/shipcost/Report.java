package dev.autis.shipcost;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns a ranked sample into chat or console lines. */
final class Report {
    private Report() {}

    static List<String> lines(ShipSampler.Result result, List<Ranking.Entry> ranked, int page) {
        List<String> lines = new ArrayList<>();
        lines.add(format("Ship physics, all ships together: %.2f ms per tick (measured over %d ticks). %d ships loaded, page %d of %d.",
                result.physicsMsPerTick(), result.ticks(), ranked.size(), page, Ranking.pages(ranked.size())));
        lines.add("Estimated order, not a timing of each ship: moving ships with many blocks against other ships or terrain rank high, and so do ships with many blocks in liquid, even at rest.");
        int number = (page - 1) * Ranking.PAGE_SIZE;
        for (Ranking.Entry entry : Ranking.page(ranked, page)) lines.add(line(++number, entry));
        if (result.unloaded() > 0) lines.add(result.unloaded() + " ships unloaded during the sample and are not listed.");
        if (page < Ranking.pages(ranked.size())) lines.add("Next: /shipcost page " + (page + 1));
        return lines;
    }

    private static String line(int number, Ranking.Entry entry) {
        ShipStats ship = entry.ship();
        String where = format("%d. ~%.0f%% %s | %s %d %d %d | ", number, entry.share() * 100, ship.name(),
                ship.dimension(), ship.x(), ship.y(), ship.z());
        String motion = ship.state().equals("moving") ? format("moving %.1f blocks/s", ship.speed()) : ship.state();
        if (!ship.scanned()) return where + format("mass %.0f | %s | blocks not checked in time", ship.mass(), motion);
        return where + format("%d blocks, mass %.0f | %s | about %d blocks touching (%d against %d other ships), %d in liquid",
                ship.blocks(), ship.mass(), motion, ship.touching(), ship.againstShips(), ship.shipsTouched(),
                ship.inLiquid());
    }

    private static String format(String pattern, Object... args) {
        return String.format(Locale.ROOT, pattern, args);
    }
}
