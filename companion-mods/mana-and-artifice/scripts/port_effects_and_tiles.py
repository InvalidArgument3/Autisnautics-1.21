"""Port MobEffect lifecycle methods and BlockEntity saveAdditional/loadAdditional/getUpdateTag."""
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def add_import(text: str, imp: str) -> str:
    if f"import {imp};" in text:
        return text
    m = re.search(r"^(package [^;]+;\s*\n)", text, re.MULTILINE)
    if m:
        return text[:m.end()] + f"\nimport {imp};\n" + text[m.end():]
    return text


def port_effects() -> int:
    changed = 0
    for f in (SRC / "com" / "mna" / "effects").rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        # addAttributeModifiers(LivingEntity x, AttributeMap y, int z) -> onEffectStarted(LivingEntity x, int z)
        text = re.sub(
            r"public void addAttributeModifiers\(\s*LivingEntity\s+(\w+)\s*,\s*AttributeMap\s+\w+\s*,\s*int\s+(\w+)\s*\)",
            r"public void onEffectStarted(LivingEntity \1, int \2)",
            text,
        )
        text = re.sub(
            r"super\.addAttributeModifiers\(\s*([^,]+?)\s*,\s*[^,]+?\s*,\s*([^)]+?)\s*\);",
            r"super.onEffectStarted(\1, \2);",
            text,
        )

        # removeAttributeModifiers(LivingEntity x, AttributeMap y, int z) -> onEffectRemoved(LivingEntity x, int z)
        if re.search(r"public void removeAttributeModifiers\(\s*LivingEntity\s+\w+\s*,\s*AttributeMap\s+\w+\s*,\s*int\s+\w+\s*\)", text):
            text = re.sub(
                r"public void removeAttributeModifiers\(\s*LivingEntity\s+(\w+)\s*,\s*AttributeMap\s+\w+\s*,\s*int\s+(\w+)\s*\)",
                r"@Override\n    public void onEffectRemoved(LivingEntity \1, int \2)",
                text,
            )
            text = re.sub(
                r"\s*super\.removeAttributeModifiers\([^;]+?\);\s*\n",
                "\n",
                text,
            )
            if "IMobEffectLifecycle" not in text:
                if re.search(r"class\s+\w+[^{]*\bimplements\s+", text):
                    text = re.sub(r"(class\s+\w+[^{]*\bimplements\s+)", r"\1IMobEffectLifecycle, ", text, count=1)
                else:
                    text = re.sub(r"(class\s+\w+[^{]*?)\s*\{", r"\1 implements IMobEffectLifecycle {", text, count=1)
                text = add_import(text, "com.mna.port.IMobEffectLifecycle")

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    return changed


def port_tiles() -> int:
    changed = 0
    tile_dirs = [SRC / "com" / "mna" / "blocks" / "tileentities", SRC / "com" / "mna" / "api" / "blocks" / "tile"]
    for d in tile_dirs:
        if not d.exists():
            continue
        for f in d.rglob("*.java"):
            if f.name == "OwnerInformation.java":
                continue
            text = f.read_text(encoding="utf-8")
            orig = text
            touched = False

            # saveAdditional(CompoundTag x) -> saveAdditional(CompoundTag x, HolderLookup.Provider pRegistries)
            if re.search(r"(public|protected)\s+void\s+saveAdditional\(\s*CompoundTag\s+\w+\s*\)", text):
                text = re.sub(
                    r"((?:public|protected)\s+void\s+saveAdditional\(\s*CompoundTag\s+\w+)\s*\)",
                    r"\1, HolderLookup.Provider pRegistries)",
                    text,
                )
                text = re.sub(
                    r"super\.saveAdditional\(\s*([^,)]+?)\s*\);",
                    r"super.saveAdditional(\1, pRegistries);",
                    text,
                )
                touched = True

            # load(CompoundTag x) -> loadAdditional(CompoundTag x, HolderLookup.Provider pRegistries)
            if re.search(r"(public|protected)\s+void\s+load\(\s*CompoundTag\s+\w+\s*\)", text):
                text = re.sub(
                    r"((?:public|protected)\s+void\s+)load\(\s*(CompoundTag\s+\w+)\s*\)",
                    r"protected void loadAdditional(\2, HolderLookup.Provider pRegistries)",
                    text,
                )
                text = re.sub(
                    r"super\.load\(\s*([^,)]+?)\s*\);",
                    r"super.loadAdditional(\1, pRegistries);",
                    text,
                )
                touched = True

            # getUpdateTag() -> getUpdateTag(HolderLookup.Provider pRegistries)
            if re.search(r"public\s+CompoundTag\s+getUpdateTag\(\s*\)", text):
                text = re.sub(
                    r"public\s+CompoundTag\s+getUpdateTag\(\s*\)",
                    r"public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries)",
                    text,
                )
                text = re.sub(
                    r"super\.getUpdateTag\(\s*\)",
                    r"super.getUpdateTag(pRegistries)",
                    text,
                )
                touched = True

            if touched:
                text = add_import(text, "net.minecraft.core.HolderLookup")
            if text != orig:
                f.write_text(text, encoding="utf-8")
                changed += 1
    return changed


def main():
    shutil.copy2(
        ROOT / "shim" / "com" / "mna" / "port" / "IMobEffectLifecycle.java",
        SRC / "com" / "mna" / "port" / "IMobEffectLifecycle.java",
    )
    e = port_effects()
    t = port_tiles()
    print(f"effects: {e} files, tiles: {t} files")


if __name__ == "__main__":
    main()
