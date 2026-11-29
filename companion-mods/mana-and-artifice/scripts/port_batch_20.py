"""Batch 20 of 1.21.1 ports:
1. RunicAnvilTile: Connection net -> Connection conn (avoid shadowing net.minecraft)
2. Remaining 1-arg NbtUtils.readBlockPos(x.getCompound(k)) -> NbtUtils.readBlockPos(x, k).orElse(...)
3. Mob#finalizeSpawn 5-arg -> 4-arg (drop CompoundTag)
4. BrewingInit: RegisterBrewingRecipesEvent on Bus.GAME + event.getBuilder().addRecipe(...)
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if f.name == "RunicAnvilTile.java":
            text = text.replace(
                "public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {",
                "public void onDataPacket(Connection conn, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {",
            )
            text = text.replace("net.minecraft.core.RegistryAccess.EMPTY", "registries")

        if "NbtUtils.readBlockPos(" in text:
            text = re.sub(
                r"NbtUtils\.readBlockPos\(\s*([^)]+?)\.getCompound\(([^)]+?)\)\s*\)",
                r"NbtUtils.readBlockPos(\1, \2).orElse(net.minecraft.core.BlockPos.ZERO)",
                text,
            )
            text = re.sub(
                r"NbtUtils\.readBlockPos\(\s*\(CompoundTag\)nbt\.get\(\"offset\"\)\s*\)",
                r'NbtUtils.readBlockPos(nbt, "offset").orElse(net.minecraft.core.BlockPos.ZERO)',
                text,
            )

        if "finalizeSpawn(" in text:
            text = re.sub(
                r"finalizeSpawn\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*(?:CompoundTag\s+\w+|\(CompoundTag\)null)\s*\)",
                r"finalizeSpawn(\1, \2, \3, \4)",
                text,
                flags=re.DOTALL,
            )

        if f.name == "BrewingInit.java":
            text = text.replace("import net.neoforged.neoforge.common.brewing.BrewingRecipeRegistry;", "import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;")
            text = text.replace("import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;\n", "")
            text = text.replace("import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;\r\n", "")
            text = text.replace("@EventBusSubscriber(modid = \"mna\", bus = Bus.MOD)", "@EventBusSubscriber(modid = \"mna\", bus = Bus.GAME)")
            text = text.replace("public static void initBrewingRecipes(FMLCommonSetupEvent event) {", "public static void initBrewingRecipes(RegisterBrewingRecipesEvent event) {")
            text = text.replace("BrewingRecipeRegistry.addRecipe(", "event.getBuilder().addRecipe(")

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
