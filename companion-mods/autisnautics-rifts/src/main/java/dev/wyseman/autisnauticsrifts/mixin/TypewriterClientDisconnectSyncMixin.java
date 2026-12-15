package dev.wyseman.autisnauticsrifts.mixin;

import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * #214 follow-up (client half): when Simulated leaves typewriter mode because the player walked out
 * of range it calls {@code associateTypewriter(null)} but leaves the remote typewriter's client block
 * entity marked "in use". The next hotkey press then sees a busy typewriter and only disconnects it,
 * so the first press after walking away does nothing. Fully disconnect the virtual typewriter
 * whenever typewriter mode is dropped. Skipped in singleplayer, where the client and the integrated
 * server share one block entity.
 */
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterInteractionHandler", remap = false)
public class TypewriterClientDisconnectSyncMixin {
    private static final Logger AUTIS_LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    private static boolean autisnautics$warned;
    private static boolean autisnautics$busy;

    @Shadow(remap = false)
    private static WeakReference<?> TYPEWRITER;

    @Inject(method = "associateTypewriter", at = @At("HEAD"), remap = false, require = 0)
    private static void autisnautics$disconnectOnDrop(@Coerce Object newTypewriter, CallbackInfo ci) {
        if (newTypewriter != null || autisnautics$busy || TYPEWRITER == null) {
            return;
        }
        Object be = TYPEWRITER.get();
        if (be == null || Minecraft.getInstance().hasSingleplayerServer()) {
            return;
        }
        autisnautics$busy = true;
        try {
            Class<?> dummyLevel = Class.forName("com.titammods.aeronautics_curios_compat.util.DummyLevel");
            Object owner = dummyLevel.getMethod("getDummyLevelFor", net.minecraft.world.level.block.entity.BlockEntity.class)
                .invoke(null, be);
            if (owner != null && (Boolean) be.getClass().getMethod("isInUse").invoke(be)) {
                be.getClass().getMethod("disconnectUser").invoke(be);
            }
        } catch (Throwable t) {
            if (!autisnautics$warned) {
                autisnautics$warned = true;
                AUTIS_LOGGER.warn("Typewriter client disconnect sync could not run (#214)", t);
            }
        } finally {
            autisnautics$busy = false;
        }
    }
}
