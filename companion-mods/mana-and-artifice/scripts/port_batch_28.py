"""Remaining 1.21.1 migrations (last ~30 unique compile errors).

Each block is one API change that the migration passes could not do textually:
* IShearable dropped the enchantment-level argument.
* MultiBufferSource is not subclassable any more; render types map through `RenderType`.
* MerchantOffer takes ItemCost.
* MinecraftServer#getAdvancements()/getLevel got renamed, advancements are holders.
* `Tier` no longer answers "is this block correct for me"; the block tag does.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def edit(name, fn):
    hits = list(SRC.rglob(name))
    for p in hits:
        text = p.read_text(encoding="utf-8")
        new = fn(text)
        if new != text:
            p.write_text(new, encoding="utf-8")
            print(f"  {p.relative_to(SRC)}")
    return bool(hits)


def main():
    print("fixups:")

    # IShearable: (player, item, level, pos) without the fortune level
    edit("ShearHelper.java", lambda t: t
         .replace("target.isShearable(heldItem, world, pos)",
                  "target.isShearable(player, heldItem, world, pos)")
         .replace("target.onSheared(player, heldItem, world, pos, enchantmentLevel)",
                  "target.onSheared(player, heldItem, world, pos)"))

    # ItemBookRenderer: putBulkData gained an alpha component
    edit("ItemBookRenderer.java", lambda t: t.replace(
        "putBulkData(matrixstack$entry, bakedquad, f, f1, f2, p_229112_5_, p_229112_6_)",
        "putBulkData(matrixstack$entry, bakedquad, f, f1, f2, 1.0F, p_229112_5_, p_229112_6_)"))

    # TierSorting: the tier's incorrect-for-drops block tag answers the question now
    edit("TierSorting.java", lambda t: t.replace(
        "return tier.isCorrectToolForDrops(state);",
        "return !state.is(tier.getTag());"))

    edit("NonNullLazy.java", lambda t: t.replace(
        "this.delegate = Lazy.of(supplier);",
        "this.delegate = Lazy.of((Supplier<T>) supplier);"))

    # EnchantmentUtils: ItemEnchantments answers levels directly
    edit("EnchantmentUtils.java", lambda t: t.replace(
        "Map<Enchantment, Integer> enchants = t.stack().getEnchantments();\n                fortune_level.add(enchants.getOrDefault(Enchantments.FORTUNE, 0));",
        "fortune_level.add(t.stack().getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.FORTUNE)));"))

    # Manaweave: patterns are recipe holders
    edit("Manaweave.java", lambda t: t.replace(
        "this.getPatterns().stream().map(r -> (Recipe)r).collect(Collectors.toList())",
        "this.getPatterns().stream().map(h -> (Recipe<?>) h.value()).collect(Collectors.toList())"))

    # ManaweavingPatternHelper: getRecipesFor returns holders
    edit("ManaweavingPatternHelper.java", lambda t: t.replace(
        "return world.getRecipeManager().getRecipesFor(RecipeInit.MANAWEAVING_PATTERN_TYPE.get(), ContainerTools.createTemporaryInput(ItemStack.EMPTY), world);",
        "return world.getRecipeManager()\n"
        "                .getRecipesFor(RecipeInit.MANAWEAVING_PATTERN_TYPE.get(), ContainerTools.createTemporaryInput(ItemStack.EMPTY), world)\n"
        "                .stream()\n"
        "                .map(holder -> holder.value())\n"
        "                .toList();"))

    # Crossbow: Monster#shootCrossbowProjectile is gone; fire the projectile directly
    edit("GreaterAnimus.java", lambda t: t.replace(
        "public void shootCrossbowProjectile(LivingEntity p_33275_, ItemStack p_33276_, Projectile p_33277_, float p_33278_) {\n"
        "        this.shootCrossbowProjectile(this, p_33275_, p_33277_, p_33278_, 1.6F);\n"
        "    }",
        "public void shootCrossbowProjectile(LivingEntity target, ItemStack stack, Projectile projectile, float velocity) {\n"
        "        if (projectile != null) {\n"
        "            double dx = target.getX() - this.getX();\n"
        "            double dy = target.getY(0.3333333333333333) - projectile.getY();\n"
        "            double dz = target.getZ() - this.getZ();\n"
        "            projectile.shoot(dx, dy, dz, velocity, 1.6F);\n"
        "        }\n"
        "    }"))

    # Saddles equip with an item stack and a sound source now
    edit("ComponentSummonSkeletalHorse.java", lambda t: t.replace(
        "horse.equipSaddle(null);",
        "horse.equipSaddle(new ItemStack(Items.SADDLE), SoundSource.NEUTRAL);"))

    # BreakEvent posts return the event, not a boolean
    edit("BlockUtils.java", lambda t: t
         .replace("return NeoForge.EVENT_BUS.post(new BreakEvent(world, pos, world.getBlockState(pos), playerEntity).isCanceled()) ? false : destroyBlockSilent(world, pos, dropBlock);",
                  "BreakEvent event = new BreakEvent(world, pos, world.getBlockState(pos), playerEntity);\n"
                  "        NeoForge.EVENT_BUS.post(event);\n"
                  "        return event.isCanceled() ? false : destroyBlockSilent(world, pos, dropBlock);")
         .replace("TierSorting.byName(rLoc)",
                  "net.minecraft.world.item.Tiers.getTier(rLoc.toString())"))

    # log4j Result is not the event Result
    edit("ForgeLoggerTweaker.java", lambda t: t.replace(
        "net.neoforged.bus.api.Event.Result.DENY : Result.NEUTRAL",
        "org.apache.logging.log4j.core.Filter.Result.DENY : org.apache.logging.log4j.core.Filter.Result.NEUTRAL"))

    # Loot condition accessors
    edit("LootConditionHelper.java", lambda t: t.replace(
        "((LootItemRandomChanceCondition)condition).probability",
        "((LootItemRandomChanceCondition)condition).chance()"))

    # NbtAccounter
    edit("NBTUtilities.java", lambda t: t.replace("NbtAccounter.UNLIMITED", "NbtAccounter.unlimitedHeap()"))

    # depth strider became an attribute
    edit("PossessionHelper.java", lambda t: t.replace(
        "float f7 = EnchantmentHelper.getDepthStrider(ent);",
        "float f7 = (float) ent.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.WATER_MOVEMENT_EFFICIENCY);"))

    # partial tick moved onto the timer
    edit("ClientProxy.java", lambda t: t.replace(
        "return Minecraft.getInstance().getPartialTick();",
        "return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);"))

    # advancements are holders
    edit("ServerProxy.java", lambda t: t
         .replace("Advancement advancement = sp.level().getServer().m_129889_().getAdvancement(advancementID);",
                  "net.minecraft.advancements.AdvancementHolder advancement = sp.level().getServer().getAdvancements().get(advancementID);")
         .replace("advancements.getOrStartProgress(advancement)", "advancements.getOrStartProgress(advancement)"))

    # MerchantOffer takes ItemCost for both slots
    edit("RandomTradeBuilder.java", lambda t: t.replace(
        "new MerchantOffer(this.price.apply(rnd), this.price2.apply(rnd), this.forSale.apply(rnd), this.maxTrades, this.xp, this.priceMult)",
        "new MerchantOffer(new ItemCost(this.price.apply(rnd).getItem(), this.price.apply(rnd).getCount(), this.price.apply(rnd).getComponents()), "
        "new ItemCost(this.price2.apply(rnd).getItem(), this.price2.apply(rnd).getCount()), "
        "this.forSale.apply(rnd), this.maxTrades, this.xp, this.priceMult)"))

    # Structure registry lookups
    edit("StructureUtils.java", lambda t: t.replace(
        "return registry.getKey((Structure)structure.get());",
        "return structure.unwrapKey().map(net.minecraft.resources.ResourceKey::location).orElse(null);"))

    # getLevel() replaced the obfuscated level accessor
    edit("TeleportHelper.java", lambda t: t.replace("server.m_129785_()", "server.getAllLevels()"))

    print("done")


if __name__ == "__main__":
    main()
