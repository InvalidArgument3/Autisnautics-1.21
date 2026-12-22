package dev.wyseman.harnessportals.mixin;

import com.breakinblocks.neovitae.common.effect.NVMobEffects;
import com.breakinblocks.neovitae.common.entity.projectile.AbstractEntityThrowingDagger;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoVitae's throwing daggers only apply Soul Snare when the hit target is an Enemy.
 * Players and non-Enemy bosses such as Alex's Caves' Hullbreaker are skipped. Mark
 * those targets here; Enemy targets keep NeoVitae's own path.
 */
@Mixin(value = AbstractEntityThrowingDagger.class, remap = false)
public abstract class ThrowingDaggerSoulSnareMixin {
    @Inject(method = "onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V", at = @At("HEAD"), remap = false)
    private void harnessportals$snareNonEnemyTarget(EntityHitResult hit, CallbackInfo ci) {
        Entity target = hit.getEntity();
        if (!(target instanceof LivingEntity living)) return;
        if (living.level().isClientSide()) return;
        if (living instanceof Enemy) return;
        AbstractEntityThrowingDagger dagger = (AbstractEntityThrowingDagger) (Object) this;
        Entity owner = dagger.getOwner();
        if (owner != null && target == owner) return;
        if (!living.hasEffect(NVMobEffects.SPIRITUS_SNARE)) {
            living.addEffect(new MobEffectInstance(NVMobEffects.SPIRITUS_SNARE, 1200, 0, false, true));
        }
    }
}
