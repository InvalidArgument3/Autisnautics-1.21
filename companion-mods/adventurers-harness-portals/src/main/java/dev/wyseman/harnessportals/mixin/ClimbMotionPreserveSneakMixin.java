package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.client.ClimbMotion;
import net.minecraft.client.player.Input;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prevents {@link ClimbMotion#onInput} from wiping {@link Input#shiftKeyDown} to {@code false}
 * while harness-climbing. {@code ClimbMotion.wish()} already reads {@code shiftKeyDown} earlier
 * in {@code onInput} to descend, so preserving it lets players perform sneak-interactions
 * (e.g. Shift+RMB with Create wrench or contraption handles) while climbing.
 */
@Mixin(value = ClimbMotion.class, remap = false)
public abstract class ClimbMotionPreserveSneakMixin {

    @Redirect(
        method = "onInput",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/player/Input;shiftKeyDown:Z",
            opcode = Opcodes.PUTFIELD
        ),
        require = 0
    )
    private static void harnessPortals$preserveSneakWhileClimbing(Input input, boolean value) {
        // Intentionally preserve input.shiftKeyDown so sneak-RMB actions work while climbing.
    }
}
