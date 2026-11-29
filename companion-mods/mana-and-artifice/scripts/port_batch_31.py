"""Close out the last compile errors."""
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

    # SoundEventListener#onPlaySound gained a range/pitch float
    edit("ClientProxy.java", lambda t: t.replace(
        "public void onPlaySound(SoundInstance inst, WeighedSoundEvents weight) {",
        "public void onPlaySound(SoundInstance inst, WeighedSoundEvents weight, float range) {"))

    # MultiBufferSource import for the ghost-preview stub
    edit("MultiblockRenderer.java", lambda t: t.replace(
        "import net.minecraft.client.renderer.RenderType;",
        "import net.minecraft.client.renderer.MultiBufferSource;\nimport net.minecraft.client.renderer.RenderType;", 1))

    # MerchantOffer takes Optional<ItemCost> for the second slot
    edit("RandomTradeBuilder.java", lambda t: t.replace(
        "new net.minecraft.world.item.trading.ItemCost(this.price2.apply(rnd).getItem(), this.price2.apply(rnd).getCount()),",
        "java.util.Optional.of(new net.minecraft.world.item.trading.ItemCost(this.price2.apply(rnd).getItem(), this.price2.apply(rnd).getCount())),"))

    print("done")


if __name__ == "__main__":
    main()
