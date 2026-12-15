package dev.wyseman.autisnauticsrifts.mixin;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * #214 follow-up: when a player leaves remote typewriter mode on the client (ESC, or walking out of
 * range) Simulated sends {@code TypewriterDisconnectUser(pos)}. The server looks the block entity up
 * in the real world, but remote typewriters only exist in aeronautics_curios_compat's DummyLevel,
 * so the packet is a no-op and the server stays "connected" while the client is not. The next
 * hotkey press then only disconnects the server (activation message, but the player is not
 * locked), i.e. the two-press desync. Disconnect the player's virtual typewriter on the server
 * (dedicated server only) and clear the stale {@code currentUser} from the stack.
 */
@Mixin(targets = "dev.simulated_team.simulated.network.packets.linked_typewriter.TypewriterDisconnectUser", remap = false)
public class TypewriterDisconnectVirtualMixin {
    private static final Logger AUTIS_LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    private static boolean autisnautics$warned;

    @Inject(method = "handle", at = @At("HEAD"), remap = false, require = 0)
    private void autisnautics$disconnectVirtual(@Coerce Object context, CallbackInfo ci) {
        if (FMLEnvironment.dist != Dist.DEDICATED_SERVER) {
            return;
        }
        try {
            Player player = (Player) context.getClass().getMethod("player").invoke(context);
            Class<?> utils = Class.forName("com.titammods.aeronautics_curios_compat.util.LinkedTypewriterBlockEntityUtils");
            Object be = utils.getMethod("getLinkedTypewriterBlockEntityAt", BlockPos.class, Player.class)
                .invoke(null, player.blockPosition(), player);
            if (be == null || !(Boolean) be.getClass().getMethod("checkUser", UUID.class).invoke(be, player.getUUID())) {
                return;
            }
            be.getClass().getMethod("disconnectUser").invoke(be);
            Class<?> curiosUtils = Class.forName("com.titammods.aeronautics_curios_compat.util.CuriosUtils");
            ItemStack stack = (ItemStack) curiosUtils.getMethod("getEquippedLinkedTypewriter", Player.class).invoke(null, player);
            if (stack != null && !stack.isEmpty()) {
                be.getClass().getMethod("saveAdditional", ItemStack.class).invoke(be, stack);
            }
        } catch (Throwable t) {
            if (!autisnautics$warned) {
                autisnautics$warned = true;
                AUTIS_LOGGER.warn("Typewriter server disconnect sync could not run (#214)", t);
            }
        }
    }
}
