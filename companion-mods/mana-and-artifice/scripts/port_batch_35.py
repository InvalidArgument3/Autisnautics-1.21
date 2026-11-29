"""Last two: the advancement listener's node types and the progress comparison."""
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

    edit("ClientProxy.java", lambda t: t
         .replace("public void onAddAdvancementRoot(Advancement pAdvancement) {",
                  "public void onAddAdvancementRoot(net.minecraft.advancements.AdvancementNode pAdvancement) {")
         .replace("this.queryAdvancement = node == null ? null : node.holder().value();",
                  "this.queryAdvancement = node;")
         .replace("private Advancement queryAdvancement = null;",
                  "private net.minecraft.advancements.AdvancementNode queryAdvancement = null;")
         .replace("if (this.queryAdvancement == null) {", "if (this.queryAdvancement == null) {"))

    print("done")


if __name__ == "__main__":
    main()
