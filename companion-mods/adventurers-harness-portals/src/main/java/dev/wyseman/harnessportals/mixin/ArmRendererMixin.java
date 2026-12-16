package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.arms.ArmLayout;
import com.kompot.adventurersharness.client.ArmRenderer;
import com.kompot.adventurersharness.client.ClientArms;
import com.kompot.adventurersharness.client.HarnessRenderHooks;
import com.kompot.adventurersharness.harness.WornHarness;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.wyseman.harnessportals.BlazeArms;
import dev.wyseman.harnessportals.CopperHarnessItem;
import dev.wyseman.harnessportals.GreatwoodHarnessItem;
import dev.wyseman.harnessportals.PsidustHarnessItem;
import dev.wyseman.harnessportals.client.ArmScaleState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * - Remaps starter harness arm mounts:
 *   - CopperHarnessItem's 2 arms (0, 1) to upper mounts (2, 3)
 *   - GreatwoodHarnessItem & PsidustHarnessItem's 3 arms (0, 1, 2) to the symmetrical upper triad (2, 3, 4)
 * - Uniformly scales all rendered mechanical arm geometry (joints, sleeves/segments,
 *   heads/claws, IK base lengths, hook cable, and held weapons) by wearer entity scale
 *   while ArmFrameScaleMixin maps canonical 1.0x body-local coordinates to scaled world space.
 * - Preserves custom arm textures while arms retract on unequip (#195).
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
    private static final Map<UUID, ResourceLocation> LAST_ARM_TEXTURE = new ConcurrentHashMap<>();

    @Unique
    private static final Field EXIT_UP_FIELD;

    @Unique
    private static final java.lang.reflect.Method ARM_TEXTURE_METHOD;

    @Unique
    private static final java.lang.reflect.Method ARM_FOLDS_POSE_METHOD;

    @Unique
    private static final java.lang.reflect.Constructor<?> ARM_FOLDS_POSE_CTOR;

    static {
        Field f = null;
        java.lang.reflect.Method m = null;
        java.lang.reflect.Method pose = null;
        java.lang.reflect.Constructor<?> poseCtor = null;
        try {
            Class<?> bodyClass = Class.forName("com.kompot.adventurersharness.client.ArmRenderer$Body");
            f = bodyClass.getDeclaredField("exitUp");
            f.setAccessible(true);
        } catch (Throwable ignored) {
        }
        try {
            m = HarnessRenderHooks.class.getDeclaredMethod("armTexture", ItemStack.class);
            m.setAccessible(true);
        } catch (Throwable ignored) {
        }
        try {
            Class<?> foldsClass = Class.forName("com.kompot.adventurersharness.client.ArmFolds");
            pose = foldsClass.getDeclaredMethod("pose", int.class, double[].class, boolean.class, int.class);
            pose.setAccessible(true);
        } catch (Throwable ignored) {
        }
        try {
            poseCtor = Class.forName("com.kompot.adventurersharness.client.ArmFolds$Pose")
                    .getDeclaredConstructor(Vec3.class, Vec3.class, Vec3.class, Vec3.class, Vec3.class);
            poseCtor.setAccessible(true);
        } catch (Throwable ignored) {
        }
        EXIT_UP_FIELD = f;
        ARM_TEXTURE_METHOD = m;
        ARM_FOLDS_POSE_METHOD = pose;
        ARM_FOLDS_POSE_CTOR = poseCtor;
    }

    @Unique
    private static boolean harnessPortals$isCopper(Player player) {
        return player != null && WornHarness.find(player).getItem() instanceof CopperHarnessItem;
    }

    @Unique
    private static boolean harnessPortals$isGreatwood(Player player) {
        if (player == null) {
            return false;
        }
        var item = WornHarness.find(player).getItem();
        return item instanceof GreatwoodHarnessItem || item instanceof PsidustHarnessItem;
    }

    @Inject(method = "drawWearer", at = @At("HEAD"), remap = false)
    private static void harnessPortals$beginWearerScale(
            @Coerce Object event,
            @Coerce Object mc,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            long nanos,
            @Coerce Object into,
            CallbackInfoReturnable<Object> cir
    ) {
        ArmScaleState.beginWearer(player);
    }

    @Inject(method = "drawWearer", at = @At("RETURN"), remap = false)
    private static void harnessPortals$endWearerScale(
            @Coerce Object event,
            @Coerce Object mc,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            long nanos,
            @Coerce Object into,
            CallbackInfoReturnable<Object> cir
    ) {
        ArmScaleState.endWearer();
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
            return COPPER_MOUNTS;
        }
        if (harnessPortals$isGreatwood(player)) {
            return GREATWOOD_MOUNTS;
        }
        return ArmLayout.MOUNTS;
    }

    // Copper/Greatwood wearer arms 0,1 sit on the original UPPER mounts (2,3), but draw()
    // computes `upper` from the wearer index (i==2||i==3), so their stowed fold used the
    // lower-arm branch and diverged from the original upper fold (and clipped the
    // Greatwood phial box). Force upper=true for those starter harnesses, matching the
    // existing exitUp forcing below. ArmFolds is package-private; @Coerce carries the Pose.
    @Redirect(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/kompot/adventurersharness/client/ArmFolds;pose(I[DZI)Lcom/kompot/adventurersharness/client/ArmFolds$Pose;",
                    ordinal = 0
            ),
            require = 0
    )
    private static @Coerce Object harnessPortals$upperFoldForStarter(
            int index,
            double[] mount,
            boolean upper,
            int row,
            @Coerce Object mesh,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            @Coerce Object frame,
            boolean firstPerson,
            long gameTime,
            float partialTick,
            float dt
    ) throws Exception {
        boolean forced = upper || harnessPortals$isCopper(player) || harnessPortals$isGreatwood(player);
        if (ARM_FOLDS_POSE_METHOD == null) {
            // Never-should-happen fallback (reflection lookup failed at class init).
            // Returning null would crash draw(); instead replicate the base WINGS fold
            // (ArmFolds default style) so the fold is unchanged in this path.
            if (ARM_FOLDS_POSE_CTOR != null) {
                return harnessPortals$wingsFoldFallback(mount, forced, row);
            }
            throw new IllegalStateException("ArmFolds.pose unavailable and Pose constructor missing");
        }
        return ARM_FOLDS_POSE_METHOD.invoke(null, index, mount, forced, row);
    }

    @Unique
    private static Vec3 harnessPortals$foldStep(Vec3 from, double dx, double dy, double len, double z) {
        double dz = z - from.z;
        double planar = Math.sqrt(Math.max(0.0, len * len - dz * dz));
        double l = Math.sqrt(dx * dx + dy * dy);
        if (l < 1.0E-6) {
            return new Vec3(from.x, from.y, from.z + Math.signum(dz) * len);
        }
        return new Vec3(from.x + dx / l * planar, from.y + dy / l * planar, z);
    }

    @Unique
    private static Object harnessPortals$wingsFoldFallback(double[] mount, boolean upper, int row) throws Exception {
        double side = Math.signum(mount[0]);
        boolean centre = side == 0.0;
        Vec3 s = new Vec3(mount[0], mount[1], 0.24);
        double v = upper ? -1.0 : 1.0;
        double back = centre && upper ? 0.14 : (upper ? 0.05 : 0.0);
        boolean hang = centre || row == 1;
        double dx1 = hang ? 0.0 : side;
        double dy1 = hang ? v : (upper ? -0.35 : 0.2);
        Vec3 e = harnessPortals$foldStep(s, dx1, dy1, 0.5, 0.3 + back);
        double dx2 = hang ? 0.0 : -side * 0.55;
        double dy2 = hang ? -v : 1.0;
        Vec3 wj = harnessPortals$foldStep(e, dx2, dy2, 0.45, (upper ? 0.52 : 0.46) + back);
        double dx3 = hang ? 0.0 : -side * 0.15;
        Vec3 w = harnessPortals$foldStep(wj, dx3, 1.0, 0.22, wj.z + 0.04);
        Vec3 head = new Vec3(dx3, 1.0, 0.04).normalize();
        return ARM_FOLDS_POSE_CTOR.newInstance(s, e, wj, w, head);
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
            return COPPER_READY;
        }
        if (harnessPortals$isGreatwood(player)) {
            return GREATWOOD_READY;
        }
        if (BlazeArms.wearing(player)) {
            return BlazeArms.READY;
        }
        return ArmLayout.READY;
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

    // Scale world-space HEAD (0.36d) offsets in draw() (ordinals 1, 2, 4; ordinals 0 & 3 are body-local).
    @ModifyConstant(method = "draw", constant = @Constant(doubleValue = 0.36D, ordinal = 1), remap = false)
    private static double harnessPortals$scaleFoldedRememberHead(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "draw", constant = @Constant(doubleValue = 0.36D, ordinal = 2), remap = false)
    private static double harnessPortals$scaleActiveHeadOffset(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "draw", constant = @Constant(doubleValue = 0.36D, ordinal = 4), remap = false)
    private static double harnessPortals$scaleActiveRememberHead(double v) {
        return ArmScaleState.scale(v);
    }

    // Both 0.22d constants in draw() are world-space (READY_MAX_SWAY clamp & WRIST offset).
    @ModifyConstant(method = "draw", constant = @Constant(doubleValue = 0.22D), remap = false)
    private static double harnessPortals$scaleWorldWristAndSway(double v) {
        return ArmScaleState.scale(v);
    }

    // Scale base IK upper/fore segment lengths so ready/close poses fold compactly;
    // solve() automatically telescopes upper+fore when reaching distant world blocks.
    @ModifyVariable(method = "solve", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static double harnessPortals$scaleSolveUpper(double upper) {
        return ArmScaleState.scale(upper);
    }

    @ModifyVariable(method = "solve", at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false)
    private static double harnessPortals$scaleSolveFore(double fore) {
        return ArmScaleState.scale(fore);
    }

    // Scale joint half-size (which proportionally scales all clevis cylinders/plates too).
    @ModifyVariable(method = "joint", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static double harnessPortals$scaleJointHalf(double half) {
        return ArmScaleState.scale(half);
    }

    // Scale arm segment thickness and longitudinal detail dimensions (sleeves, collars, slimLinks).
    @ModifyVariable(method = "segment", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static double harnessPortals$scaleSegmentHalfWidth(double halfWidth) {
        return ArmScaleState.scale(halfWidth);
    }

    @ModifyConstant(method = "segment", constant = @Constant(doubleValue = 0.13D), remap = false)
    private static double harnessPortals$scaleSlimLinkPitch(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "segment", constant = @Constant(doubleValue = 0.04D), remap = false)
    private static double harnessPortals$scaleSlimLinkThickness(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "segment", constant = @Constant(doubleValue = 0.32D), remap = false)
    private static double harnessPortals$scaleSleeveMaxLength(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "segment", constant = @Constant(doubleValue = 0.02D), remap = false)
    private static double harnessPortals$scaleSleeveMinInset(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "segment", constant = @Constant(doubleValue = 0.022D), remap = false)
    private static double harnessPortals$scaleMidCollarThickness(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "segment", constant = @Constant(doubleValue = 0.035D), remap = false)
    private static double harnessPortals$scaleEndCollarOffset(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "segment", constant = @Constant(doubleValue = 0.025D), remap = false)
    private static double harnessPortals$scaleEndCollarThickness(double v) {
        return ArmScaleState.scale(v);
    }

    // Bracket drawHead() so ArmMeshMixin scales the entire claw assembly around its origin.
    @Inject(method = "drawHead", at = @At("HEAD"), remap = false)
    private static void harnessPortals$beginHeadScale(
            @Coerce Object mesh,
            Vec3 origin,
            Vec3 dir,
            float open,
            float spin,
            int prongs,
            int light,
            float alpha,
            CallbackInfo ci
    ) {
        if (ArmScaleState.isScaled()) {
            ArmScaleState.headOrigin = origin;
        }
    }

    @Inject(method = "drawHead", at = @At("RETURN"), remap = false)
    private static void harnessPortals$endHeadScale(
            @Coerce Object mesh,
            Vec3 origin,
            Vec3 dir,
            float open,
            float spin,
            int prongs,
            int light,
            float alpha,
            CallbackInfo ci
    ) {
        ArmScaleState.headOrigin = null;
    }

    // Scale grapple hook standoff and cable thickness.
    @ModifyConstant(method = "drawHook", constant = @Constant(doubleValue = 0.216D), remap = false)
    private static double harnessPortals$scaleHookStandoff(double v) {
        return ArmScaleState.scale(v);
    }

    @ModifyConstant(method = "drawHook", constant = @Constant(doubleValue = 0.022D), remap = false)
    private static double harnessPortals$scaleHookCableRadius(double v) {
        return ArmScaleState.scale(v);
    }

    // Scale held weapon grip offset and rendered item scale.
    @ModifyConstant(method = "holdWeapon", constant = @Constant(doubleValue = 0.24D), remap = false)
    private static double harnessPortals$scaleWeaponGripOffset(double v) {
        return ArmScaleState.scale(v);
    }

    @Redirect(
            method = "drawWeapons",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V",
                    ordinal = 0
            )
    )
    private static void harnessPortals$scaleHeldWeapon(PoseStack poseStack, Quaternionf rotation) {
        poseStack.mulPose(rotation);
        if (ArmScaleState.isScaled()) {
            float s = ArmScaleState.activeScale;
            poseStack.scale(s, s, s);
        }
    }

    // #195: Prevent brief silver (arm_iron.png) flash while legs retract after unequipping a custom harness.
    @Redirect(
            method = "drawWearer",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/kompot/adventurersharness/client/HarnessRenderHooks;armTexture(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/resources/ResourceLocation;"
            ),
            require = 0
    )
    private static ResourceLocation harnessPortals$preserveTextureOnUnequip(
            ItemStack harness,
            @Coerce Object event,
            @Coerce Object mc,
            Level level,
            Player player,
            ClientArms.Wearer wearer,
            long nanos,
            @Coerce Object into
    ) {
        ResourceLocation looks = null;
        if (ARM_TEXTURE_METHOD != null) {
            try {
                looks = (ResourceLocation) ARM_TEXTURE_METHOD.invoke(null, harness);
            } catch (Throwable ignored) {
            }
        }
        if (player == null) {
            return looks;
        }
        UUID id = player.getUUID();
        if (looks != null) {
            LAST_ARM_TEXTURE.put(id, looks);
            return looks;
        }
        if (harness == null || harness.isEmpty()) {
            return LAST_ARM_TEXTURE.get(id);
        }
        LAST_ARM_TEXTURE.remove(id);
        return null;
    }
}
