package dev.wyseman.harnessportals.mixin;

import com.breakinblocks.neovitae.common.attribute.NVAttributes;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.spiritus.SpiritusEventHandler;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoVitae drops Spiritus Essence from a Soul Snared target only when it is an Enemy.
 * Mirror handleSnareDrop for non-Enemy targets (players, non-Enemy bosses) so a snared
 * Hullbreaker or player still yields Raw Spiritus on a player kill.
 */
@Mixin(value = SpiritusEventHandler.class, remap = false)
public abstract class SpiritusSnareDropMixin {
    @Inject(method = "handleSnareDrop(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void harnessportals$dropNonEnemySnareSouls(LivingEntity dead, Player killer, CallbackInfo ci) {
        if (dead.level().isClientSide()) return;
        if (dead instanceof Enemy) return;
        if (dead.level().getDifficulty() == Difficulty.PEACEFUL) return;
        double scale = dead instanceof net.minecraft.world.entity.monster.Slime ? 0.67 : 1.0;
        double drop = scale * (1.0 + dead.getRandom().nextDouble() * 4.0) * dead.getMaxHealth() / 20.0;
        double bonus = killer.getAttributeValue(NVAttributes.BONUS_SPIRITUS);
        if (bonus > 0) drop *= 1.0 + bonus / 100.0;
        ItemStack stack = NVItems.MONSTER_SOUL_RAW.get().createSpiritus(drop);
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(dead.level(), dead.getX(), dead.getY() + 0.5, dead.getZ(), stack);
        item.setDefaultPickUpDelay();
        dead.level().addFreshEntity(item);
        ci.cancel();
    }
}
