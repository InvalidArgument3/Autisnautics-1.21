"""Fix the remaining network messages and misc API migration leftovers.

* Item stacks on the wire go through `ItemStack.OPTIONAL_STREAM_CODEC`, which needs a
  `RegistryFriendlyByteBuf`, not a plain `FriendlyByteBuf`.
* `MerchantOffers.createFromStream/writeToStream` are `MerchantOffers.STREAM_CODEC` now.
* `NeoForge.EVENT_BUS.post(event)` returns the event, so cancellation is `event.isCanceled()`.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

RFBB = "net.minecraft.network.RegistryFriendlyByteBuf"


def fix(path, fn):
    if not path.exists():
        return False
    text = path.read_text(encoding="utf-8")
    new = fn(text)
    if new != text:
        path.write_text(new, encoding="utf-8")
        return True
    return False


def main():
    changed = []

    # Item stacks on the wire need the registry-aware buffer.
    def stacks(text):
        text = text.replace("ItemStack.OPTIONAL_STREAM_COD.decode((%s) buf)" % RFBB,
                            "ItemStack.OPTIONAL_STREAM_CODEC.decode((%s) buf)" % RFBB)
        text = re.sub(r"(\w+)\.add\(buf\.readItem\(\)\)",
                      r"\1.add(ItemStack.OPTIONAL_STREAM_CODEC.decode((%s) buf))" % RFBB, text)
        text = text.replace("buf.writeItem(msg._roteInventory.get(i))",
                            "ItemStack.OPTIONAL_STREAM_CODEC.encode((%s) buf, msg._roteInventory.get(i))" % RFBB)
        text = text.replace("buf.writeItem(", "ItemStack.OPTIONAL_STREAM_CODEC.encode((%s) buf, " % RFBB)
        return text

    for name in ("MagicSyncMessageToClient", "RoteSpellsSyncMessageToServer"):
        for p in SRC.rglob(name + ".java"):
            if fix(p, stacks):
                changed.append(str(p.relative_to(SRC)))

    # Merchant offers
    def offers(text):
        text = text.replace("msg.offers = MerchantOffers.createFromStream(buf)",
                            "msg.offers = MerchantOffers.STREAM_CODEC.decode((%s) buf)" % RFBB)
        text = text.replace("message.offers.writeToStream(buf)",
                            "MerchantOffers.STREAM_CODEC.encode((%s) buf, message.offers)" % RFBB)
        return text

    for p in SRC.rglob("WanderingWizardInventoryMessage.java"):
        if fix(p, offers):
            changed.append(str(p.relative_to(SRC)))

    # Event bus post -> isCanceled
    def cancel(text):
        text = re.sub(r"!(?:NeoForge|net\.neoforged\.neoforge\.common\.NeoForge)\.EVENT_BUS\.post\((\w+)\)",
                      r"\1.isCanceled()", text)
        text = re.sub(r"\((?:boolean)\)\s*(?:NeoForge|net\.neoforged\.neoforge\.common\.NeoForge)\.EVENT_BUS\.post\((\w+)\)",
                      r"\1.isCanceled()", text)
        return text

    for p in SRC.rglob("*.java"):
        if fix(p, cancel):
            changed.append(str(p.relative_to(SRC)))

    # byKey(...).orElse(null).map(...) had the wrong order
    def recipe_map(text):
        return re.sub(r"\.byKey\((.*?)\)\.orElse\(null\)\.map\(net\.minecraft\.world\.item\.crafting\.RecipeHolder::value\)",
                      r".byKey(\1).map(net.minecraft.world.item.crafting.RecipeHolder::value).orElse(null)", text)

    for p in SRC.rglob("*.java"):
        if fix(p, recipe_map):
            changed.append(str(p.relative_to(SRC)))

    print(f"{len(changed)} files changed")
    for c in changed:
        print("  " + c)


if __name__ == "__main__":
    main()
