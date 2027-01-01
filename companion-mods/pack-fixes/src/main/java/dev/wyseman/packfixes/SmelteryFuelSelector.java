package dev.wyseman.packfixes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Multi-tank fuel selection helper for Modern Foundry's Smeltery and Foundry.
 * MultitankFuelModule.findFuel(false) returns the first non-empty tank (often lava at 1000C)
 * and never checks hotter tanks (such as blazing blood at 1500C) when items require more heat.
 */
public final class SmelteryFuelSelector {
    private static volatile boolean initFailed;
    private static Method findFuelMethod;
    private static Method getTankHandlersMethod;
    private static Method tryLiquidFuelMethod;
    private static Method tryFuelPositionMethod;
    private static Method canHeatMethod;
    private static Method canAlloyMethod;
    private static Method setAlloyTempMethod;
    private static Field meltingInvField;
    private static Field alloyTankField;
    private static Field alloyingModuleField;
    private static Field lastPosField;
    private static Field fluidHandlerField;

    private SmelteryFuelSelector() {}

    public static int selectIfTooCold(Object controller, Object fuelModule, boolean consume) {
        try {
            ensureFuelMethods(fuelModule.getClass());
            int temp = (int) findFuelMethod.invoke(fuelModule, consume);
            if (consume || temp <= 0 || initFailed) {
                return temp;
            }
            Object meltingInv = getField(controller, meltingInvField != null ? meltingInvField
                    : (meltingInvField = findField(controller.getClass(), "meltingInventory")));
            if (meltingInv == null) return temp;
            if (canHeatMethod == null) {
                canHeatMethod = meltingInv.getClass().getMethod("canHeat", int.class);
            }
            if ((boolean) canHeatMethod.invoke(meltingInv, temp)) {
                return temp;
            }

            Object alloyTank = findFieldValue(controller, true);
            Object alloyingModule = findFieldValue(controller, false);
            if (canAlloyAt(alloyTank, alloyingModule, temp)) {
                return temp;
            }

            @SuppressWarnings("unchecked")
            Map<BlockPos, ?> handlers = (Map<BlockPos, ?>) getTankHandlersMethod.invoke(fuelModule);
            if (handlers == null || handlers.size() <= 1) {
                return temp;
            }

            BlockPos bestPos = null;
            int bestTemp = Integer.MAX_VALUE;
            for (Map.Entry<BlockPos, ?> entry : handlers.entrySet()) {
                Object opt = entry.getValue();
                if (opt == null || !isLazyPresent(opt)) continue;
                Object handlerObj = unwrapLazy(opt);
                if (!(handlerObj instanceof IFluidHandler handler)) continue;
                int candTemp = (int) tryLiquidFuelMethod.invoke(fuelModule, handler, false);
                if (candTemp <= 0 || candTemp >= bestTemp) continue;
                boolean usable = (boolean) canHeatMethod.invoke(meltingInv, candTemp)
                        || canAlloyAt(alloyTank, alloyingModule, candTemp);
                if (usable) {
                    bestTemp = candTemp;
                    bestPos = entry.getKey();
                }
            }

            if (bestPos != null) {
                return (int) tryFuelPositionMethod.invoke(fuelModule, bestPos, false);
            }
            // Restore alloy tank temperature evaluated during fallback scan.
            canAlloyAt(alloyTank, alloyingModule, temp);
            return temp;
        } catch (Throwable t) {
            if (!initFailed) {
                initFailed = true;
            }
            return 0;
        }
    }

    private static boolean canAlloyAt(Object alloyTank, Object alloyingModule, int temp) throws Exception {
        if (alloyTank == null || alloyingModule == null) return false;
        if (setAlloyTempMethod == null) {
            setAlloyTempMethod = alloyTank.getClass().getMethod("setTemperature", int.class);
        }
        if (canAlloyMethod == null) {
            canAlloyMethod = alloyingModule.getClass().getMethod("canAlloy");
        }
        setAlloyTempMethod.invoke(alloyTank, temp);
        return (boolean) canAlloyMethod.invoke(alloyingModule);
    }

    private static void ensureFuelMethods(Class<?> fuelClass) throws Exception {
        if (findFuelMethod != null) return;
        findFuelMethod = fuelClass.getMethod("findFuel", boolean.class);
        getTankHandlersMethod = fuelClass.getDeclaredMethod("getTankHandlers");
        getTankHandlersMethod.setAccessible(true);
        tryFuelPositionMethod = fuelClass.getDeclaredMethod("tryFuelPosition", BlockPos.class, boolean.class);
        tryFuelPositionMethod.setAccessible(true);
        tryLiquidFuelMethod = fuelClass.getSuperclass().getDeclaredMethod("tryLiquidFuel", IFluidHandler.class, boolean.class);
        tryLiquidFuelMethod.setAccessible(true);
        lastPosField = fuelClass.getDeclaredField("lastPos");
        lastPosField.setAccessible(true);
        fluidHandlerField = fuelClass.getSuperclass().getDeclaredField("fluidHandler");
        fluidHandlerField.setAccessible(true);
    }

    private static boolean isLazyPresent(Object lazyOpt) throws Exception {
        return (boolean) lazyOpt.getClass().getMethod("isPresent").invoke(lazyOpt);
    }

    private static Object unwrapLazy(Object lazyOpt) throws Exception {
        return lazyOpt.getClass().getMethod("orElse", Object.class).invoke(lazyOpt, new Object[]{null});
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        return null;
    }

    private static Object getField(Object owner, Field field) throws IllegalAccessException {
        return field == null ? null : field.get(owner);
    }

    private static Object findFieldValue(Object owner, boolean isTank) throws IllegalAccessException {
        if (isTank) {
            if (alloyTankField == null) alloyTankField = findField(owner.getClass(), "alloyTank");
            return getField(owner, alloyTankField);
        }
        if (alloyingModuleField == null) alloyingModuleField = findField(owner.getClass(), "alloyingModule");
        return getField(owner, alloyingModuleField);
    }
}
