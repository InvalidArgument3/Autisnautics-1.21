package dev.autisnautics.voxysettings;
import dev.autisnautics.voxysettings.mixin.GeometryDataAccessor;
import dev.autisnautics.voxysettings.mixin.RenderSystemAccessor;
import me.cortex.voxy.client.core.IGetVoxyRenderSystem;
import me.cortex.voxy.client.core.rendering.section.geometry.BasicSectionGeometryData;
import net.minecraft.client.Minecraft;

public final class GeometryStatus {
    private GeometryStatus() {}
    public static String describe() {
        var levelRenderer = Minecraft.getInstance().levelRenderer;
        if (!(levelRenderer instanceof IGetVoxyRenderSystem owner) || owner.voxy$getRenderSystem() == null)
            return " No active primary geometry buffer.";
        var access = (RenderSystemAccessor) owner.voxy$getRenderSystem();
        var nodes = access.voxySettings$nodes();
        var geometry = access.voxySettings$geometry();
        long used = nodes.getUsedGeometryCapacity(), capacity = nodes.getGeometryCapacity();
        String suffix = "";
        if (geometry instanceof BasicSectionGeometryData basic) {
            if (basic.getGeometryBuffer().isSparse()) {
                long committed = ((GeometryDataAccessor) basic).voxySettings$committed();
                suffix = "; capacity is sparse reserved space, " + mib(committed) + " MiB committed";
            } else suffix = "; capacity is non-sparse allocated space";
        }
        return " Primary: " + mib(used) + " MiB used / " + mib(capacity) + " MiB capacity" + suffix + ".";
    }
    private static long mib(long bytes) { return bytes / (1024L * 1024L); }
}
