"""Last of the compile errors: proxy duplicate, trade builder imports, GUI-layer event accessors."""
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

    # the interface method already exists; drop the duplicate the batch inserted
    edit("ClientProxy.java", lambda t: t.replace(
        "    @Override\n    @Override\n    public void onPlaySound(net.minecraft.client.resources.sounds.SoundInstance sound,\n"
        "                            net.minecraft.client.sounds.WeighedSoundEvents soundEvents) {\n    }\n\n",
        ""))

    # ItemCost needs a type the record accepts
    edit("RandomTradeBuilder.java", lambda t: t.replace(
        "new ItemCost(this.price.apply(rnd).getItem(), this.price.apply(rnd).getCount())",
        "new net.minecraft.world.item.trading.ItemCost(this.price.apply(rnd).getItem(), this.price.apply(rnd).getCount())"
    ).replace(
        "new ItemCost(this.price2.apply(rnd).getItem(), this.price2.apply(rnd).getCount())",
        "new net.minecraft.world.item.trading.ItemCost(this.price2.apply(rnd).getItem(), this.price2.apply(rnd).getCount())"))

    # 1.21.1 GUI layer events expose a DeltaTracker and the graphics, not the window
    edit("MultiblockRenderer.java", lambda t: t
         .replace("float animTime = timeComplete + (timeComplete == 0 ? 0.0F : event.getPartialTick());",
                  "float animTime = timeComplete + (timeComplete == 0 ? 0.0F : event.getPartialTick().getGameTimeDeltaPartialTick(true));")
         .replace("int x = event.getWindow().getGuiScaledWidth() / 2;",
                  "int x = Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2;"))

    print("done")


if __name__ == "__main__":
    main()
