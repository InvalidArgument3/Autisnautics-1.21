package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.arms.ArmLayout;
import com.kompot.adventurersharness.client.ArmRenderer;
import com.kompot.adventurersharness.client.ClientArms;
import com.kompot.adventurersharness.harness.WornHarness;
import dev.wyseman.harnessportals.CopperHarnessItem;
import dev.wyseman.harnessportals.GreatwoodHarnessItem;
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
 * Remaps:
 * - CopperHarnessItem's 2 arms (0, 1) to upper mounts (2, 3)
 * - GreatwoodHarnessItem's 3 arms (0, 1, 2) to the symmetrical upper triad (2, 3, 4: upper-left, upper-right, top-center)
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
    private static final double[][] GREATWOOD_MOUNTS = new double[][] {
            ArmLayout.MOUNTS[2],
            ArmLayout.MOUNTS[3],
            ArmLayout.MOUNTS[4]
    };

    @Unique
    private static final double[][] GREATWOOD_READY = new double[][] {
            ArmLayout.READY[2],
            ArmLayout.READY[3],
            ArmLayout.READY[4]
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

    @Unique
    private static boolean harnessPortals$isGreatwood(Player player) {
        return player != null && WornHarness.find(player).getItem() instanceof GreatwoodHarnessItem;
    }

    /**
     * Upstream MOUNTS/READY are metre offsets from the neck anchor for a
     * 1.8 m player. Scale them by the wearer's render scale so arms mount
     * on the torso of small (or large) players instead of floating (#158).
     */
    @Unique
    private static double[][] harnessPortals$scaled(double[][] base, Player player, float partialTick) {
        if (player == null) {
            return base;
        }
        float scale = player.getScale();
        if (scale == 1.0F) {
            return base;
        }
        double[][] scaled = new double[base.length][];
        for (int i = 0; i < base.length; i++) {
            scaled[i] = new double[base[i].length];
            for (int j = 0; j < base[i].length; j++) {
                scaled[i][j] = base[i][j] * scale;
            }
        }
        return scaled;
    }

    @Redirect(
            method = "draw",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/kompot/adventurersharness/client/ArmRenderer;MOUNTS:[[D",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private static double[][] harnessPortals$upperMountsForStarter(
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
        if (harnessPortals$isCopper(player)) {
            return harnessPortals$scaled(COPPER_MOUNTS, player, partialTick);
        }
        if (harnessPortals$isGreatwood(player)) {
            return harnessPortals$scaled(GREATWOOD_MOUNTS, player, partialTick);
        }
        return harnessPortals$scaled(ArmLayout.MOUNTS, player, partialTick);
    }

    @Redirect(
            method = "draw",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/kompot/adventurersharness/client/ArmRenderer;READY:[[D",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private static double[][] harnessPortals$upperReadyForStarter(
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
        if (harnessPortals$isCopper(player)) {
            return harnessPortals$scaled(COPPER_READY, player, partialTick);
        }
        if (harnessPortals$isGreatwood(player)) {
            return harnessPortals$scaled(GREATWOOD_READY, player, partialTick);
        }
        return harnessPortals$scaled(ArmLayout.READY, player, partialTick);
    }

    @Redirect(
            method = "draw",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/kompot/adventurersharness/client/ArmRenderer$Body;exitUp:Z",
                    opcode = Opcodes.PUTSTATIC
            )
    )
    private static void harnessPortals$upperExitUpForStarter(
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
        boolean mapped = harnessPortals$isCopper(player) || harnessPortals$isGreatwood(player) || value;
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
    private static double[] harnessPortals$upperMountDirectionForStarter(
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
        int mapped = (harnessPortals$isCopper(player) || harnessPortals$isGreatwood(player)) ? armIndex + 2 : armIndex;
        return ArmLayout.mountDirection(mapped, wings);
    }
}
