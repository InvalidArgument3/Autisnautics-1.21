package dev.wyseman.combattoggle.client;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import net.bettercombat.logic.PlayerAttackProperties;
import net.bettercombat.logic.WeaponSwing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Accesses Better Combat's private swing fields merged into {@link Minecraft} by
 * {@code net.bettercombat.mixin.client.MinecraftClientInject} (Better Combat 2.4.0+1.21.1):
 * {@code ongoingSwing}, {@code upswingStack}, {@code isHoldingAttackInput}, {@code isHarvesting},
 * {@code targetsInReach}, {@code comboReset}, and {@code cancelWeaponSwing()}.
 *
 * <p>Uses cached reflection rather than {@code @Shadow} so Mixin never fails validation if another
 * mixin's merged fields are unavailable during target analysis.
 */
final class BetterCombatClientState {
    private static final Logger LOGGER = LoggerFactory.getLogger("autisnautics_combat_toggle");

    private static final Field ONGOING_SWING = findField("ongoingSwing");
    private static final Field UPSWING_STACK = findField("upswingStack");
    private static final Field IS_HOLDING_ATTACK_INPUT = findField("isHoldingAttackInput");
    private static final Field IS_HARVESTING = findField("isHarvesting");
    private static final Field TARGETS_IN_REACH = findField("targetsInReach");
    private static final Field COMBO_RESET = findField("comboReset");
    private static final Field MISS_TIME = findField("missTime");
    private static final Method CANCEL_WEAPON_SWING = findMethod("cancelWeaponSwing");

    private BetterCombatClientState() {}

    private static Field findField(String name) {
        try {
            Field field = Minecraft.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Could not find Better Combat field Minecraft.{}", name, e);
            return null;
        }
    }

    private static Method findMethod(String name) {
        try {
            Method method = Minecraft.class.getDeclaredMethod(name);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Could not find Better Combat method Minecraft.{}()", name, e);
            return null;
        }
    }

    static WeaponSwing getOngoingSwing(Minecraft mc) {
        if (ONGOING_SWING == null) {
            return null;
        }
        try {
            return (WeaponSwing) ONGOING_SWING.get(mc);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    static ItemStack getUpswingStack(Minecraft mc) {
        if (UPSWING_STACK == null) {
            return null;
        }
        try {
            return (ItemStack) UPSWING_STACK.get(mc);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private static boolean getBoolean(Minecraft mc, Field field) {
        if (field == null) {
            return false;
        }
        try {
            return field.getBoolean(mc);
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    private static int getInt(Minecraft mc, Field field) {
        if (field == null) {
            return 0;
        }
        try {
            return field.getInt(mc);
        } catch (IllegalAccessException e) {
            return 0;
        }
    }

    private static List<?> getTargetsInReach(Minecraft mc) {
        if (TARGETS_IN_REACH == null) {
            return null;
        }
        try {
            return (List<?>) TARGETS_IN_REACH.get(mc);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private static void setObject(Minecraft mc, Field field, Object value) {
        if (field == null) {
            return;
        }
        try {
            field.set(mc, value);
        } catch (IllegalAccessException ignored) {
        }
    }

    private static void setBoolean(Minecraft mc, Field field, boolean value) {
        if (field == null) {
            return;
        }
        try {
            field.setBoolean(mc, value);
        } catch (IllegalAccessException ignored) {
        }
    }

    private static void setInt(Minecraft mc, Field field, int value) {
        if (field == null) {
            return;
        }
        try {
            field.setInt(mc, value);
        } catch (IllegalAccessException ignored) {
        }
    }

    /**
     * Clears Better Combat's client swing state when any piece of it is active. Invokes
     * {@code cancelWeaponSwing()} when connected and an attack/upswing is active, guarded against
     * {@link RuntimeException}, then unconditionally resets every field.
     */
    static boolean clearSwingState(Minecraft mc, LocalPlayer player, boolean sendStopPacket) {
        WeaponSwing ongoing = getOngoingSwing(mc);
        ItemStack upswing = getUpswingStack(mc);
        boolean holdingAttack = getBoolean(mc, IS_HOLDING_ATTACK_INPUT);
        boolean harvesting = getBoolean(mc, IS_HARVESTING);
        List<?> targets = getTargetsInReach(mc);
        int comboReset = getInt(mc, COMBO_RESET);
        int missTime = getInt(mc, MISS_TIME);
        int comboCount = player != null ? ((PlayerAttackProperties) player).getComboCount() : 0;

        boolean hasSwing = ongoing != null || upswing != null;
        boolean hasAnyState = hasSwing
            || holdingAttack
            || harvesting
            || (targets != null && !targets.isEmpty())
            || comboReset != 0
            || missTime != 0
            || comboCount != 0;
        if (!hasAnyState) {
            return false;
        }

        if (sendStopPacket && hasSwing && player != null && mc.getConnection() != null && CANCEL_WEAPON_SWING != null) {
            try {
                CANCEL_WEAPON_SWING.invoke(mc);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException re) {
                    LOGGER.debug("cancelWeaponSwing threw during cleanup", re);
                } else {
                    LOGGER.warn("cancelWeaponSwing threw checked exception during cleanup", cause);
                }
            } catch (IllegalAccessException | RuntimeException e) {
                LOGGER.debug("Could not invoke cancelWeaponSwing during cleanup", e);
            }
        }

        setObject(mc, ONGOING_SWING, null);
        setObject(mc, UPSWING_STACK, null);
        setBoolean(mc, IS_HOLDING_ATTACK_INPUT, false);
        setBoolean(mc, IS_HARVESTING, false);
        setObject(mc, TARGETS_IN_REACH, null);
        setInt(mc, COMBO_RESET, 0);
        setInt(mc, MISS_TIME, 0);
        if (player != null) {
            ((PlayerAttackProperties) player).setComboCount(0);
        }
        return true;
    }
}
