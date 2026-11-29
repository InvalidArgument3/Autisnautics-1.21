"""Finish the curios/capability item port.

* `CurioItemCapability.createProvider` becomes the identity (NeoForge items do not hand back providers).
* The item classes that used to override `initCapabilities` now implement the small provider interfaces
  that `CapabilitiesInit` registers on the mod bus for every M&A item.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

ITEMS = {
    "api/items/ChargeableItem.java": "CurioItemProvider",
    "items/artifice/ArcaneCrown.java": "CurioItemProvider",
    "items/artifice/FluidJug.java": "FluidItemProvider",
    "items/artifice/InfiniteFluidJug.java": "FluidItemProvider",
    "items/base/ItemBagBase.java": "ContainerItemProvider",
    "items/ritual/PractitionersPouch.java": "ContainerItemProvider",
    "items/sorcery/SpellBook.java": "ContainerItemProvider",
}

CAPABILITY_FACADE = '''package com.mna.api.capabilities;

import top.theillusivec4.curios.api.type.capability.ICurio;

/**
 * 1.20.1 items returned an {@code ICapabilityProvider} from {@code initCapabilities}; NeoForge 1.21.1
 * registers item capabilities centrally, so this is just the identity now (see {@code CapabilitiesInit}).
 */
public final class CurioItemCapability {

    private CurioItemCapability() {}

    public static ICurio createProvider(ICurio curio) {
        return curio;
    }
}
'''


def add_implements(text, iface):
    m = re.search(r"^(public|abstract)\s+(final\s+)?class\s+\w+([^{]*)\{", text, re.M)
    if not m:
        return text
    header = m.group(0)
    if iface in header:
        return text
    if " implements " in header:
        new_header = header.replace(" implements ", f" implements {iface}, ", 1)
    elif " extends " in header:
        new_header = header.replace(" {", f" implements {iface} {{", 1)
    else:
        new_header = header.replace(" {", f" implements {iface} {{", 1)
    return text.replace(header, new_header, 1)


def main():
    (SRC / "com" / "mna" / "api" / "capabilities" / "CurioItemCapability.java").write_text(
        CAPABILITY_FACADE, encoding="utf-8")
    print("rewrote CurioItemCapability as identity")

    for rel, iface in ITEMS.items():
        path = SRC / "com" / "mna" / rel
        text = path.read_text(encoding="utf-8")
        before = text
        text = add_implements(text, iface)
        if f"import com.mna.port.{iface};" not in text:
            text = text.replace("package ", "package ", 1)
            idx = text.find("\nimport ")
            text = text[:idx + 1] + f"import com.mna.port.{iface};\n" + text[idx + 1:]
        if text != before:
            path.write_text(text, encoding="utf-8")
            print(f"{rel} implements {iface}")


if __name__ == "__main__":
    main()
