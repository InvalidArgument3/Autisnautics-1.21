package com.mna.api.capabilities;

import top.theillusivec4.curios.api.type.capability.ICurio;

/**
 * 1.20.1 items returned an {@code ICapabilityProvider} from {@code initCapabilities}; NeoForge 1.21.1
 * registers item capabilities centrally, so this is just the identity now (see {@code CapabilitiesInit}).
 */
public final class CurioItemCapability {

    private CurioItemCapability() {}

    public static ICurio createProvider(ICurio curio) {
        return curio;
    }
}
