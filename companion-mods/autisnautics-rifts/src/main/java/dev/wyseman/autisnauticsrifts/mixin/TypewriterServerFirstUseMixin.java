package dev.wyseman.autisnauticsrifts.mixin;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * #214: createaeronauticscurios's remote typewriter hotkey only ever worked in singleplayer.
 * Its LinkedTypewriterBlockEntity mixin answers the first {@code checkAndStartUsing} on the
 * server with {@code acc$clientCheck} and skips the real body. That flag is only set by the
 * client key handler, so on a dedicated server the server-side virtual typewriter never gets a
 * current user, every key packet is dropped, and the hotkey does nothing no matter which slot
 * (Curios or Accessories) holds the item.
 *
 * <p>The shortcut exists because in singleplayer the client and the integrated server share one
 * block entity through the static DummyLevel maps and the client already connected it. On a
 * dedicated server the block entity is built fresh by the server, so we mark it as already
 * "run on server" right after creation. Its own {@code isRunOnServer} then reports false on the
 * first real call and the normal connect logic runs. Singleplayer is untouched.
 */
@Mixin(targets = "com.titammods.aeronautics_curios_compat.util.LinkedTypewriterBlockEntityUtils", remap = false)
public class TypewriterServerFirstUseMixin {
    private static final Logger AUTIS_LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    private static boolean autisnautics$warned;

    @Inject(method = "createVirtualLinkedTypewriterContextAt", at = @At("RETURN"), remap = false, require = 0)
    private static void autisnautics$markServerOwned(
        ItemStack stack, Level level, Player player, BlockPos dummyPos, CallbackInfoReturnable<Object> cir
    ) {
        Object ctx = cir.getReturnValue();
        if (ctx == null || FMLEnvironment.dist != Dist.DEDICATED_SERVER) {
            return;
        }
        try {
            Object blockEntity = ctx.getClass().getMethod("blockEntity").invoke(ctx);
            Object dummyLevel = ctx.getClass().getMethod("dummyLevel").invoke(ctx);
            Method isRunOnServer = blockEntity.getClass().getMethod("isRunOnServer", dummyLevel.getClass());
            isRunOnServer.invoke(blockEntity, dummyLevel);
        } catch (Throwable t) {
            if (!autisnautics$warned) {
                autisnautics$warned = true;
                AUTIS_LOGGER.warn("Typewriter remote-use dedicated-server fix could not run (#214)", t);
            }
        }
    }
}
