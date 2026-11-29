"""Add the MnaRegistry helpers the port tree relies on (key(), entrySet()) and widen the button field."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHIM = ROOT / "shim" / "com" / "mna" / "port"


def main():
    reg = SHIM / "MnaRegistry.java"
    text = reg.read_text(encoding="utf-8")
    if "public ResourceKey<? extends Registry<T>> key()" not in text:
        text = text.replace(
            "    public Registry<T> unwrap() {",
            '''    /** The registry's own key, needed by RegisterEvent based custom-registry setup. */
    public ResourceKey<? extends Registry<T>> key() {
        Registry<T> backing = this.registry.get();
        return backing == null ? null : backing.key();
    }

    /** id -> value view, used by the faction and construct-task iterators. */
    public java.util.Set<java.util.Map.Entry<ResourceKey<T>, T>> entrySet() {
        Registry<T> backing = this.registry.get();
        if (backing == null) {
            return java.util.Set.of();
        }
        return backing.entrySet();
    }

    public Registry<T> unwrap() {''')
        text = text.replace("import net.minecraft.resources.ResourceLocation;",
                            "import net.minecraft.resources.ResourceKey;\nimport net.minecraft.resources.ResourceLocation;")
        reg.write_text(text, encoding="utf-8")
        print("added MnaRegistry.key()/entrySet()")

    button = SHIM / "SheetImageButton.java"
    text = button.read_text(encoding="utf-8")
    if "protected final ResourceLocation texture;" not in text:
        text = text.replace("private final ResourceLocation texture;", "protected final ResourceLocation texture;")
        button.write_text(text, encoding="utf-8")
        print("widened SheetImageButton.texture to protected")


if __name__ == "__main__":
    main()
