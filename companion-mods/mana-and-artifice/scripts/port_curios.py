"""curios 9: `CuriosApi.getCuriosHelper().x(...)` -> the com.mna.port.Curios facade.

Also turns the 1.20.1 `initCapabilities` overrides on M&A's items into the capability getters that
`CapabilitiesInit` registers (curio / fluid handler / item handler), because NeoForge 1.21.1 has no
per-item initCapabilities hook.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

HELPER_RULES = [
    ("CuriosApi.getCuriosHelper().", "Curios."),
]

# item class -> (new method name, old return type, new return type)
ITEM_METHODS = {
    "api/items/ChargeableItem.java": ("getCurio", "ICapabilityProvider", "ICurio"),
    "items/artifice/ArcaneCrown.java": ("getCurio", "ICapabilityProvider", "ICurio"),
    "items/artifice/FluidJug.java": ("getFluidHandler", "ICapabilityProvider", "IFluidHandlerItem"),
    "items/artifice/InfiniteFluidJug.java": ("getFluidHandler", "ICapabilityProvider", "IFluidHandlerItem"),
    "items/base/ItemBagBase.java": ("getItemHandler", "ICapabilityProvider", "IItemHandler"),
    "items/ritual/PractitionersPouch.java": ("getItemHandler", "ICapabilityProvider", "IItemHandler"),
    "items/sorcery/SpellBook.java": ("getItemHandler", "ICapabilityProvider", "IItemHandler"),
}


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text
        for old, new in HELPER_RULES:
            text = text.replace(old, new)
        if "Curios." in text and "import com.mna.port.Curios;" not in text and "CuriosApi" in text:
            text = text.replace("import top.theillusivec4.curios.api.CuriosApi;",
                                "import top.theillusivec4.curios.api.CuriosApi;\nimport com.mna.port.Curios;")
        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files rewritten for the curios facade")

    for rel, (method, old_type, new_type) in ITEM_METHODS.items():
        path = SRC / "com" / "mna" / rel
        if not path.exists():
            print(f"missing {rel}")
            continue
        text = path.read_text(encoding="utf-8")
        text = re.sub(rf"(?:@Override\s*\n)?(\s*)public {old_type} initCapabilities\(([^)]*)\)",
                      rf"\1public {new_type} {method}(\2)", text)
        text = text.replace("super.initCapabilities(stack, nbt)", "null")
        text = re.sub(r"return CurioItemCapability\.createProvider\((.*)\);", r"return \1;", text, flags=re.S)
        for needed in ("import com.mna.port.CurioItemProvider;\n",):
            if needed.strip() not in text and old_type == "ICapabilityProvider":
                text = text.replace("package ", "package ", 1)
        path.write_text(text, encoding="utf-8")
        print(f"converted {rel} -> {new_type} {method}(..)")


if __name__ == "__main__":
    main()
