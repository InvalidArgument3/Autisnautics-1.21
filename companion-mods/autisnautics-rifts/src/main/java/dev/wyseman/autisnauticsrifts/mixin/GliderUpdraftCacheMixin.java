package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents vc_gliders' ClientUtil.updraftParticles() from invoking
 * GliderUtil.isGlidingWithActiveGlider() (which rebuilds Curios/Accessories
 * capabilities) on every 1-in-5 random block animateTick for non-updraft blocks
 * or while the player is standing on the ground.
 */
@Mixin(targets = "net.venturecraft.gliders.util.ClientUtil", remap = false)
public abstract class GliderUpdraftCacheMixin {
    @Unique
    private static final TagKey<Block> AUTIS$UPDRAFT_BLOCKS = TagKey.create(
        Registries.BLOCK,
        ResourceLocation.fromNamespaceAndPath("vc_gliders", "updraft")
    );

    @Inject(
        method = "updraftParticles",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static void autisnautics$fastRejectUpdraftParticles(
        BlockState state,
        Level level,
        BlockPos pos,
        RandomSource random,
        CallbackInfo ci
    ) {
        if (level == null || !level.isClientSide || !state.is(AUTIS$UPDRAFT_BLOCKS)) {
            ci.cancel();
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.onGround()) {
            ci.cancel();
        }
    }
}
