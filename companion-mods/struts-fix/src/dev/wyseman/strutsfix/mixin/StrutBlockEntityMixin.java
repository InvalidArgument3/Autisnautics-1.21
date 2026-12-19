package dev.wyseman.strutsfix.mixin;

import com.cake.struts.content.block.StrutBlockEntity;
import com.cake.struts.content.connection.GirderConnectionNode;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes StrutBlockEntity.tick() in struts 1.3.1 to match upstream
 * cakeGit/StrutYourStuff PR #8 (issue #9; Autisnautics #331, #333, #334):
 *
 * 1. Snapshot this.connections with List.copyOf before iterating so
 *    removeConnection(other) cannot throw ConcurrentModificationException.
 * 2. Use continue instead of early return when a valid peer connection is
 *    found so remaining stale connections are checked and removeIfEmpty()
 *    still runs.
 */
@Mixin(value = StrutBlockEntity.class, remap = false)
public abstract class StrutBlockEntityMixin extends BlockEntity {
    @Shadow
    @Final
    private Set<GirderConnectionNode> connections;

    @Shadow
    protected boolean checkNextTick;

    @Shadow
    public abstract void removeConnection(BlockPos pos);

    @Shadow
    private void removeIfEmpty() {
        throw new AssertionError();
    }

    protected StrutBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true)
    private void strutsfix$tick(CallbackInfo ci) {
        ci.cancel();
        if (this.level == null) {
            return;
        }
        if (this.checkNextTick && !this.level.isClientSide) {
            this.checkNextTick = false;
            final BlockPos selfPos = this.getBlockPos();
            for (final GirderConnectionNode conn : List.copyOf(this.connections)) {
                final BlockPos other = conn.absoluteFrom(selfPos);
                if (!this.level.isLoaded(other)) {
                    continue;
                }
                if (this.level.getBlockEntity(other) instanceof final StrutBlockEntity otherBE
                    && strutsfix$hasConnectionTo(otherBE, other, selfPos)) {
                    continue;
                }
                this.removeConnection(other);
            }
            this.removeIfEmpty();
        }
    }

    @Unique
    private static boolean strutsfix$hasConnectionTo(StrutBlockEntity otherBE, BlockPos otherPos, BlockPos selfPos) {
        for (final GirderConnectionNode c : otherBE.getConnectionsCopy()) {
            if (c.absoluteFrom(otherPos).equals(selfPos)) {
                return true;
            }
        }
        return false;
    }
}
