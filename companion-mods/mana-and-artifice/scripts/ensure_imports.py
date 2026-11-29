"""Add imports for symbols the rewrite passes introduced.

Only adds an import when the simple name is used in code and neither the class itself nor a
same-package class nor a wildcard import supplies it.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

IMPORTS = {
    "BuiltInRegistries": "net.minecraft.core.registries.BuiltInRegistries",
    "LegacyRegistry": "com.mna.port.LegacyRegistry",
    "PathType": "net.minecraft.world.level.pathfinder.PathType",
    "DeferredHolder": "net.neoforged.neoforge.registries.DeferredHolder",
    "DeferredRegister": "com.mna.port.DeferredRegister",
    "RegistryObject": "com.mna.port.RegistryObject",
    "Menus": "com.mna.port.Menus",
    "Effects": "com.mna.port.Effects",
    "CustomData": "net.minecraft.world.item.component.CustomData",
    "DataComponents": "net.minecraft.core.component.DataComponents",
    "Holder": "net.minecraft.core.Holder",
    "ResourceLocation": "net.minecraft.resources.ResourceLocation",
    "Nbt": "com.mna.port.Nbt",
    "Opt": "com.mna.port.capabilities.Opt",
    "InvHelper": "com.mna.port.InvHelper",
    "MnaRegistry": "com.mna.port.MnaRegistry",
    "TierSorting": "com.mna.port.TierSorting",
    "Caps": "com.mna.port.Caps",
    "Enchants": "com.mna.port.Enchants",
    "HolderLookup": "net.minecraft.core.HolderLookup",
    "IAttachmentSerializer": "net.neoforged.neoforge.attachment.IAttachmentSerializer",
    "IAttachmentHolder": "net.neoforged.neoforge.attachment.IAttachmentHolder",
    "MAttachments": "com.mna.capabilities.MAttachments",
    "Curios": "com.mna.port.Curios",
    "ItemHelper": "com.mna.port.ItemHelper",
    "SheetImageButton": "com.mna.port.SheetImageButton",
    "NeoForgeMod": "net.neoforged.neoforge.common.NeoForgeMod",
    "ModelResourceLocation": "net.minecraft.client.resources.model.ModelResourceLocation",
    "Holders": "net.minecraft.core.Holders",
}

PACKAGE_RE = re.compile(r"^package\s+([\w.]+);", re.M)
IMPORT_LINE_RE = re.compile(r"^[ \t]*import[ \t]+([\w.*]+)[ \t]*;", re.M)


def main():
    files = 0
    added = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        pkg = PACKAGE_RE.search(text)
        if not pkg:
            continue
        existing = set(IMPORT_LINE_RE.findall(text))
        wildcards = {imp[:-2] for imp in existing if imp.endswith(".*")}
        to_add = []
        for simple, fqcn in IMPORTS.items():
            if fqcn in existing:
                continue
            if not re.search(rf"(?<![\w.]){simple}(?![\w])", text):
                continue
            # a same-package class with that name wins
            if (f.parent / f"{simple}.java").exists():
                continue
            if fqcn.rsplit(".", 1)[0] in wildcards:
                continue
            to_add.append(f"import {fqcn};")
        if not to_add:
            continue
        lines = text.splitlines(keepends=True)
        last_import = -1
        for i, line in enumerate(lines):
            if IMPORT_LINE_RE.match(line):
                last_import = i
        if last_import >= 0:
            lines[last_import:last_import + 1] = [lines[last_import]] + [a + "\n" for a in to_add]
        else:
            pkg_idx = next(i for i, l in enumerate(lines) if PACKAGE_RE.match(l))
            lines[pkg_idx:pkg_idx + 1] = [lines[pkg_idx]] + [a + "\n" for a in to_add]
        f.write_text("".join(lines), encoding="utf-8")
        files += 1
        added += len(to_add)
    print(f"{files} files, {added} imports added")


if __name__ == "__main__":
    main()
