package dev.wyseman.navtablexaerowaypoints;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * NavigationTarget backed by a Xaero waypoint or manual X/Y/Z coordinate stored
 * directly on a NavTableBlockEntity. Inherits all default NavigationTarget
 * redstone, deadzone, and modulating-range behavior so it behaves identically to
 * standard Create Aeronautics Navigation Table targets.
 */
public final class WaypointNavigationTarget implements NavigationTarget {
    public static final WaypointNavigationTarget INSTANCE = new WaypointNavigationTarget();

    private WaypointNavigationTarget() {}

    @Override
    public Vec3 getTarget(NavTableBlockEntity navTable, ItemStack stack) {
        if (navTable instanceof NavTableWaypointAccess access && access.navtablexaero$hasCustomTarget()) {
            Vec3 target = access.navtablexaero$getCustomTarget();
            if (target != null) {
                return target;
            }
        }
        return null;
    }
}
