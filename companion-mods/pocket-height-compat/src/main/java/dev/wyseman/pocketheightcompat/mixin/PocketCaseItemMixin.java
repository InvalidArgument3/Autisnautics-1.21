package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pym.api.Plots;
import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.wyseman.pocketheightcompat.PlotHeightCompat;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PocketCaseItem.class, remap = false)
public abstract class PocketCaseItemMixin {
    @Unique
    private static final Logger AUTIS$LOG = LogUtils.getLogger();
    @Unique
    private static final ThreadLocal<CompoundTag> AUTIS$ROOT_PLOT = new ThreadLocal<>();
    @Unique
    private static final ThreadLocal<CompoundTag> AUTIS$MEMBER_PLOT = new ThreadLocal<>();

    @Inject(method = "preparePlotTransfer", at = @At("HEAD"), cancellable = true)
    private static void autis$beforePreparePlotTransfer(
        ServerLevel targetLevel,
        @Coerce Object backend,
        CompoundTag fullTag,
        UUID token,
        Player feedbackPlayer,
        CallbackInfoReturnable<Object> cir
    ) {
        CompoundTag plot = fullTag.getCompound("plot");
        if (!PlotHeightCompat.fitsDimension(plot, targetLevel)) {
            AUTIS$LOG.warn(
                "[PocketHeightCompat] Refusing transfer token={}: build exceeds height of {}",
                token,
                targetLevel.dimension().location()
            );
            PocketCaseItem.fail(feedbackPlayer, "pocket.case.too_tall");
            cir.setReturnValue(null);
            return;
        }
        AUTIS$ROOT_PLOT.set(plot);
    }

    @Inject(method = "preparePlotTransfer", at = @At("RETURN"))
    private static void autis$afterPreparePlotTransfer(
        ServerLevel targetLevel,
        @Coerce Object backend,
        CompoundTag fullTag,
        UUID token,
        Player feedbackPlayer,
        CallbackInfoReturnable<Object> cir
    ) {
        AUTIS$ROOT_PLOT.remove();
    }

    @Redirect(
        method = "preparePlotTransfer",
        at = @At(
            value = "INVOKE",
            target = "Lcom/misterblusky9/pym/api/Plots;delta(Lnet/minecraft/server/level/ServerLevel;IILnet/minecraft/server/level/ServerLevel;II)Lnet/minecraft/core/Vec3i;"
        )
    )
    private static Vec3i autis$rootDeltaWithHeight(
        ServerLevel from,
        int fromX,
        int fromZ,
        ServerLevel to,
        int toX,
        int toZ
    ) {
        Vec3i base = Plots.delta(from, fromX, fromZ, to, toX, toZ);
        int dy = PlotHeightCompat.computeBlockShiftY(AUTIS$ROOT_PLOT.get(), from, to);
        return dy == 0 ? base : new Vec3i(base.getX(), base.getY() + dy, base.getZ());
    }

    @Inject(method = "planMembers", at = @At("HEAD"), cancellable = true)
    private static void autis$beforePlanMembers(
        ServerLevel serverLevel,
        ServerSubLevelContainer container,
        ServerLevel sourceLevel,
        CompoundTag fullTag,
        UUID storedRoot,
        int rootPlotX,
        int rootPlotZ,
        Vec3i rootDelta,
        UUID token,
        CallbackInfoReturnable<List<?>> cir
    ) {
        ListTag entries = fullTag.getList("pocket_welded", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag memberPlot = entries.getCompound(i).getCompound("payload").getCompound("plot");
            if (!PlotHeightCompat.fitsDimension(memberPlot, serverLevel)) {
                AUTIS$LOG.warn(
                    "[PocketHeightCompat] Refusing welded transfer token={}: member {} exceeds height of {}",
                    token,
                    i,
                    serverLevel.dimension().location()
                );
                cir.setReturnValue(null);
                return;
            }
        }
        AUTIS$MEMBER_PLOT.remove();
    }

    @Redirect(
        method = "planMembers",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/nbt/CompoundTag;getCompound(Ljava/lang/String;)Lnet/minecraft/nbt/CompoundTag;"
        )
    )
    private static CompoundTag autis$captureMemberPlot(CompoundTag tag, String key) {
        CompoundTag value = tag.getCompound(key);
        if ("plot".equals(key)) {
            AUTIS$MEMBER_PLOT.set(value);
        }
        return value;
    }

    @Redirect(
        method = "planMembers",
        at = @At(
            value = "INVOKE",
            target = "Lcom/misterblusky9/pym/api/Plots;delta(Lnet/minecraft/server/level/ServerLevel;IILnet/minecraft/server/level/ServerLevel;II)Lnet/minecraft/core/Vec3i;"
        )
    )
    private static Vec3i autis$memberDeltaWithHeight(
        ServerLevel from,
        int fromX,
        int fromZ,
        ServerLevel to,
        int toX,
        int toZ
    ) {
        Vec3i base = Plots.delta(from, fromX, fromZ, to, toX, toZ);
        CompoundTag memberPlot = AUTIS$MEMBER_PLOT.get();
        AUTIS$MEMBER_PLOT.remove();
        int dy = PlotHeightCompat.computeBlockShiftY(memberPlot, from, to);
        return dy == 0 ? base : new Vec3i(base.getX(), base.getY() + dy, base.getZ());
    }

    @Inject(method = "planMembers", at = @At("RETURN"))
    private static void autis$afterPlanMembers(
        ServerLevel serverLevel,
        ServerSubLevelContainer container,
        ServerLevel sourceLevel,
        CompoundTag fullTag,
        UUID storedRoot,
        int rootPlotX,
        int rootPlotZ,
        Vec3i rootDelta,
        UUID token,
        CallbackInfoReturnable<List<?>> cir
    ) {
        AUTIS$MEMBER_PLOT.remove();
    }
}
