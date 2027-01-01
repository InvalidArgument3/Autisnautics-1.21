package dev.wyseman.packfixes.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes Create Diesel Generators BulkFermenterBlockEntity stalling after chunk/world/ship reload (#413).
 *
 * After NBT load, BulkFermenterBlockEntity sets updateCapability=true while itemHandler remains null
 * until Capabilities.ItemHandler is queried. In tick(), recipe matching runs before the updateCapability
 * block, so BulkFermentingRecipe.apply() sees itemHandler == null, returns false, and resets
 * processingTime to -1 with currentRecipe == null, leaving the fermenter stuck until broken and replaced.
 */
@Pseudo
@Mixin(targets = "com.jesz.createdieselgenerators.content.bulk_fermenter.BulkFermenterBlockEntity", remap = false)
abstract class BulkFermenterReloadMixin {
    @Shadow
    protected boolean updateCapability;

    @Shadow
    public int processingTime;

    @Shadow
    public abstract boolean isController();

    @Shadow
    private void refreshCapability() {
    }

    @Shadow
    private void initCapability() {
    }

    @Shadow
    public abstract void updateHeat();

    @Inject(method = "refreshCapability", at = @At("TAIL"))
    private void packfixes$initItemCapabilityOnRefresh(CallbackInfo ci) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (level != null) {
            this.initCapability();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void packfixes$refreshBeforeTick(CallbackInfo ci) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (level == null || !this.updateCapability) {
            return;
        }
        this.updateCapability = false;
        this.refreshCapability();
        if (!level.isClientSide && this.isController() && this.processingTime == -1) {
            this.updateHeat();
        }
    }
}
