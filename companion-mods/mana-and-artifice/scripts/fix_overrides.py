"""Fix the provider-port leftovers and the 1.21.1 override removals.

* attachment serializers were emitted with a method reference where a constructor call belongs
* `initCapabilities`-era helper classes still implement ICapabilityProvider
* methods that no longer exist in 1.21.1 keep an @Override (spawn data, plant type, slider/applyValue...)
* curios 9 curio hooks take a SlotContext
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

REMOVED_OVERRIDES = ("writeSpawnData", "readSpawnData", "getPlantType", "getRenderBoundingBox",
                     "applyValue", "canApplyAtEnchantingTable")


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text

        # `MAPFX value = MAPFX::new;` -> `new MAPFX()`
        text = re.sub(r"(\w[\w<>\[\]]*) value = (\w+)::new;", r"\1 value = new \2();", text)

        for name in REMOVED_OVERRIDES:
            text = re.sub(rf"@Override\s*\n(\s*)((?:public|protected)\s+[\w.<>\[\],\s]+\s+{name}\s*\()",
                          r"\1\2", text)

        # curios 9: curioTick(SlotContext)
        text = re.sub(
            r"public void curioTick\(String (\w+), int (\w+), LivingEntity (\w+)\) \{",
            lambda m: ("public void curioTick(top.theillusivec4.curios.api.SlotContext slotContext) {\n"
                       f"            final LivingEntity {m.group(3)} = slotContext.entity();\n"
                       f"            final int {m.group(2)} = slotContext.index();"),
            text)

        # InfiniteFluidCapabilityHandler: no ICapabilityProvider in 1.21.1
        if f.name == "InfiniteFluidCapabilityHandler.java":
            text = text.replace("implements IFluidHandlerItem, ICapabilityProvider", "implements IFluidHandlerItem")
            text = re.sub(r"\n\s*private final LazyOptional<IFluidHandlerItem> holder = .*?;\n", "\n", text)
            text = re.sub(r"\n\s*@Nonnull\s*\n\s*@Override\s*\n\s*public <T> LazyOptional<T> getCapability\([^{]*\{.*?\n\s*\}\n",
                          "\n", text, flags=re.S)
            for dead in ("import net.neoforged.neoforge.common.capabilities.Capability;\n",
                         "import net.neoforged.neoforge.common.capabilities.ForgeCapabilities;\n",
                         "import net.neoforged.neoforge.capabilities.ICapabilityProvider;\n",
                         "import net.neoforged.neoforge.common.util.LazyOptional;\n"):
                text = text.replace(dead, "")

        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files fixed")


if __name__ == "__main__":
    main()
