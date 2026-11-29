"""Fix the shim-restore fallout: duplicate Opt.filter, Enchants.getHolder overloads, ItemHelper.save."""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHIM = ROOT / "shim" / "com" / "mna" / "port"

FILTER = '''    public Opt<T> filter(java.util.function.Predicate<? super T> predicate) {
        return value != null && predicate.test(value) ? this : empty();
    }

'''


def main():
    opt = SHIM / "capabilities" / "Opt.java"
    text = opt.read_text(encoding="utf-8")
    if text.count("public Opt<T> filter(") > 1:
        # drop the copy this session added (the first occurrence keeps the class compiling)
        text = text.replace(FILTER, "", 1)
        opt.write_text(text, encoding="utf-8")
        print("dropped duplicate Opt.filter")

    ench = SHIM / "Enchants.java"
    text = ench.read_text(encoding="utf-8")
    if "getHolder(ResourceLocation" not in text:
        text = text.replace(
            "    public static Holder<Enchantment> getHolder(ResourceKey<Enchantment> key) {\n        return holder(key);\n    }",
            "    public static Holder<Enchantment> getHolder(ResourceLocation id) {\n"
            "        return holder(ResourceKey.create(Registries.ENCHANTMENT, id));\n    }\n\n"
            "    public static Holder<Enchantment> getHolder(ResourceKey<Enchantment> key) {\n"
            "        return holder(key);\n    }")
        ench.write_text(text, encoding="utf-8")
        print("added Enchants.getHolder(ResourceLocation)")

    helper = SHIM / "ItemHelper.java"
    text = helper.read_text(encoding="utf-8")
    if "public static void save(" not in text:
        save = '''
    /** 1.21.1 saves an item stack with a registry provider; this keeps the old (stack, tag) shape. */
    public static void save(ItemStack stack, net.minecraft.nbt.CompoundTag tag) {
        if (stack.isEmpty()) {
            return;
        }
        tag.put("Item", stack.saveOptional(net.minecraft.core.RegistryAccess.EMPTY));
    }
'''
        idx = text.rstrip().rfind("}")
        text = text[:idx] + save + text[idx:]
        helper.write_text(text, encoding="utf-8")
        print("added ItemHelper.save")


if __name__ == "__main__":
    main()
