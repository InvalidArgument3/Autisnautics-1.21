"""Enable NeoForge's milk fluid.

`NeoForgeMod.MILK` is a DeferredHolder that stays **unbound** unless the mod asks for it during
construction (`NeoForgeMod.enableMilkFluid()`). The 1.20.1 mod used milk for its construct fluid
parameters and cure checks, and the port's `FMLLoadCompleteEvent` handler died with
`Trying to access unbound value: ResourceKey[minecraft:fluid / minecraft:milk]`.
"""
from pathlib import Path

P = (Path(__file__).resolve().parents[1]
     / "neoforge/src/main/java/com/mna/ManaAndArtifice.java")

ANCHOR = "        APIBridge.earlyInit();"
ADDITION = ("        // NeoForge 1.21.1 only registers milk when a mod asks for it.\n"
            "        net.neoforged.neoforge.common.NeoForgeMod.enableMilkFluid();\n"
            "        APIBridge.earlyInit();")


def main():
    text = P.read_text(encoding="utf-8")
    if "enableMilkFluid" in text:
        print("already enabled")
        return
    if ANCHOR not in text:
        print("anchor missing - add enableMilkFluid() to the constructor by hand")
        return
    P.write_text(text.replace(ANCHOR, ADDITION, 1), encoding="utf-8")
    print("milk fluid enabled in the mod constructor")


if __name__ == "__main__":
    main()
