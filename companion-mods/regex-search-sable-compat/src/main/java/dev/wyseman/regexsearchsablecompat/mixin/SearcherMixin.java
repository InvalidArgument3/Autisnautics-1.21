package dev.wyseman.regexsearchsablecompat.mixin;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.natte.regex_search.config.Config;
import net.natte.regex_search.search.MarkedInventory;
import net.natte.regex_search.search.Searcher;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extends regex_search block scanning to nearby Sable sub-levels.
 *
 * Searcher.searchBlocks only scans world-space coordinates around the player,
 * missing all containers located in Sable sub-level plot coordinates.
 */
@Mixin(value = Searcher.class, remap = false)
public abstract class SearcherMixin {

    @Shadow
    @Final
    private ServerPlayer player;

    @Shadow
    @Final
    private int range;

    @Shadow
    @Final
    private List<MarkedInventory> resultInventories;

    @Shadow
    private MarkedInventory searchBlock(BlockPos blockPos, Level world, int recursionDepth) {
        throw new AssertionError();
    }

    @Inject(method = "searchBlocks", at = @At("TAIL"))
    private void regexSearchSable$searchSubLevelBlocks(Level level, CallbackInfo ci) {
        if (this.resultInventories.size() >= Config.maxInventories) {
            return;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }

        Vec3 playerPos = this.player.position();
        int r = this.range;
        BoundingBox3d searchBox = new BoundingBox3d(
            playerPos.x - r, playerPos.y - r, playerPos.z - r,
            playerPos.x + r, playerPos.y + r, playerPos.z + r
        );

        for (SubLevel subLevel : container.queryIntersecting(searchBox)) {
            if (this.resultInventories.size() >= Config.maxInventories) {
                return;
            }
            BoundingBox3dc plotBounds = subLevel.boundingBox();
            if (plotBounds == null
                || !Double.isFinite(plotBounds.minX()) || !Double.isFinite(plotBounds.maxX())
                || !Double.isFinite(plotBounds.minY()) || !Double.isFinite(plotBounds.maxY())
                || !Double.isFinite(plotBounds.minZ()) || !Double.isFinite(plotBounds.maxZ())) {
                continue;
            }

            Vector3d localPos = new Vector3d(playerPos.x, playerPos.y, playerPos.z);
            subLevel.logicalPose().transformPositionInverse(localPos);

            int minX = Math.max((int) Math.floor(plotBounds.minX()), (int) Math.floor(localPos.x) - r);
            int minY = Math.max((int) Math.floor(plotBounds.minY()), (int) Math.floor(localPos.y) - r);
            int minZ = Math.max((int) Math.floor(plotBounds.minZ()), (int) Math.floor(localPos.z) - r);
            int maxX = Math.min((int) Math.ceil(plotBounds.maxX()), (int) Math.ceil(localPos.x) + r);
            int maxY = Math.min((int) Math.ceil(plotBounds.maxY()), (int) Math.ceil(localPos.y) + r);
            int maxZ = Math.min((int) Math.ceil(plotBounds.maxZ()), (int) Math.ceil(localPos.z) + r);

            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        if (this.resultInventories.size() >= Config.maxInventories) {
                            return;
                        }
                        cursor.set(x, y, z);
                        MarkedInventory marked = this.searchBlock(cursor, level, Config.recursionLimit);
                        if (!marked.isEmpty()) {
                            this.resultInventories.add(marked);
                        }
                    }
                }
            }
        }
    }
}
