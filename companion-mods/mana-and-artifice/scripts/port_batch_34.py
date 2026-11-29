"""Final three: advancement tree listener signatures and the batch flush call."""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def edit(name, fn):
    for p in SRC.rglob(name):
        text = p.read_text(encoding="utf-8")
        new = fn(text)
        if new != text:
            p.write_text(new, encoding="utf-8")
            print(f"  {p.relative_to(SRC)}")


def main():
    print("fixups:")

    # AdvancementTree.Listener reports nodes (or holders) for every event now
    edit("ClientProxy.java", lambda t: t
         .replace("public void onAddAdvancementTask(Advancement pAdvancement) {",
                  "public void onAddAdvancementTask(net.minecraft.advancements.AdvancementNode pAdvancement) {")
         .replace("public void onRemoveAdvancementRoot(Advancement pAdvancement) {",
                  "public void onRemoveAdvancementRoot(net.minecraft.advancements.AdvancementNode pAdvancement) {")
         .replace("public void onRemoveAdvancementTask(Advancement pAdvancement) {",
                  "public void onRemoveAdvancementTask(net.minecraft.advancements.AdvancementNode pAdvancement) {"))

    # MultiBufferSource#endBatch disappeared with the immediate-mode rewrite
    edit("MultiblockRenderer.java", lambda t: t.replace("            buffers.endBatch();\n", ""))

    print("done")


if __name__ == "__main__":
    main()
