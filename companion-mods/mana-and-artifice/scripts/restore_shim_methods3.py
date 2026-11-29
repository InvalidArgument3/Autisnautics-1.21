"""Apply the last shim-level fixes that only existed in the port tree."""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHIM = ROOT / "shim" / "com" / "mna" / "port"


def main():
    lazy = SHIM / "NonNullLazy.java"
    text = lazy.read_text(encoding="utf-8")
    if "Lazy.of((Supplier<T>) supplier)" not in text:
        text = text.replace("this.delegate = Lazy.of(supplier);",
                            "@SuppressWarnings(\"unchecked\")\n        Lazy<T> l = Lazy.of((Supplier<T>) supplier);\n        this.delegate = l;")
        lazy.write_text(text, encoding="utf-8")
        print("NonNullLazy cast restored")

    tier = SHIM / "TierSorting.java"
    text = tier.read_text(encoding="utf-8")
    if "getIncorrectBlocksForDrops()" not in text:
        text = text.replace("return !state.is(tier.getTag());",
                            "return !state.is(tier.getIncorrectBlocksForDrops());")
        tier.write_text(text, encoding="utf-8")
        print("TierSorting uses getIncorrectBlocksForDrops")

    ench = SHIM / "Enchants.java"
    text = ench.read_text(encoding="utf-8")
    if "public static int level" not in text:
        text = text.rstrip()
        idx = text.rfind("}")
        text = text[:idx] + '''
    /** Enchantment level on a stack, by key. */
    public static int level(net.minecraft.world.item.ItemStack stack, ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = holder(key);
        return holder == null ? 0 : stack.getEnchantmentLevel(holder);
    }
''' + text[idx:] + "\n"
        ench.write_text(text, encoding="utf-8")
        print("Enchants.level helper added")


if __name__ == "__main__":
    main()
