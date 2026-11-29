"""Batch 12 of 1.21.1 ports:
1. SimpleWaterloggedBlock#canPlaceLiquid(@Nullable Player, BlockGetter, BlockPos, BlockState, Fluid)
2. DyeableArmorItem -> ArmorItem + DataComponents.DYED_COLOR
3. ItemPredicate.fromJson(elem) -> ItemPredicate.CODEC.parse(JsonOps.INSTANCE, elem)
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        # 1. canPlaceLiquid
        if "canPlaceLiquid(" in text:
            text = re.sub(
                r"public boolean canPlaceLiquid\(\s*BlockGetter\s+(\w+)\s*,\s*BlockPos\s+(\w+)\s*,\s*BlockState\s+(\w+)\s*,\s*Fluid\s+(\w+)\s*\)",
                r"public boolean canPlaceLiquid(@javax.annotation.Nullable net.minecraft.world.entity.player.Player player, BlockGetter \1, BlockPos \2, BlockState \3, Fluid \4)",
                text,
            )
            text = re.sub(
                r"(SimpleWaterloggedBlock\.super|super)\.canPlaceLiquid\(\s*(\w+)\s*,\s*(\w+)\s*,\s*(\w+)\s*,\s*(\w+)\s*\)",
                r"\1.canPlaceLiquid(player, \2, \3, \4, \5)",
                text,
            )
            if f.name == "FluidJug.java":
                text = text.replace(
                    ".canPlaceLiquid(worldIn, posIn, blockstate, myFluid.getFluid())",
                    ".canPlaceLiquid(null, worldIn, posIn, blockstate, myFluid.getFluid())",
                )

        # 2. DyeableArmorItem
        if "DyeableArmorItem" in text:
            text = re.sub(r"import net\.minecraft\.world\.item\.DyeableArmorItem;\s*\n", "", text)
            text = re.sub(r"\bextends DyeableArmorItem\b", "extends ArmorItem", text)
            if f.name == "BrokenMageArmor.java":
                text = text.replace(
                    "if (other.getItem() instanceof DyeableArmorItem) {\r\n                ((DyeableArmorItem)other.getItem()).setColor(outputStack, ((DyeableArmorItem)other.getItem()).getColor(other));\r\n            }",
                    "if (other.has(net.minecraft.core.component.DataComponents.DYED_COLOR)) {\n                outputStack.set(net.minecraft.core.component.DataComponents.DYED_COLOR, other.get(net.minecraft.core.component.DataComponents.DYED_COLOR));\n            }",
                )
                text = text.replace(
                    "if (other.getItem() instanceof DyeableArmorItem) {\n                ((DyeableArmorItem)other.getItem()).setColor(outputStack, ((DyeableArmorItem)other.getItem()).getColor(other));\n            }",
                    "if (other.has(net.minecraft.core.component.DataComponents.DYED_COLOR)) {\n                outputStack.set(net.minecraft.core.component.DataComponents.DYED_COLOR, other.get(net.minecraft.core.component.DataComponents.DYED_COLOR));\n            }",
                )

        # 3. ItemPredicate.fromJson(...)
        if "ItemPredicate.fromJson(" in text:
            text = re.sub(
                r"ItemPredicate\.fromJson\(([^;]+)\);",
                r"ItemPredicate.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, \1).result().orElseGet(() -> ItemPredicate.Builder.item().build());",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
