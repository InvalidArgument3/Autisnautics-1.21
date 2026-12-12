package dev.autisnautics.voxysettings.mixin;

import java.util.LinkedHashMap;
import me.cortex.voxy.client.core.IGetVoxyRenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "me.cortex.voxy.client.compat.CrossDimPortalManager", remap = false)
public interface PortalManagerAccessor {
    @Accessor(value = "secondaries", remap = false)
    static LinkedHashMap<IGetVoxyRenderSystem, Long> voxySettings$secondaries() { throw new AssertionError(); }
    @Accessor(value = "pendingSecondary", remap = false)
    static void voxySettings$setPending(IGetVoxyRenderSystem owner) { throw new AssertionError(); }
}
