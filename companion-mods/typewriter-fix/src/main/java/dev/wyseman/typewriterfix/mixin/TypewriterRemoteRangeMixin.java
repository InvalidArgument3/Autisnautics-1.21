package dev.wyseman.typewriterfix.mixin;

import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * #285: Simulated's client tick ({@code LinkedTypewriterInteractionHandler.tick}) drops typewriter
 * mode as soon as {@code LinkedTypewriterBlockEntity.playerInRange(player, level, blockPos)} is
 * false (eye position within BLOCK_INTERACTION_RANGE of the block centre). A remote typewriter (from
 * the curio slot, createaeronauticscurios) is a virtual block entity parked in DummyLevel at the
 * player's BlockPos at activation time. That position never follows the player, so on a moving
 * Sable/Aeronautics sub-level the player rides away from it and is kicked out a moment after
 * activating. A remote typewriter is carried by the player, so range is meaningless: report "in
 * range" for the player's own virtual typewriter. Real typewriter blocks (including on ships, which
 * Sable's sub-level aware distance already handles) are untouched.
 */
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity", remap = false)
public class TypewriterRemoteRangeMixin {
    private static final Logger AUTIS_LOGGER = LoggerFactory.getLogger("TypewriterFix");
    private static Class<?> autisnautics$dummyLevelClass;
    private static Field autisnautics$virtualField;
    private static boolean autisnautics$failed;

    @Inject(method = "playerInRange", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void autisnautics$remoteAlwaysInRange(Player player, Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (autisnautics$failed || player == null || pos == null) {
            return;
        }
        try {
            if (autisnautics$virtualField == null) {
                autisnautics$dummyLevelClass = Class.forName("com.titammods.aeronautics_curios_compat.util.DummyLevel");
                Field f = autisnautics$dummyLevelClass.getDeclaredField("virtualBlockEntities");
                f.setAccessible(true);
                autisnautics$virtualField = f;
            }
            // false = do not touch the dummy level's clientSide flag, just look it up
            Object dummy = autisnautics$dummyLevelClass.getMethod("getDummyLevelFor", Player.class, boolean.class)
                .invoke(null, player, false);
            if (dummy == null) {
                return;
            }
            Object map = autisnautics$virtualField.get(dummy);
            if (map instanceof Map<?, ?> virtual && virtual.containsKey(pos)) {
                cir.setReturnValue(Boolean.TRUE);
            }
        } catch (Throwable t) {
            autisnautics$failed = true;
            AUTIS_LOGGER.warn("Typewriter remote range exemption could not run (#285)", t);
        }
    }
}
