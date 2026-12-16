package dev.wyseman.navtablexaerowaypoints.client;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class NavTableClientHooks {
    private NavTableClientHooks() {}

    public static void openWaypointScreen(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        BlockEntity be = mc.level.getBlockEntity(pos);
        if (be instanceof NavTableBlockEntity navTable) {
            mc.setScreen(new NavTableWaypointScreen(pos, navTable));
        }
    }
}
