package dev.wyseman.renderflushguard;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pure logic behind the block-tint guards, kept free of Minecraft types so it
 * can be exercised without bootstrapping the game.
 *
 * <p>Vanilla's {@code BlockColors.getColor(state, level, pos, tintIndex)} allows
 * a {@code null} level and position (item rendering and previews call it that
 * way) and every vanilla {@code BlockColor} copes with that. Some mod handlers
 * do not, and Gadgets n Gizmos' hologram projector calls it that way for every
 * tinted quad it draws.
 */
public final class TintGuard {
    private static final Logger LOGGER = LoggerFactory.getLogger("renderflushguard");

    /** More Red's {@code ColorHandlers.NO_TINT}. */
    public static final int NO_TINT = 0xFFFFFF;
    /** More Red's {@code ColorHandlers.UNLIT}, the tint of a wire with zero power. */
    public static final int UNLIT = 5636096;
    /** Highest tint index More Red's red alloy wire models use (0 core, 1-6 faces, 7-18 edges). */
    public static final int MAX_WIRE_TINT_INDEX = 18;

    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private TintGuard() {}

    /**
     * Tint for a red alloy wire drawn with no level to read power from. Every
     * tint index of the wire model maps to "no power" ({@code lerp(86, 255, 0) << 16},
     * identical to what the real handler returns for a wire carrying zero), and
     * an index outside the model gets the handler's own no-tint answer.
     */
    public static int redAlloyWireTintWithoutLevel(int tintIndex) {
        return tintIndex >= 0 && tintIndex <= MAX_WIRE_TINT_INDEX ? UNLIT : NO_TINT;
    }

    /**
     * A tint handler threw while the hologram projector asked it about a block
     * with no level. Draw that block untinted ({@code -1}, the "no handler"
     * answer) and say so, once per block, with the stack trace.
     */
    public static int recoverFromTintFailure(String blockId, int tintIndex, RuntimeException error) {
        if (REPORTED.add(blockId)) {
            LOGGER.warn("Tint handler for block {} threw {} for tint index {} with no level; drawing it untinted in the hologram. "
                + "Further failures for this block are not logged.", blockId, error.getClass().getSimpleName(), tintIndex, error);
        }
        return -1;
    }

    /** Test hook: how many distinct blocks were reported. */
    static int reportedCount() {
        return REPORTED.size();
    }

    /** Test hook: forget which blocks were already reported. */
    static void resetReported() {
        REPORTED.clear();
    }
}
