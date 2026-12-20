package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.client.RadialMenuScreen;
import com.kompot.adventurersharness.config.HarnessConfig;
import org.spongepowered.asm.mixin.Final;
import com.kompot.adventurersharness.harness.WornHarness;
import dev.wyseman.harnessportals.CopperHarnessItem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * For CopperHarnessItem:
 * - Only exposes Climbing (2) in the radial wheel (no Mining, Building, Utility, or Inventory).
 * - Prevents the hardcoded plate-0 tool fan and plate-1 building shape fan from ever opening.
 * - Handles mouseClicked and release cleanly so clicking or releasing on plate 0 (Climbing)
 *   invokes perform()/choose() instead of being swallowed by the hardcoded tool-fan check.
 */
@Mixin(value = RadialMenuScreen.class, remap = false)
public abstract class RadialMenuScreenMixin {
    @Shadow @Final private int[] nodes;
    @Shadow private int modeFanPlate;

    @Inject(method = "modeCount", at = @At("HEAD"), cancellable = true)
    private void harnessPortals$hideDisabledOverdrive(CallbackInfoReturnable<Integer> cir) {
        if (this.modeFanPlate >= 0 && this.modeFanPlate < this.nodes.length
                && this.nodes[this.modeFanPlate] == 6
                && !HarnessConfig.get(HarnessConfig.OVERDRIVE_ENABLED)) {
            // Mode zero is Inject Stimulants; only remove the slow-motion option.
            cir.setReturnValue(1);
        }
    }

    @Shadow private boolean fanOpen;
    @Shadow private boolean toolFanOpen;
    @Shadow private int hovered;
    @Shadow private int hoveredShape;
    @Shadow private int hoveredTool;
    @Shadow private long closingAt;
    @Shadow private int pressed;
    @Shadow private long pressedAt;
    @Shadow private boolean clicked;

    @Shadow private void updateHover(double mouseX, double mouseY) {}
    @Shadow private boolean perform() { return false; }
    @Shadow private void choose() {}
    @Shadow private void beginClose(Runnable after) {}

    @Unique
    private static boolean harnessPortals$wearingCopper() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && WornHarness.find(mc.player).getItem() instanceof CopperHarnessItem;
    }

    @Redirect(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/List;of(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/List;"
            )
    )
    private List<Object> harnessPortals$filterCopperRadialNodes(Object mining, Object building, Object climbing, Object inventory) {
        if (harnessPortals$wearingCopper()) {
            return List.of(climbing, inventory);
        }
        return List.of(mining, building, climbing, inventory);
    }

    @Inject(method = "updateHover", at = @At("RETURN"))
    private void harnessPortals$disableFansForCopper(double mouseX, double mouseY, CallbackInfo ci) {
        if (harnessPortals$wearingCopper()) {
            this.fanOpen = false;
            this.toolFanOpen = false;
            this.hoveredShape = -1;
            this.hoveredTool = -1;
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void harnessPortals$copperClick(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (!harnessPortals$wearingCopper()) {
            return;
        }
        if (this.closingAt >= 0L) {
            cir.setReturnValue(true);
            return;
        }
        this.updateHover(mouseX, mouseY);
        if (this.hovered >= 0 && this.perform()) {
            this.pressed = this.hovered;
            this.pressedAt = Util.getMillis();
            this.clicked = true;
        }
        cir.setReturnValue(true);
    }

    @Inject(method = "release", at = @At("HEAD"), cancellable = true)
    private void harnessPortals$copperRelease(double mouseX, double mouseY, CallbackInfo ci) {
        if (!harnessPortals$wearingCopper()) {
            return;
        }
        if (this.closingAt >= 0L) {
            ci.cancel();
            return;
        }
        if (this.clicked) {
            this.beginClose(null);
            ci.cancel();
            return;
        }
        this.updateHover(mouseX, mouseY);
        if (this.hovered >= 0) {
            this.choose();
        } else {
            this.beginClose(null);
        }
        ci.cancel();
    }
}
