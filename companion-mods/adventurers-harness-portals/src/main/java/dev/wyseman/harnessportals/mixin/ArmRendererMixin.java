package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.arms.ArmLayout;
import com.kompot.adventurersharness.client.ArmRenderer;
import com.kompot.adventurersharness.client.ClientArms;
import com.kompot.adventurersharness.harness.WornHarness;
import dev.wyseman.harnessportals.CopperHarnessItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.reflect.Field;

/**
 * Remaps the Copper Harness's 2 arms (indices 0, 1) to use the UPPER two harness
 * mounts (indices 2, 3) instead of the lower two mounts (indices 0, 1).
 */
@Mixin(value = ArmRenderer.class, remap = false)
public abstract class ArmRendererMixin {
    @Unique
    private static final double[][] COPPER_MOUNTS = new double[][] {
            ArmLayout.MOUNTS[2],
            ArmLayout.MOUNTS[3]
    };

    @Unique
    private static final double[][] COPPER_READY = new double[][] {
            ArmLayout.READY[2],
            ArmLayout.READY[3]
    };

    @Unique
    private static final Field EXIT_UP_FIELD;

    static {
        Field f = null;
        try {
            Class<?> bodyClass = Class.forName("com.kompot.adventurersharness.client.ArmRenderer$Body");
            f = bodyClass.getDeclaredField("exitUp");
            f.setAccessible(true);
        } catch (Throwable ignored) {
        }
        EXIT_UP_FIELD = f;
    }

    @Unique
    private static boolean harnessPortals$isCopper(Player player) {
        return player != null && WornHarness.find(player).getItem() instanceof CopperHarnessItem;
    }

    @Redirect(
            method = "draw",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/kompot/adventurersharness/client/ArmRenderer;MOUNTS:[[D",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private static double[][] harnessPortals$upperMountsForCopper(
            @Coerce Object mesh,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            @Coerce Object frame,
            boolean firstPerson,
            long gameTime,
            float partialTick,
            float dt
    ) {
        return harnessPortals$isCopper(player) ? COPPER_MOUNTS : ArmLayout.MOUNTS;
    }

    @Redirect(
            method = "draw",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/kompot/adventurersharness/client/ArmRenderer;READY:[[D",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private static double[][] harnessPortals$upperReadyForCopper(
            @Coerce Object mesh,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            @Coerce Object frame,
            boolean firstPerson,
            long gameTime,
            float partialTick,
            float dt
    ) {
        return harnessPortals$isCopper(player) ? COPPER_READY : ArmLayout.READY;
    }

    @Redirect(
            method = "draw",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/kompot/adventurersharness/client/ArmRenderer$Body;exitUp:Z",
                    opcode = Opcodes.PUTSTATIC
            )
    )
    private static void harnessPortals$upperExitUpForCopper(
            boolean value,
            @Coerce Object mesh,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            @Coerce Object frame,
            boolean firstPerson,
            long gameTime,
            float partialTick,
            float dt
    ) {
        boolean mapped = harnessPortals$isCopper(player) || value;
        if (EXIT_UP_FIELD != null) {
            try {
                EXIT_UP_FIELD.setBoolean(null, mapped);
            } catch (IllegalAccessException ignored) {
            }
        }
    }

    @Redirect(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/kompot/adventurersharness/arms/ArmLayout;mountDirection(IZ)[D"
            )
    )
    private static double[] harnessPortals$upperMountDirectionForCopper(
            int armIndex,
            boolean wings,
            @Coerce Object mesh,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            @Coerce Object frame,
            boolean firstPerson,
            long gameTime,
            float partialTick,
            float dt
    ) {
        int mapped = harnessPortals$isCopper(player) ? armIndex + 2 : armIndex;
        return ArmLayout.mountDirection(mapped, wings);
    }
}
