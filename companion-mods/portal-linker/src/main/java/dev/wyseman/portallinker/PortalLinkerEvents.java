package dev.wyseman.portallinker;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;

public final class PortalLinkerEvents {
    private PortalLinkerEvents() {}

    // A moving face can be saved in a different chunk from its frame. If that chunk was
    // unloaded at teardown, refuse the stale entity without touching a replacement frame.
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof GeneralBreakablePortal portal)) return;
        var data = portal.getPersistentData();
        var link = Links.get(level.getServer()).linkFor(portal);
        if (link == null) {
            if (data.hasUUID(Links.ENTITY_LINK)) event.setCanceled(true);
        } else if (!link.owns(portal)) {
            event.setCanceled(true);
        } else {
            data.putUUID(Links.ENTITY_LINK, link.id);
        }
    }

    public static void onNeighbor(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        Links.get(level.getServer()).onBlockChanged(level, pos);
    }

    public static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        Links.get(event.getServer()).sweep(event.getServer());
    }
}
