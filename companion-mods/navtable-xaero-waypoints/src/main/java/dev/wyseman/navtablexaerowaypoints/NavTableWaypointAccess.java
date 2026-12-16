package dev.wyseman.navtablexaerowaypoints;

import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public interface NavTableWaypointAccess {
    boolean navtablexaero$hasCustomTarget();

    @Nullable
    Vec3 navtablexaero$getCustomTarget();

    String navtablexaero$getCustomName();

    void navtablexaero$setCustomTarget(boolean enabled, double x, double y, double z, String name);
}
