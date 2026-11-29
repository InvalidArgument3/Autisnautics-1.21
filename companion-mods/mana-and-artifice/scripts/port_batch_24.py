from pathlib import Path
import re

ROOT = Path(r"U:\Games-NVME\Prism Launcher\instances\Autisnautics 1.21\minecraft\port\mana-and-artifice\neoforge\src\main\java\com\mna")

changed = []

for p in (ROOT / "recipes").rglob("*.java"):
    txt = p.read_text(encoding="utf-8")
    orig = txt
    txt = txt.replace("import net.minecraft.world.inventory.CraftingContainer;", "import net.minecraft.world.item.crafting.CraftingInput;")
    txt = re.sub(r"\bmatches\(CraftingContainer\b", "matches(CraftingInput", txt)
    txt = re.sub(r"\bassemble\(CraftingContainer\b", "assemble(CraftingInput", txt)
    txt = re.sub(r"assemble\((CraftingInput\s+\w+\s*),\s*RegistryAccess\s+", r"assemble(\1, net.minecraft.core.HolderLookup.Provider ", txt)
    # Check getContainerSize() on CraftingInput param if any
    txt = re.sub(r"\b(inv|pContainer)\.getContainerSize\(\)", r"\1.size()", txt)
    if txt != orig:
        p.write_text(txt, encoding="utf-8")
        changed.append(p.name)

for rel in [
    "blocks/tileentities/wizard_lab/EldrinFumeTile.java",
    "blocks/tileentities/RuneForgeTile.java",
    "recipes/manaweaving/ManaweavingPatternHelper.java",
]:
    p = ROOT / rel
    if p.exists():
        txt = p.read_text(encoding="utf-8")
        orig = txt
        txt = txt.replace("ContainerTools.createTemporaryContainer(", "ContainerTools.createTemporaryInput(")
        txt = txt.replace("CraftingContainer inv = ContainerTools.createTemporaryInput(", "net.minecraft.world.item.crafting.CraftingInput inv = ContainerTools.createTemporaryInput(")
        if txt != orig:
            p.write_text(txt, encoding="utf-8")
            changed.append(p.name)

print(f"Updated {len(changed)} files: {', '.join(changed)}")
