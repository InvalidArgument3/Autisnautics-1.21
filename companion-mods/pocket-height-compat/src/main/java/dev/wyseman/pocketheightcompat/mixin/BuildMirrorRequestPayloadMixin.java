package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pocket.build.BuildSites;
import com.misterblusky9.pocket.build.CarriedBuilds;
import com.misterblusky9.pocket.network.BuildMirrorPayload;
import com.misterblusky9.pocket.network.BuildMirrorRequestPayload;
import com.misterblusky9.pocket.pocket.PocketedSubLevelSavedData;
import com.misterblusky9.pym.api.Plots;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.wyseman.pocketheightcompat.PlotHeightCompat;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BuildMirrorRequestPayload.class, remap = false)
public abstract class BuildMirrorRequestPayloadMixin {
    @Shadow
    @Final
    private UUID token;

    @Unique
    private static Vec3i autis$rebaseOneMirrorPlot(
        CompoundTag plot,
        ServerLevel sourceLevel,
        ServerLevel targetLevel,
        ServerSubLevelContainer targetContainer,
        Set<Integer> reserved
    ) {
        if (plot == null || plot.isEmpty() || sourceLevel == null || targetLevel == null) {
            return Vec3i.ZERO;
        }
        int srcX = plot.getInt("plot_x");
        int srcZ = plot.getInt("plot_z");
        int dstX = srcX;
        int dstZ = srcZ;
        if (targetContainer != null) {
            int[] freeSlot = Plots.free(targetContainer, srcX, srcZ, reserved);
            if (freeSlot != null) {
                dstX = freeSlot[0];
                dstZ = freeSlot[1];
                reserved.add(targetContainer.getIndex(dstX, dstZ));
            }
        }
        boolean slotMoved = dstX != srcX || dstZ != srcZ;
        boolean dimDiff = sourceLevel != targetLevel;
        if (!slotMoved && !dimDiff) {
            return Vec3i.ZERO;
        }
        Vec3i xzDelta = Plots.delta(sourceLevel, srcX, srcZ, targetLevel, dstX, dstZ);
        return PlotHeightCompat.rebaseMirrorPlotToSlotInPlace(plot, dstX, dstZ, xzDelta, sourceLevel, targetLevel);
    }

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void autis$handleCrossHeightMirror(ServerPlayer player, CallbackInfo ci) {
        BuildMirrorPayload live = CarriedBuilds.mirror(this.token, player);
        if (live != null) {
            PacketDistributor.sendToPlayer(player, live);
            ci.cancel();
            return;
        }
        ServerLevel targetLevel = player.serverLevel();
        ServerLevel sourceLevel = BuildSites.storedIn(targetLevel, this.token);
        CompoundTag fullTag = sourceLevel == null
            ? null
            : PocketedSubLevelSavedData.getOrLoad(sourceLevel).getCopy(this.token);
        CompoundTag plot = fullTag == null ? new CompoundTag() : fullTag.getCompound("plot");
        CompoundTag children = BuildSites.mirrorChildren(targetLevel, this.token);
        if (sourceLevel != null && !plot.isEmpty()) {
            ServerSubLevelContainer targetContainer = SubLevelContainer.getContainer(targetLevel);
            Set<Integer> reserved = new HashSet<>();
            Vec3i rootDelta = autis$rebaseOneMirrorPlot(plot, sourceLevel, targetLevel, targetContainer, reserved);
            ListTag childList = children.getList("children", Tag.TAG_COMPOUND);
            for (int i = 0; i < childList.size(); i++) {
                CompoundTag child = childList.getCompound(i);
                Vec3i childDelta = child.contains("plot", Tag.TAG_COMPOUND)
                    ? autis$rebaseOneMirrorPlot(child.getCompound("plot"), sourceLevel, targetLevel, targetContainer, reserved)
                    : Vec3i.ZERO;
                PlotHeightCompat.shiftRelativePoseInPlace(child, rootDelta, childDelta);
            }
        }
        PacketDistributor.sendToPlayer(player, new BuildMirrorPayload(this.token, plot, children));
        ci.cancel();
    }
}
