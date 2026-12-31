package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pocket.client.BuildMirrors;
import com.misterblusky9.pym.api.client.Mirrors;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * With Immersive Portals keeping multiple ClientLevels loaded simultaneously across dimension
 * changes, a mirror opened in the Overworld stays !isRemoved() after the player enters the Nether.
 * Evict stale wrong-dimension mirrors when queried so BuildMirrors requests a properly rebased
 * mirror for the player's current dimension.
 */
@Mixin(value = BuildMirrors.class, remap = false)
public abstract class BuildMirrorsMixin {
    @Shadow
    @Final
    private static Map<UUID, ClientSubLevel> MIRRORS;

    @Shadow
    @Final
    private static Map<UUID, Integer> EPOCHS;

    @Shadow
    @Final
    private static Map<UUID, Integer> ASKED_EPOCH;

    @Shadow
    private static void forget(UUID token) {
        throw new AssertionError();
    }

    @Shadow
    private static void dismount(UUID token) {
        throw new AssertionError();
    }

    @Unique
    private static void autis$evictIfWrongDimension(UUID token) {
        if (token == null) return;
        ClientLevel currentLevel = Minecraft.getInstance().level;
        if (currentLevel == null) return;
        ClientSubLevel existing = MIRRORS.get(token);
        if (existing != null && existing.getLevel() != currentLevel) {
            Mirrors.close(existing);
            MIRRORS.remove(token);
            EPOCHS.remove(token);
            ASKED_EPOCH.remove(token);
            forget(token);
            dismount(token);
        }
    }

    @Inject(method = "get(Ljava/util/UUID;)Ldev/ryanhcode/sable/sublevel/ClientSubLevel;", at = @At("HEAD"))
    private static void autis$evictStaleOnGet(UUID token, CallbackInfoReturnable<ClientSubLevel> cir) {
        autis$evictIfWrongDimension(token);
    }

    @Inject(method = "peek(Ljava/util/UUID;)Ldev/ryanhcode/sable/sublevel/ClientSubLevel;", at = @At("HEAD"))
    private static void autis$evictStaleOnPeek(UUID token, CallbackInfoReturnable<ClientSubLevel> cir) {
        autis$evictIfWrongDimension(token);
    }

    @Inject(method = "preview(Lnet/minecraft/world/item/ItemStack;)Ldev/ryanhcode/sable/sublevel/ClientSubLevel;", at = @At("HEAD"))
    private static void autis$evictStaleOnPreview(net.minecraft.world.item.ItemStack stack, CallbackInfoReturnable<ClientSubLevel> cir) {
        if (stack != null) {
            autis$evictIfWrongDimension(com.misterblusky9.pocket.item.PocketCaseItem.token(stack));
        }
    }
}
