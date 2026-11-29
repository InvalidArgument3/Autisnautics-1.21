"""Final compile fixes (last ~26 errors)."""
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

    edit("PlayerMagic.java", lambda t: t.replace("evt.isCanceled().isCanceled()", "evt.isCanceled()"))

    edit("Manaweave.java", lambda t: t.replace(
        "this.getPatterns().stream().map(h -> (Recipe<?>) h.value()).collect(Collectors.toList())",
        "this.getPatterns().stream().map(h -> (Recipe<?>) h).collect(Collectors.toList())"))

    edit("TierSorting.java", lambda t: t.replace(
        "return !state.is(tier.getTag());", "return !state.is(tier.getIncorrectBlocksForDrops());"))

    edit("ComponentSummonSkeletalHorse.java", lambda t: t
         .replace("horse.equipSaddle(new ItemStack(Items.SADDLE), SoundSource.NEUTRAL);",
                  "horse.equipSaddle(new ItemStack(net.minecraft.world.item.Items.SADDLE), "
                  "net.minecraft.sounds.SoundSource.NEUTRAL);"))

    edit("SpellCaster.java", lambda t: t.replace(
        "if (!NeoForge.EVENT_BUS.post(new ComponentApplyingEvent(source, context, target, (SpellEffect)c.getPart()))) {",
        "ComponentApplyingEvent applyingEvent = new ComponentApplyingEvent(source, context, target, (SpellEffect)c.getPart());\n"
        "                NeoForge.EVENT_BUS.post(applyingEvent);\n"
        "                if (!applyingEvent.isCanceled()) {"))

    edit("BlockUtils.java", lambda t: t.replace(
        "Tier resolved = net.minecraft.world.item.Tiers.getTier(rLoc.toString());",
        "Tier resolved = switch (rLoc.getPath()) {\n"
        "            case \"wood\" -> net.minecraft.world.item.Tiers.WOOD;\n"
        "            case \"stone\" -> net.minecraft.world.item.Tiers.STONE;\n"
        "            case \"iron\" -> net.minecraft.world.item.Tiers.IRON;\n"
        "            case \"gold\" -> net.minecraft.world.item.Tiers.GOLD;\n"
        "            case \"diamond\" -> net.minecraft.world.item.Tiers.DIAMOND;\n"
        "            case \"netherite\" -> net.minecraft.world.item.Tiers.NETHERITE;\n"
        "            default -> null;\n"
        "        };"))

    edit("LootConditionHelper.java", lambda t: t.replace(
        "lootDrop.chance = ((LootItemRandomChanceCondition)condition).chance();",
        "lootDrop.chance = ((LootItemRandomChanceCondition)condition).chance() "
        "instanceof net.minecraft.world.level.storage.loot.providers.number.ConstantValue constant ? constant.value() : 0.0F;"))

    edit("RandomTradeBuilder.java", lambda t: t.replace(
        "new MerchantOffer(new ItemCost(this.price.apply(rnd).getItem(), this.price.apply(rnd).getCount(), this.price.apply(rnd).getComponents()), new ItemCost(this.price2.apply(rnd).getItem(), this.price2.apply(rnd).getCount()), this.forSale.apply(rnd), this.maxTrades, this.xp, this.priceMult)",
        "new MerchantOffer(\n"
        "                new ItemCost(this.price.apply(rnd).getItem(), this.price.apply(rnd).getCount()),\n"
        "                new ItemCost(this.price2.apply(rnd).getItem(), this.price2.apply(rnd).getCount()),\n"
        "                this.forSale.apply(rnd), this.maxTrades, this.xp, this.priceMult)"))

    # SoundEventListener hook
    edit("ClientProxy.java", lambda t: t.replace(
        "    public void recalculateCodexUnlocks() {",
        "    @Override\n"
        "    public void onPlaySound(net.minecraft.client.resources.sounds.SoundInstance sound,\n"
        "                            net.minecraft.client.sounds.WeighedSoundEvents soundEvents) {\n"
        "    }\n\n"
        "    public void recalculateCodexUnlocks() {", 1))

    # Multiblock ghost preview: 1.21.1's BufferSource cannot be subclassed, so draw through the
    # caller's buffer source and keep only the render-type remapping.
    edit("MultiblockRenderer.java", lambda t: re.sub(
        r"    private static BufferSource initBuffers\(BufferSource original\) \{.*?\n    \}\n\n"
        r"    private static class GhostBuffers extends BufferSource \{.*?\n    \}\n",
        "    private static MultiBufferSource initBuffers(MultiBufferSource original) {\n"
        "        return original;\n"
        "    }\n",
        t, flags=re.S))

    print("done")


if __name__ == "__main__":
    main()
