package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pym.api.Plots;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.wyseman.pocketheightcompat.PlotHeightCompat;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Plots.class, remap = false)
public abstract class PlotsMixin {
    @Inject(method = "rebase", at = @At("HEAD"), cancellable = true)
    private static void autis$rebaseWithHeightClamp(
        CompoundTag plot,
        ServerLevel from,
        ServerLevel to,
        int toX,
        int toZ,
        CallbackInfoReturnable<int[]> cir
    ) {
        Vec3i xzDelta = Plots.delta(from, plot.getInt("plot_x"), plot.getInt("plot_z"), to, toX, toZ);
        int[] stats = PlotHeightCompat.rebasePlotInPlace(
            plot,
            toX,
            toZ,
            xzDelta,
            from.getMinBuildHeight(),
            from.getMinSection(),
            from.getSectionsCount(),
            to.getMinBuildHeight(),
            to.getMinSection(),
            to.getSectionsCount()
        );
        cir.setReturnValue(new int[]{stats[0], stats[1]});
    }

    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private static void autis$moveWithHeightClamp(
        CompoundTag plot,
        ServerLevel from,
        ServerLevel to,
        CallbackInfoReturnable<Vec3i> cir
    ) {
        ServerSubLevelContainer target = SubLevelContainer.getContainer(to);
        if (target == null
            || SubLevelContainer.getContainer(from) == null
            || plot.getInt("log_size") != target.getLogPlotSize()) {
            cir.setReturnValue(null);
            return;
        }
        if (!PlotHeightCompat.fitsDimension(plot, to)) {
            cir.setReturnValue(null);
            return;
        }
        int fromX = plot.getInt("plot_x");
        int fromZ = plot.getInt("plot_z");
        int[] slot = Plots.free(target, fromX, fromZ);
        if (slot == null) {
            cir.setReturnValue(null);
            return;
        }
        Vec3i xzDelta = Plots.delta(from, fromX, fromZ, to, slot[0], slot[1]);
        int blockShiftY = PlotHeightCompat.computeBlockShiftY(plot, from, to);
        boolean needRebase = !Vec3i.ZERO.equals(xzDelta)
            || blockShiftY != 0
            || from.getMinSection() != to.getMinSection()
            || from.getSectionsCount() != to.getSectionsCount();
        if (needRebase) {
            Plots.rebase(plot, from, to, slot[0], slot[1]);
        }
        cir.setReturnValue(blockShiftY == 0 ? xzDelta : new Vec3i(xzDelta.getX(), xzDelta.getY() + blockShiftY, xzDelta.getZ()));
    }
}
