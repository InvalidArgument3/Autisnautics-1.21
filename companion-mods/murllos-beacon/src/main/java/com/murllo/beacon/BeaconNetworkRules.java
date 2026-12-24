package com.murllo.beacon;

import com.murllo.beacon.network.SyncBeaconBeamsPayload.InheritedFunnel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure server-side rules for sharing beacon benefits across same-dimension Sky Bridge
 * networks and deriving the inherited funnel rings rendered on each receiving beacon.
 *
 * <p>Each active sky-bridge-connected beacon contributes {@code levelsPerBeacon} (default 1)
 * level of its selected effect to linked beacons that have a <em>different</em> effect.
 * Multiple connected beacons with the same effect stack additively up to {@code maxSharedLevels},
 * and each contributing beacon adds one inherited funnel ring carrying its own shape and color.
 */
public final class BeaconNetworkRules {
    public static final int MAX_INHERITED_FUNNEL_RINGS = 24;

    private BeaconNetworkRules() {
    }

    public record Node<E>(
        BlockPos pos,
        Vec3 worldBase,
        int radius,
        int pyramidLevels,
        boolean paused,
        BeaconOptics optics,
        int anchorColor,
        int topFunnelBeamColor,
        BeaconVisualStyle visualStyle,
        E effect,
        int effectIndex
    ) {
        public Node {
            if (visualStyle == null) visualStyle = BeaconVisualStyle.DEFAULT;
            if (optics == null) optics = BeaconOptics.OPEN;
        }

        public Node(
            BlockPos pos, Vec3 worldBase, int radius, int pyramidLevels, boolean paused,
            BeaconOptics optics, int anchorColor, int topFunnelBeamColor,
            BeaconVisualStyle visualStyle, E effect
        ) {
            this(pos, worldBase, radius, pyramidLevels, paused, optics, anchorColor, topFunnelBeamColor,
                visualStyle, effect, -1);
        }
    }

    public record SharedResult<E>(
        Map<E, Integer> sharedLevelsByEffect,
        List<InheritedFunnel> inheritedFunnels
    ) {
        public static final SharedResult<?> EMPTY = new SharedResult<>(Map.of(), List.of());

        @SuppressWarnings("unchecked")
        public static <E> SharedResult<E> empty() {
            return (SharedResult<E>) EMPTY;
        }
    }

    /** Computes the top active funnel ring height (in blocks above the beacon base) for {@code pyramidLevels}. */
    public static double topFunnelHeight(int pyramidLevels) {
        int topIdx = Math.clamp(pyramidLevels - 1, 0, BeaconVisualStyle.FUNNEL_LEVEL_COUNT - 1);
        return 11.0 + 5.6 * topIdx;
    }

    /**
     * Resolves the shape ordinal to inherit from a connected source beacon:
     * {@code 0..5} when the source has a per-beacon custom style, or {@code -1} when
     * the source uses the viewer's client default shape.
     */
    public static int resolveSourceFunnelShape(BeaconVisualStyle style) {
        if (style != null && style.customized()) {
            return style.shape();
        }
        return -1;
    }

    /**
     * Resolves the 24-bit RGB color to inherit from a connected source beacon's funnel.
     */
    public static int resolveSourceFunnelRgb(BeaconVisualStyle style, int pyramidLevels, int topFunnelBeamColor, int baseColor) {
        int topIdx = Math.clamp(pyramidLevels - 1, 0, BeaconVisualStyle.FUNNEL_LEVEL_COUNT - 1);
        if (style != null && style.customized()) {
            if (style.funnelPerLevelColors()) {
                return style.funnelLevelRgb().get(topIdx) & 0xFFFFFF;
            }
            return switch (style.funnelColor()) {
                case BeaconVisualStyle.TINT_CUSTOM -> style.funnelRgb() & 0xFFFFFF;
                case BeaconVisualStyle.TINT_WHITE -> 0xFFFFFF;
                case BeaconVisualStyle.TINT_BLOCK -> baseColor & 0xFFFFFF;
                case BeaconVisualStyle.TINT_SPECTRUM -> {
                    double h = 11.0 + 5.6 * topIdx;
                    double hue = h / 49.0 - Math.floor(h / 49.0);
                    yield Mth.hsvToRgb((float) hue, 0.75f, 1.0f) & 0xFFFFFF;
                }
                default -> topFunnelBeamColor & 0xFFFFFF;
            };
        }
        return topFunnelBeamColor & 0xFFFFFF;
    }

    public static <E> Map<BlockPos, SharedResult<E>> computeSharedBenefits(
        List<Node<E>> nodes,
        boolean enabled,
        int levelsPerBeacon,
        int maxSharedLevels
    ) {
        if (!enabled || nodes == null || nodes.size() < 2 || levelsPerBeacon <= 0 || maxSharedLevels <= 0) {
            return Map.of();
        }
        int n = nodes.size();
        Map<BlockPos, SharedResult<E>> results = new HashMap<>();

        for (int i = 0; i < n; i++) {
            Node<E> receiver = nodes.get(i);
            if (receiver.paused() || receiver.effect() == null) {
                continue;
            }
            BeaconVisualStyle styleA = receiver.visualStyle();
            if (!styleA.bridges() || !receiver.optics().visibleAt(BeaconBridgeRules.ANCHOR_UP_OFFSET)) {
                continue;
            }

            List<Contributor<E>> contributors = null;
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                Node<E> source = nodes.get(j);
                if (source.paused() || source.effect() == null) continue;
                // Only share different effects than the receiving beacon's own selected power.
                if (source.effect().equals(receiver.effect())) continue;

                BeaconVisualStyle styleB = source.visualStyle();
                double worldDist = receiver.worldBase().distanceTo(source.worldBase());
                if (!BeaconBridgeRules.isConnected(
                    worldDist,
                    styleA.bridges(), styleA.matchingLinks(), styleA.useCombinedReach(),
                    receiver.paused(), receiver.optics(), receiver.anchorColor(), receiver.radius(),
                    styleB.bridges(), styleB.matchingLinks(), styleB.useCombinedReach(),
                    source.paused(), source.optics(), source.anchorColor(), source.radius()
                )) {
                    continue;
                }
                if (contributors == null) {
                    contributors = new ArrayList<>();
                }
                contributors.add(new Contributor<>(source, worldDist));
            }

            if (contributors == null || contributors.isEmpty()) {
                continue;
            }

            // Deterministic ordering (nearest source first, tie-break by position) so rings never flicker.
            contributors.sort((a, b) -> {
                int cmp = Double.compare(a.distance(), b.distance());
                if (cmp != 0) return cmp;
                return Long.compare(a.node().pos().asLong(), b.node().pos().asLong());
            });

            Map<E, Integer> sharedLevels = new LinkedHashMap<>();
            List<InheritedFunnel> inheritedFunnels = new ArrayList<>(Math.min(contributors.size(), MAX_INHERITED_FUNNEL_RINGS));

            for (Contributor<E> c : contributors) {
                Node<E> src = c.node();
                int prev = sharedLevels.getOrDefault(src.effect(), 0);
                int next = Math.min(maxSharedLevels, prev + levelsPerBeacon);
                sharedLevels.put(src.effect(), next);
                // Add an inherited funnel ring whenever this source actually contributes additional power.
                if (next > prev && inheritedFunnels.size() < MAX_INHERITED_FUNNEL_RINGS) {
                    int shape = resolveSourceFunnelShape(src.visualStyle());
                    int rgb = resolveSourceFunnelRgb(
                        src.visualStyle(), src.pyramidLevels(), src.topFunnelBeamColor(), src.optics().baseColor()
                    );
                    inheritedFunnels.add(new InheritedFunnel(shape, rgb, src.effectIndex()));
                }
            }

            results.put(
                receiver.pos(),
                new SharedResult<>(Map.copyOf(sharedLevels), List.copyOf(inheritedFunnels))
            );
        }

        return results;
    }

    private record Contributor<E>(Node<E> node, double distance) {
    }
}
