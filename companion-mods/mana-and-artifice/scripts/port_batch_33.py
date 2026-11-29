"""Close the last three compile errors."""
import re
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

    edit("SpellAdjusters.java", lambda t: t
         .replace("final EnchantmentHolder lambdaEnchant = me;", "final var lambdaEnchant = me;"))

    # ClientAdvancements.Listener talks about nodes and holders now
    edit("ClientProxy.java", lambda t: t
         .replace("public void onSelectedTabChanged(Advancement pAdvancement) {",
                  "public void onSelectedTabChanged(net.minecraft.advancements.AdvancementHolder pAdvancement) {")
         .replace("public void onUpdateAdvancementProgress(Advancement pAdvancement, AdvancementProgress pProgress) {",
                  "public void onUpdateAdvancementProgress(net.minecraft.advancements.AdvancementNode pAdvancement, AdvancementProgress pProgress) {"))

    edit("MultiblockRenderer.java", lambda t: t
         .replace("private static BufferSource buffers = null;",
                  "private static MultiBufferSource buffers = null;"))

    print("done")


if __name__ == "__main__":
    main()
