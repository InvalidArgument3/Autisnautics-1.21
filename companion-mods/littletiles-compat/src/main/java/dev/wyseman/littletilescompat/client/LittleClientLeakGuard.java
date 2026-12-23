package dev.wyseman.littletilescompat.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class LittleClientLeakGuard {
    public static final Logger LOGGER = LoggerFactory.getLogger("LittleTilesCompat");

    private static volatile boolean ipLookupInit = false;
    private static volatile Method ipGetClientWorldsMethod = null;

    private LittleClientLeakGuard() {}

    public static Set<Level> getActiveClientLevels(Level currentLevel) {
        Set<Level> active = Collections.newSetFromMap(new IdentityHashMap<>());
        if (currentLevel != null) {
            active.add(currentLevel);
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null) {
            active.add(mc.level);
        }
        Method m = resolveIpGetClientWorlds();
        if (m != null) {
            try {
                Object res = m.invoke(null);
                if (res instanceof Collection<?> col) {
                    for (Object o : col) {
                        if (o instanceof Level lvl) {
                            active.add(lvl);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return active;
    }

    public static int freeBufferPool(SectionBufferBuilderPool pool) {
        if (pool == null) {
            return 0;
        }
        int freed = 0;
        // Drain all available native SectionBufferBuilderPacks and close them so LWJGL frees off-heap memory
        for (int guard = 0; guard < 256; guard++) {
            SectionBufferBuilderPack pack = pool.acquire();
            if (pack == null) {
                break;
            }
            try {
                pack.close();
                freed++;
            } catch (Throwable ignored) {
            }
        }
        return freed;
    }

    private static Method resolveIpGetClientWorlds() {
        if (!ipLookupInit) {
            ipLookupInit = true;
            try {
                Class<?> cwl = Class.forName("qouteall.imm_ptl.core.ClientWorldLoader");
                ipGetClientWorldsMethod = cwl.getMethod("getClientWorlds");
            } catch (Throwable ignored) {
                ipGetClientWorldsMethod = null;
            }
        }
        return ipGetClientWorldsMethod;
    }
}
