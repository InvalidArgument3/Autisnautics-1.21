package com.mna.mixins;

import com.mna.effects.EffectInit;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mna.port.Effects;

@Mixin(Creeper.class)
public class CreeperIgniteMixin {
    @Accessor("DATA_IS_IGNITED")
    public static EntityDataAccessor<Boolean> getIgnitedData() {
        throw new AssertionError();
    }

    @Accessor("DATA_SWELL_DIR")
    public static EntityDataAccessor<Integer> getSwellDir() {
        throw new AssertionError();
    }

    @ModifyVariable(method = "setSwellDir(I)V", at = @At("HEAD"), ordinal = 0)
    private int mna$modifyParamSetSwellDir(int dir) {
        Creeper self = (Creeper)(Object)this;
        return self.hasEffect(Effects.holder(EffectInit.SOAKED.get())) ? -1 : dir;
    }

    @Inject(at = @At("HEAD"), method = "ignite", cancellable = true)
    public void mna$ignite(CallbackInfo cir) {
        Creeper self = (Creeper)(Object)this;
        if (self.hasEffect(Effects.holder(EffectInit.SOAKED.get()))) {
            self.getEntityData().set(getSwellDir(), -1);
            cir.cancel();
        }
    }

    @Inject(at = @At("HEAD"), method = "tick")
    public void mna$tick(CallbackInfo cir) {
        Creeper self = (Creeper)(Object)this;
        if (self.isIgnited() && self.hasEffect(Effects.holder(EffectInit.SOAKED.get()))) {
            self.getEntityData().set(getIgnitedData(), false);
            self.getEntityData().set(getSwellDir(), -1);
        }
    }
}
