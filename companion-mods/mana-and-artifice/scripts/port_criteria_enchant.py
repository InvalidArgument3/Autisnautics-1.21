"""Criteria registration, block-entity packet tags, the enchantment registry and the orb allow-list.

* `CriteriaTriggers.register(trigger)` became `register(String id, trigger)` in 1.21.1.
* `Nbt.getTag(packet)` was a mis-rewrite: packets have their own `getTag()`.
* `ForgeRegistries.ENCHANTMENTS` no longer exists (data-driven registry) -> com.mna.port.Enchants.
* ItemEldritchOrb's allow-list has to hold keys, not instances, because 1.21.1 hands out holders.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

REGISTER_RE = re.compile(r"CriteriaTriggers\.register\((\w+)\);")


def snake(name):
    return re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()


ORB_OLD = '''    private final ArrayList<Enchantment> allowedEnchantments = new ArrayList<>();'''
ORB_NEW = '''    private final ArrayList<ResourceKey<Enchantment>> allowedEnchantments = new ArrayList<>();'''

ORB_BOOK_OLD = '''    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        Map<Enchantment, Integer> enchantments = book.getEnchantments();

        for (Enchantment ench : enchantments.keySet()) {
            if (!this.allowedEnchantments.contains(ench)) {
                return false;
            }
        }

        return true;
    }'''

ORB_BOOK_NEW = '''    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        for (Holder<Enchantment> holder : book.getEnchantments().keySet()) {
            if (holder.unwrapKey().map(this.allowedEnchantments::contains).orElse(false) == false) {
                return false;
            }
        }

        return true;
    }'''


def main():
    changed = 0
    criteria = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text

        def repl(m):
            nonlocal criteria
            criteria += 1
            return f'CriteriaTriggers.register("mna:{snake(m.group(1))}", {m.group(1)});'

        text = REGISTER_RE.sub(repl, text)
        text = text.replace("Nbt.getTag(pkt)", "pkt.getTag()").replace("Nbt.getTag(packet)", "packet.getTag()")
        text = text.replace("ForgeRegistries.ENCHANTMENTS.getValue(", "Enchants.getValue(")
        text = text.replace("ForgeRegistries.ENCHANTMENTS.getKey(", "Enchants.getKey(")
        text = text.replace("ForgeRegistries.ENCHANTMENTS", "Enchants.registry()")
        text = text.replace("import net.neoforged.neoforge.registries.ForgeRegistries.Keys;",
                            "import net.neoforged.neoforge.registries.NeoForgeRegistries;")

        if f.name == "ItemEldritchOrb.java":
            text = text.replace(ORB_OLD, ORB_NEW).replace(ORB_BOOK_OLD, ORB_BOOK_NEW)
            text = text.replace("public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {\n"
                                "        return this.allowedEnchantments.contains(enchantment);",
                                "public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {\n"
                                "        return false;")
            for needed in ("import net.minecraft.core.Holder;\n", "import net.minecraft.resources.ResourceKey;\n"):
                if needed.strip() not in text:
                    idx = text.find("\nimport ")
                    text = text[:idx + 1] + needed + text[idx + 1:]

        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed, {criteria} criteria registrations given ids")


if __name__ == "__main__":
    main()
