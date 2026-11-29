"""Retarget the shrink-effect mixin.

1.21.1 removed `Entity#canEnterPose(Pose)`; the shrink effect is expressed by scaling the entity's
dimensions instead, which `getDimensions(Pose)` still answers.
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PATH = ROOT / "neoforge" / "src" / "main" / "java" / "com" / "mna" / "mixins" / "EntityMixin.java"

OLD_START = '    @Inject(at = @At("RETURN"), method = "canEnterPose", cancellable = true)'
OLD_END = "    }\n\n    @Inject(at = @At(\"HEAD\"), method = \"playSound\", cancellable = true)"

NEW = '''    @Inject(at = @At("RETURN"), method = "getDimensions", cancellable = true)
    public void mna$getDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        Entity entity = (Entity)(Object)this;
        if (entity instanceof LivingEntity livingEntity) {
            MobEffectInstance shrinkEffect = livingEntity.getEffect(Effects.holder(EffectInit.REDUCE.get()));
            if (shrinkEffect != null) {
                float scale = 1.0F - 0.1F * (shrinkEffect.getAmplifier() + 1);
                cir.setReturnValue(cir.getReturnValue().scale(scale));
            }
        }
    }

    @Inject(at = @At("HEAD"), method = "playSound", cancellable = true)'''


def main():
    text = PATH.read_text(encoding="utf-8")
    start = text.index(OLD_START)
    end = text.index(OLD_END)
    text = text[:start] + NEW + text[end + len(OLD_END) - len('    @Inject(at = @At("HEAD"), method = "playSound", cancellable = true)'):]
    PATH.write_text(text, encoding="utf-8")
    print("EntityMixin retargeted to getDimensions")


if __name__ == "__main__":
    main()
