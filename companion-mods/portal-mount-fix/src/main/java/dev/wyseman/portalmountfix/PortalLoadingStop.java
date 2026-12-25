package dev.wyseman.portalmountfix;

import net.minecraft.world.phys.Vec3;

/** The portion of this move blocked by IP while the destination chunk loads. */
public interface PortalLoadingStop {
    void portalmountfix$recordStop(Vec3 attempted, Vec3 allowed);
}
