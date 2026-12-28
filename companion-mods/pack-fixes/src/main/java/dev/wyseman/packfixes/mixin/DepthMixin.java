package dev.wyseman.packfixes.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.maxenonyme.createsubmarine.submarine.block.entity.CommandSubBlockEntity", remap=false)
abstract class DepthMixin {
    @ModifyArg(method="apply", at=@At(value="INVOKE", target="Ljava/lang/Math;max(II)I"), index=0)
    private int minimumTarget(int minimum) { return -9999; }

    @ModifyArg(method="measure", at=@At(value="INVOKE", target="Ljava/lang/Math;max(II)I"), index=0)
    private int minimumDisplay(int minimum) { return Integer.MIN_VALUE; }

    @ModifyArg(method="depth", at=@At(value="INVOKE", target="Ljava/lang/Math;max(DD)D"), index=0)
    private double minimumSteeringDepth(double minimum) { return Double.NEGATIVE_INFINITY; }
}
