package dev.wyseman.pocketheightcompat;

import com.misterblusky9.pym.api.Detached;
import dev.ryanhcode.sable.companion.math.Pose3d;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;

/**
 * Pure plot-height rebasing helpers for cross-height Pym/Pocket transfers and client preview mirrors.
 * Preserves world Y whenever all populated sections fit in the destination dimension, and clamps
 * plot-wide across every chunk into [0, dstSectionCount - 1] when migrating from a taller dimension
 * (e.g., 720-block Overworld) into a shorter one (e.g., 256-block Nether).
 */
public final class PlotHeightCompat {
    private PlotHeightCompat() {}

    private static boolean hasSolidBlocks(CompoundTag section) {
        if (section == null || section.isEmpty()) return false;
        if (!section.contains("block_states", Tag.TAG_COMPOUND)) return true;
        CompoundTag blockStates = section.getCompound("block_states");
        if (!blockStates.contains("palette", Tag.TAG_LIST)) return true;
        ListTag palette = blockStates.getList("palette", Tag.TAG_COMPOUND);
        if (palette.isEmpty()) return false;
        if (palette.size() > 1) return true;
        String name = palette.getCompound(0).getString("Name");
        return !name.equals("minecraft:air") && !name.equals("minecraft:cave_air") && !name.equals("minecraft:void_air");
    }

    /** Returns {minSectionIndex, maxSectionIndex} across all chunks in a Sable plot tag, or null if empty. */
    public static int[] usedSectionRange(CompoundTag plotTag) {
        if (plotTag == null || plotTag.isEmpty()) return null;
        CompoundTag chunks = plotTag.getCompound("chunks");
        int minSolid = Integer.MAX_VALUE, maxSolid = Integer.MIN_VALUE;
        int minAny = Integer.MAX_VALUE, maxAny = Integer.MIN_VALUE;
        for (String chunkKey : chunks.getAllKeys()) {
            CompoundTag sections = chunks.getCompound(chunkKey).getCompound("sections");
            for (String key : sections.getAllKeys()) {
                int idx;
                try {
                    idx = Integer.parseInt(key);
                } catch (NumberFormatException ignored) {
                    continue;
                }
                if (idx < minAny) minAny = idx;
                if (idx > maxAny) maxAny = idx;
                if (hasSolidBlocks(sections.getCompound(key))) {
                    if (idx < minSolid) minSolid = idx;
                    if (idx > maxSolid) maxSolid = idx;
                }
            }
        }
        if (minSolid <= maxSolid) return new int[]{minSolid, maxSolid};
        if (minAny <= maxAny) return new int[]{minAny, maxAny};
        return null;
    }

    public static boolean fitsSectionCount(CompoundTag plotTag, int dstSectionCount) {
        int[] used = usedSectionRange(plotTag);
        if (used == null) return true;
        return (used[1] - used[0] + 1) <= dstSectionCount;
    }

    public static boolean fitsDimension(CompoundTag plotTag, ServerLevel target) {
        return target != null && fitsSectionCount(plotTag, target.getSectionsCount());
    }

    public static int computeSectionShift(CompoundTag plotTag, int srcMinSection, int dstMinSection, int dstSectionCount) {
        int shift = srcMinSection - dstMinSection;
        int[] used = usedSectionRange(plotTag);
        if (used != null && dstSectionCount > 0) {
            int span = used[1] - used[0] + 1;
            if (span <= dstSectionCount) {
                if (used[0] + shift < 0) {
                    shift = -used[0];
                }
                if (used[1] + shift >= dstSectionCount) {
                    shift = (dstSectionCount - 1) - used[1];
                }
            }
        }
        return shift;
    }

    public static int computeBlockShiftY(
        CompoundTag plotTag,
        int srcMinBuildHeight,
        int srcMinSection,
        int dstMinBuildHeight,
        int dstMinSection,
        int dstSectionCount
    ) {
        int sectionShift = computeSectionShift(plotTag, srcMinSection, dstMinSection, dstSectionCount);
        return (dstMinBuildHeight - srcMinBuildHeight) + (sectionShift << 4);
    }

    public static int computeBlockShiftY(CompoundTag plotTag, ServerLevel from, ServerLevel to) {
        if (plotTag == null || from == null || to == null) return 0;
        if (from.getMinSection() == to.getMinSection()
            && from.getMinBuildHeight() == to.getMinBuildHeight()
            && from.getSectionsCount() == to.getSectionsCount()) {
            return 0;
        }
        return computeBlockShiftY(
            plotTag,
            from.getMinBuildHeight(),
            from.getMinSection(),
            to.getMinBuildHeight(),
            to.getMinSection(),
            to.getSectionsCount()
        );
    }

    public static CompoundTag restackSections(CompoundTag sections, int shift, int dstSectionCount) {
        CompoundTag moved = new CompoundTag();
        for (String key : sections.getAllKeys()) {
            int idx;
            try {
                idx = Integer.parseInt(key);
            } catch (NumberFormatException ignored) {
                continue;
            }
            int next = idx + shift;
            if (next >= 0 && next < dstSectionCount) {
                Tag value = sections.get(key);
                if (value != null) {
                    moved.put(Integer.toString(next), value.copy());
                }
            }
        }
        return moved;
    }

    public static int shiftCoordList(ListTag entries, Vec3i delta) {
        if (entries == null || entries.isEmpty() || Vec3i.ZERO.equals(delta)) return 0;
        int shifted = 0;
        int dx = delta.getX(), dy = delta.getY(), dz = delta.getZ();
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (!entry.contains("x", Tag.TAG_ANY_NUMERIC)
                || !entry.contains("y", Tag.TAG_ANY_NUMERIC)
                || !entry.contains("z", Tag.TAG_ANY_NUMERIC)) {
                continue;
            }
            entry.putInt("x", entry.getInt("x") + dx);
            entry.putInt("y", entry.getInt("y") + dy);
            entry.putInt("z", entry.getInt("z") + dz);
            shifted++;
        }
        return shifted;
    }

    /**
     * Rebase a plot tag in-place across dimensions with height clamping.
     * Returns {blockEntitiesShifted, ticksShifted, blockShiftY}.
     */
    public static int[] rebasePlotInPlace(
        CompoundTag plotTag,
        int toX,
        int toZ,
        Vec3i xzDelta,
        int srcMinBuildHeight,
        int srcMinSection,
        int srcSectionCount,
        int dstMinBuildHeight,
        int dstMinSection,
        int dstSectionCount
    ) {
        int sectionShift = computeSectionShift(plotTag, srcMinSection, dstMinSection, dstSectionCount);
        int blockShiftY = (dstMinBuildHeight - srcMinBuildHeight) + (sectionShift << 4);
        Vec3i totalDelta = new Vec3i(xzDelta.getX(), xzDelta.getY() + blockShiftY, xzDelta.getZ());

        plotTag.putInt("plot_x", toX);
        plotTag.putInt("plot_z", toZ);
        if (plotTag.contains("min_section_y", Tag.TAG_INT)) {
            plotTag.putInt("min_section_y", dstMinSection);
        }

        int blockEntities = 0;
        int ticks = 0;
        boolean needRestack = sectionShift != 0 || srcSectionCount != dstSectionCount;
        CompoundTag chunks = plotTag.getCompound("chunks");
        for (String key : chunks.getAllKeys()) {
            CompoundTag chunk = chunks.getCompound(key);
            if (needRestack) {
                chunk.put("sections", restackSections(chunk.getCompound("sections"), sectionShift, dstSectionCount));
            }
            blockEntities += shiftCoordList(chunk.getList("block_entities", Tag.TAG_COMPOUND), totalDelta);
            ticks += shiftCoordList(chunk.getList("block_ticks", Tag.TAG_COMPOUND), totalDelta);
            ticks += shiftCoordList(chunk.getList("fluid_ticks", Tag.TAG_COMPOUND), totalDelta);
        }
        return new int[]{blockEntities, ticks, blockShiftY};
    }

    /**
     * Rebase a mirror plot tag in-place across dimensions and/or plot slots (to avoid colliding with
     * live sub-levels occupying the source dimension's plot slot in targetLevel).
     * Returns the full 3D block shift (dx, dy, dz) applied to plot-space coordinates.
     */
    public static Vec3i rebaseMirrorPlotToSlotInPlace(
        CompoundTag plotTag,
        int toX,
        int toZ,
        Vec3i xzDelta,
        ServerLevel sourceLevel,
        ServerLevel targetLevel
    ) {
        if (plotTag == null || plotTag.isEmpty() || sourceLevel == null || targetLevel == null) {
            return Vec3i.ZERO;
        }
        int[] stats = rebasePlotInPlace(
            plotTag,
            toX,
            toZ,
            xzDelta,
            sourceLevel.getMinBuildHeight(),
            sourceLevel.getMinSection(),
            sourceLevel.getSectionsCount(),
            targetLevel.getMinBuildHeight(),
            targetLevel.getMinSection(),
            targetLevel.getSectionsCount()
        );
        return new Vec3i(xzDelta.getX(), xzDelta.getY() + stats[2], xzDelta.getZ());
    }

    /**
     * Vertically rebases a mirror plot tag (in-place) from sourceLevel to targetLevel for preview rendering.
     * Returns the block Y shift applied.
     */
    public static int rebaseMirrorPlotInPlace(CompoundTag plotTag, ServerLevel sourceLevel, ServerLevel targetLevel) {
        if (plotTag == null || plotTag.isEmpty() || sourceLevel == null || targetLevel == null) return 0;
        if (sourceLevel.getMinSection() == targetLevel.getMinSection()
            && sourceLevel.getMinBuildHeight() == targetLevel.getMinBuildHeight()
            && sourceLevel.getSectionsCount() == targetLevel.getSectionsCount()) {
            return 0;
        }
        int sectionShift = computeSectionShift(
            plotTag,
            sourceLevel.getMinSection(),
            targetLevel.getMinSection(),
            targetLevel.getSectionsCount()
        );
        int blockShiftY = (targetLevel.getMinBuildHeight() - sourceLevel.getMinBuildHeight()) + (sectionShift << 4);
        if (plotTag.contains("min_section_y", Tag.TAG_INT)) {
            plotTag.putInt("min_section_y", targetLevel.getMinSection());
        }
        Vec3i yDelta = new Vec3i(0, blockShiftY, 0);
        CompoundTag chunks = plotTag.getCompound("chunks");
        for (String key : chunks.getAllKeys()) {
            CompoundTag chunk = chunks.getCompound(key);
            chunk.put("sections", restackSections(chunk.getCompound("sections"), sectionShift, targetLevel.getSectionsCount()));
            shiftCoordList(chunk.getList("block_entities", Tag.TAG_COMPOUND), yDelta);
            shiftCoordList(chunk.getList("block_ticks", Tag.TAG_COMPOUND), yDelta);
            shiftCoordList(chunk.getList("fluid_ticks", Tag.TAG_COMPOUND), yDelta);
        }
        return blockShiftY;
    }

    /**
     * Adjusts a child/rider relative Pose3d after root plot shifted by rootDelta and child plot shifted by childDelta.
     */
    public static void shiftRelativePoseInPlace(CompoundTag childTag, Vec3i rootDelta, Vec3i childDelta) {
        if (childTag == null || !childTag.contains("relative", Tag.TAG_COMPOUND)) return;
        if (Vec3i.ZERO.equals(rootDelta) && Vec3i.ZERO.equals(childDelta)) return;
        Pose3d rel = Detached.loadPose(childTag.getCompound("relative"));
        rel.position().add(rootDelta.getX(), rootDelta.getY(), rootDelta.getZ());
        rel.rotationPoint().add(childDelta.getX(), childDelta.getY(), childDelta.getZ());
        childTag.put("relative", Detached.savePose(rel));
    }

    /**
     * Rebase mirror children/welded riders for a viewer in targetLevel, keeping relative poses aligned.
     */
    public static void rebaseMirrorChildrenInPlace(
        CompoundTag childrenTag,
        int rootDy,
        ServerLevel sourceLevel,
        ServerLevel targetLevel
    ) {
        if (childrenTag == null || childrenTag.isEmpty() || sourceLevel == null || targetLevel == null) return;
        ListTag children = childrenTag.getList("children", Tag.TAG_COMPOUND);
        for (int i = 0; i < children.size(); i++) {
            CompoundTag child = children.getCompound(i);
            int childDy = 0;
            if (child.contains("plot", Tag.TAG_COMPOUND)) {
                childDy = rebaseMirrorPlotInPlace(child.getCompound("plot"), sourceLevel, targetLevel);
            }
            shiftRelativePoseInPlace(child, new Vec3i(0, rootDy, 0), new Vec3i(0, childDy, 0));
        }
    }

    /**
     * Client-side defensive sanitizer for Mirrors.open: if any section key falls outside
     * [0, dstSectionCount - 1], returns a clamped copy so Mirrors.chunk cannot throw AIOOBE.
     */
    public static CompoundTag sanitizeClientMirrorPlot(CompoundTag plotTag, int dstSectionCount) {
        if (plotTag == null || plotTag.isEmpty() || dstSectionCount <= 0) return plotTag;
        int[] used = usedSectionRange(plotTag);
        if (used == null || (used[0] >= 0 && used[1] < dstSectionCount)) {
            return plotTag;
        }
        int span = used[1] - used[0] + 1;
        int shift = 0;
        if (span <= dstSectionCount) {
            if (used[0] < 0) shift = -used[0];
            else if (used[1] >= dstSectionCount) shift = (dstSectionCount - 1) - used[1];
        } else {
            shift = -used[0];
        }
        CompoundTag copy = plotTag.copy();
        Vec3i yDelta = new Vec3i(0, shift << 4, 0);
        CompoundTag chunks = copy.getCompound("chunks");
        for (String key : chunks.getAllKeys()) {
            CompoundTag chunk = chunks.getCompound(key);
            chunk.put("sections", restackSections(chunk.getCompound("sections"), shift, dstSectionCount));
            shiftCoordList(chunk.getList("block_entities", Tag.TAG_COMPOUND), yDelta);
        }
        return copy;
    }
}
