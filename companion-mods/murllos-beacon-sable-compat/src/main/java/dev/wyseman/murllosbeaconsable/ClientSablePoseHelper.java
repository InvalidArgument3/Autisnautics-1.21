package dev.wyseman.murllosbeaconsable;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;

/**
 * Isolated helper so dedicated servers never classload ClientSubLevel.
 */
final class ClientSablePoseHelper {
    private ClientSablePoseHelper() {
    }

    static Pose3dc getInterpolatedPose(SubLevel subLevel, float partialTick) {
        if (subLevel instanceof ClientSubLevel clientSubLevel) {
            return clientSubLevel.renderPose(partialTick);
        }
        return subLevel.logicalPose();
    }
}
