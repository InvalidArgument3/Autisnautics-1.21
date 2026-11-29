from pathlib import Path
import re

root = Path(r"U:\Games-NVME\Prism Launcher\instances\Autisnautics 1.21\minecraft\port\mana-and-artifice\neoforge\src\main\java\com\mna")

# 1. getStepHeight() -> maxUpStep(), getSkinTextureLocation() -> getSkin().texture()
for p in root.rglob("*.java"):
    t = p.read_text(encoding="utf-8")
    t2 = t.replace("getStepHeight()", "maxUpStep()").replace("getSkinTextureLocation()", "getSkin().texture()")
    if t2 != t:
        p.write_text(t2, encoding="utf-8")
        print("Step/Skin:", p.name)

# 2. Specific MobEffect fixes
reps = [
    ("entities/faction/LanternWraith.java", "MobEffect goalEffect = MobEffects.MOVEMENT_SLOWDOWN;", "MobEffect goalEffect = MobEffects.MOVEMENT_SLOWDOWN.value();"),
    ("entities/faction/WitchHunter.java", "MobEffects.HARM,", "MobEffects.HARM.value(),"),
    ("entities/faction/WitchHunter.java", "MobEffects.MOVEMENT_SLOWDOWN,", "MobEffects.MOVEMENT_SLOWDOWN.value(),"),
    ("entities/faction/WitchHunter.java", "MobEffects.WEAKNESS,", "MobEffects.WEAKNESS.value(),"),
    ("entities/faction/WitchHunter.java", "MobEffects.GLOWING,", "MobEffects.GLOWING.value(),"),
    ("entities/summon/AnimusBlock.java", "MobEffect effect = pEffectInstance.getEffect();", "MobEffect effect = pEffectInstance.getEffect().value();"),
    ("entities/summon/AnimusBlock.java", "effect == MobEffects.LEVITATION", "effect == MobEffects.LEVITATION.value()"),
    ("events/ClientEventHandler.java", "player.hasEffect(EffectInit.WELLSPRING_SIGHT.get())", "player.hasEffect(Effects.holder(EffectInit.WELLSPRING_SIGHT.get()))"),
    ("spells/SpellCaster.java", "caster.hasEffect(EffectInit.MIST_FORM.get())", "caster.hasEffect(Effects.holder(EffectInit.MIST_FORM.get()))"),
    ("spells/components/ComponentTelekinesis.java", "EffectInit.TELEKINESIS.get(),", "com.mna.port.Effects.holder(EffectInit.TELEKINESIS.get()),"),
]
for rel, old, new in reps:
    p = root / rel
    t = p.read_text(encoding="utf-8")
    if old in t:
        p.write_text(t.replace(old, new), encoding="utf-8")
        print("MobEffect:", rel)
