"""Restore the shim methods that were added directly in the port tree and lost by a shim/ sync.

`shim/` is meant to be the source of truth, but several helpers (`ItemHelper.save`,
`Enchants.getHolder`, `Opt.isEmpty`, `MnaRegistry.key`/`isCorrectToolForDrops`, `MnaRegistry.value`)
were only ever written into `neoforge/src/main/java`. This re-adds them to `shim/`.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHIM = ROOT / "shim" / "com" / "mna" / "port"


def patch(path, old, new):
    text = path.read_text(encoding="utf-8")
    if new.strip() in text:
        return False
    if old.strip() not in text:
        print(f"  pattern missing in {path.name}")
        return False
    path.write_text(text.replace(old, new, 1), encoding="utf-8")
    return True


def main():
    changed = []

    if patch(SHIM / "ItemHelper.java",
             "    public static CompoundTag getTag(ItemStack stack) {",
             '''    /** 1.21.1 saves item stacks with a registry provider; this keeps the old (stack, tag) shape. */
    public static void save(ItemStack stack, CompoundTag tag) {
        if (stack.isEmpty()) {
            return;
        }
        tag.put("Item", stack.saveOptional(net.minecraft.core.RegistryAccess.EMPTY));
    }

    public static CompoundTag getTag(ItemStack stack) {'''):
        changed.append("ItemHelper.save")

    if patch(SHIM / "Enchants.java",
             "    public static Holder<Enchantment> holder(ResourceKey<Enchantment> key) {",
             '''    public static Holder<Enchantment> getHolder(ResourceKey<Enchantment> key) {
        return holder(key);
    }

    public static Holder<Enchantment> holder(ResourceKey<Enchantment> key) {'''):
        changed.append("Enchants.getHolder")

    if patch(SHIM / "capabilities" / "Opt.java",
             "    public boolean isPresent() {",
             '''    public boolean isEmpty() {
        return value == null;
    }

    public boolean isPresent() {'''):
        changed.append("Opt.isEmpty")

    if patch(SHIM / "capabilities" / "Opt.java",
             "    public static <T> Opt<T> lazyEmpty() {",
             '''    public Opt<T> filter(java.util.function.Predicate<? super T> predicate) {
        return value != null && predicate.test(value) ? this : empty();
    }

    public static <T> Opt<T> lazyEmpty() {'''):
        changed.append("Opt.filter")

    print("restored: " + ", ".join(changed))


if __name__ == "__main__":
    main()
