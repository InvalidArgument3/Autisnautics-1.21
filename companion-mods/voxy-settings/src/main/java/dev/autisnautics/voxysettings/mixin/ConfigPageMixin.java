package dev.autisnautics.voxysettings.mixin;

import dev.autisnautics.voxysettings.Settings;
import dev.autisnautics.voxysettings.Lifecycle;
import dev.autisnautics.voxysettings.GeometryStatus;
import java.io.UncheckedIOException;
import java.io.IOException;
import net.caffeinemc.mods.sodium.api.config.structure.*;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "me.cortex.voxy.client.config.VoxyConfigScreenPages", remap = false)
public abstract class ConfigPageMixin {
    @Unique private ConfigBuilder voxySettings$builder;
    @Unique private boolean voxySettings$added;
    @Inject(method = "registerConfigLate", at = @At("HEAD"), remap = false)
    private void voxySettings$start(ConfigBuilder builder, CallbackInfo ci) {
        voxySettings$builder = builder;
        voxySettings$added = false;
    }
    @Redirect(method = "registerConfigLate", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/api/config/structure/OptionPageBuilder;addOptionGroup(Lnet/caffeinemc/mods/sodium/api/config/structure/OptionGroupBuilder;)Lnet/caffeinemc/mods/sodium/api/config/structure/OptionPageBuilder;"), remap = false)
    private OptionPageBuilder voxySettings$add(OptionPageBuilder page, OptionGroupBuilder original) {
        page.addOptionGroup(original);
        if (voxySettings$added) return page;
        voxySettings$added = true;
        ConfigBuilder b = voxySettings$builder;
        var budget = b.createIntegerOption(ResourceLocation.fromNamespaceAndPath("voxy_settings", "geometry_budget"))
            .setName(Component.literal("Geometry VRAM Budget"))
            .setTooltip(i -> Component.literal("Capacity for Voxy geometry, not total VRAM use. Larger budgets can improve distant detail but increase memory pressure. Applies to the next Voxy session (restart Minecraft, or toggle Voxy off and on); a geometry buffer already in use is never freed." + GeometryStatus.describe()))
            .setDefaultValue(0).setRange(0, 6, 1)
            .setValueFormatter(i -> Component.literal(i == 0 ? "Auto" : Settings.BUDGETS[i] + " MiB"))
            .setBinding(i -> { Settings.get().geometryMiB = Settings.BUDGETS[i]; Lifecycle.clearReturnedResources(); }, () -> {
                int value = Settings.get().geometryMiB;
                for (int i = 0; i < Settings.BUDGETS.length; i++) if (Settings.BUDGETS[i] == value) return i;
                return 0;
            }).setStorageHandler(ConfigPageMixin::voxySettings$save);
        var portal = b.createBooleanOption(ResourceLocation.fromNamespaceAndPath("voxy_settings", "cross_dimensional_portals"))
            .setName(Component.literal("Cross-dimensional portal LODs"))
            .setTooltip(Component.literal("Render distant terrain through portals to other dimensions. Regular distant terrain stays enabled."))
            .setDefaultValue(false).setBinding(v -> { Settings.get().crossDimensionalPortals = v; if (!v) { Lifecycle.shutdownSecondaries(); Lifecycle.clearReturnedResources(); } }, () -> Settings.get().crossDimensionalPortals)
            .setStorageHandler(ConfigPageMixin::voxySettings$save);
        return page.addOptionGroup(b.createOptionGroup().addOption(budget).addOption(portal));
    }
    @Unique private static void voxySettings$save() {
        try { Settings.get().save(); } catch (IOException e) { throw new UncheckedIOException(e); }
    }
}
