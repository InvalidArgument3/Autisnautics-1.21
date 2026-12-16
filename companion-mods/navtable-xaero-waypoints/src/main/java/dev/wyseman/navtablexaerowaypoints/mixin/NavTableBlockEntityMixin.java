package dev.wyseman.navtablexaerowaypoints.mixin;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import dev.wyseman.navtablexaerowaypoints.NavTableWaypointAccess;
import dev.wyseman.navtablexaerowaypoints.WaypointNavigationTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NavTableBlockEntity.class, remap = false)
public abstract class NavTableBlockEntityMixin extends SmartBlockEntity implements NavTableWaypointAccess {
    @Unique
    private static final String TAG_KEY = "XaeroWaypointTarget";

    @Unique
    private boolean navtablexaero$hasCustomTarget = false;
    @Unique
    private double navtablexaero$targetX = 0.0;
    @Unique
    private double navtablexaero$targetY = 64.0;
    @Unique
    private double navtablexaero$targetZ = 0.0;
    @Unique
    private String navtablexaero$targetName = "";

    protected NavTableBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean navtablexaero$hasCustomTarget() {
        return this.navtablexaero$hasCustomTarget;
    }

    @Override
    public Vec3 navtablexaero$getCustomTarget() {
        if (!this.navtablexaero$hasCustomTarget) {
            return null;
        }
        return new Vec3(this.navtablexaero$targetX, this.navtablexaero$targetY, this.navtablexaero$targetZ);
    }

    @Override
    public String navtablexaero$getCustomName() {
        return this.navtablexaero$targetName;
    }

    @Override
    public void navtablexaero$setCustomTarget(boolean enabled, double x, double y, double z, String name) {
        this.navtablexaero$hasCustomTarget = enabled;
        this.navtablexaero$targetX = x;
        this.navtablexaero$targetY = y;
        this.navtablexaero$targetZ = z;
        this.navtablexaero$targetName = name == null ? "" : name;
        this.setChanged();
        this.notifyUpdate();
    }

    @Inject(method = "getNavTableItem", at = @At("RETURN"), cancellable = true)
    private void navtablexaero$provideWaypointTarget(CallbackInfoReturnable<NavigationTarget> cir) {
        if (cir.getReturnValue() == null && this.navtablexaero$hasCustomTarget) {
            cir.setReturnValue(WaypointNavigationTarget.INSTANCE);
        }
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void navtablexaero$writeWaypointTarget(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if (this.navtablexaero$hasCustomTarget) {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("X", this.navtablexaero$targetX);
            tag.putDouble("Y", this.navtablexaero$targetY);
            tag.putDouble("Z", this.navtablexaero$targetZ);
            tag.putString("Name", this.navtablexaero$targetName);
            compound.put(TAG_KEY, tag);
        }
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void navtablexaero$readWaypointTarget(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if (compound.contains(TAG_KEY, 10)) {
            CompoundTag tag = compound.getCompound(TAG_KEY);
            this.navtablexaero$hasCustomTarget = true;
            this.navtablexaero$targetX = tag.getDouble("X");
            this.navtablexaero$targetY = tag.getDouble("Y");
            this.navtablexaero$targetZ = tag.getDouble("Z");
            this.navtablexaero$targetName = tag.getString("Name");
        } else {
            this.navtablexaero$hasCustomTarget = false;
            this.navtablexaero$targetName = "";
        }
    }
}
