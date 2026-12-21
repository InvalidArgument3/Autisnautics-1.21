package dev.wyseman.neovitaefix.mixin;

import com.breakinblocks.neovitae.api.ritual.AreaDescriptor;
import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.ritual.Ritual;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * #389/#388: MasterRitualStoneBlockEntity.initializeBlockRanges resets every ritual range to the
 * ritual defaults on the first activation because rangesConfiguredFor starts null. A ritual such as
 * the Torment Nexus that sets its configured server range during activateRitual therefore loses that
 * range before the activation finishes, so the horizontal_range/vertical_range server settings never
 * take effect. Keep the ranges that were just configured when no previous ritual has stamped in yet.
 */
@Mixin(value = MasterRitualStoneBlockEntity.class, remap = false)
public abstract class MasterRitualStoneRangesMixin {
    @Shadow(remap = false)
    private Map<String, AreaDescriptor> blockRanges;

    @Shadow(remap = false)
    private ResourceLocation rangesConfiguredFor;

    @Shadow(remap = false)
    private ResourceLocation currentRitualId;

    @Inject(method = "initializeBlockRanges", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void neovitaefix$initializeBlockRanges(Ritual ritual, Map<String, AreaDescriptor> source, CallbackInfo ci) {
        boolean keepPresets = this.rangesConfiguredFor == null || this.rangesConfiguredFor.equals(this.currentRitualId);
        Map<String, AreaDescriptor> preconfigured = keepPresets && source != null ? new HashMap<>(source) : Map.of();
        this.blockRanges.clear();
        for (String key : ritual.getListOfRanges()) {
            AreaDescriptor descriptor = ritual.getBlockRange(key);
            if (descriptor == null) continue;
            AreaDescriptor preset = preconfigured.get(key);
            this.blockRanges.put(key, preset != null ? preset : descriptor.copy());
        }
        this.rangesConfiguredFor = this.currentRitualId;
        ci.cancel();
    }
}
