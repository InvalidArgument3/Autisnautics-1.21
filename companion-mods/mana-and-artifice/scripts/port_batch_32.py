"""The very last compile errors."""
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

    # ClientAdvancements.Listener now reports holders
    edit("ClientProxy.java", lambda t: t.replace(
        "    @Override\n    @Override\n    public void onPlaySound",
        "    @Override\n    public void onPlaySound"))

    # the enchantment is captured by a lambda, so capture it in an effectively-final local
    edit("SpellAdjusters.java", lambda t: t.replace(
        "                    context.spell.iterateComponents(c -> {\n"
        "                        if (c.getContainedAttributes().contains(me.boost)) {\n"
        "                            for (int ix = 0; ix < steps; ix++) {\n"
        "                                c.stepUpIgnoreMax(me.boost);\n"
        "                            }\n"
        "                        }\n"
        "                    });",
        "                    final EnchantmentHolder lambdaEnchant = me;\n"
        "                    final int lambdaSteps = steps;\n"
        "                    context.spell.iterateComponents(c -> {\n"
        "                        if (c.getContainedAttributes().contains(lambdaEnchant.boost)) {\n"
        "                            for (int ix = 0; ix < lambdaSteps; ix++) {\n"
        "                                c.stepUpIgnoreMax(lambdaEnchant.boost);\n"
        "                            }\n"
        "                        }\n"
        "                    });"))

    # ghost-preview buffers are a MultiBufferSource now
    edit("MultiblockRenderer.java", lambda t: re.sub(
        r"private static (?:MultiBufferSource\.)?BufferSource buffers;",
        "private static net.minecraft.client.renderer.MultiBufferSource buffers;", t))

    print("done")


if __name__ == "__main__":
    main()
