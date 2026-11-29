"""Batch 4 of 1.21.1 ports:
1. super.handleUpdateTag(registries, tag) -> super.handleUpdateTag(tag, registries)
   and this.load(tag) inside handleUpdateTag -> this.loadAdditional(tag, registries)
2. ItemStack.isSameItemSameTags -> ItemStack.isSameItemSameComponents
3. NeoForgeMod.BLOCK_REACH.get() -> Attributes.BLOCK_INTERACTION_RANGE
4. DamageEventHandler: LivingHurtEvent -> LivingIncomingDamageEvent;
   LivingDamageEvent.Pre methods use getNewDamage()/setNewDamage()
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        # 1. handleUpdateTag arg order + this.load inside handleUpdateTag
        text = re.sub(
            r"super\.handleUpdateTag\(\s*registries\s*,\s*(\w+)\s*\);",
            r"super.handleUpdateTag(\1, registries);",
            text,
        )
        text = re.sub(
            r"(public\s+void\s+handleUpdateTag\(\s*CompoundTag\s+(\w+)\s*,\s*HolderLookup\.Provider\s+registries\s*\)\s*\{\s*)this\.load\(\2\);",
            r"\1this.loadAdditional(\2, registries);",
            text,
        )

        # 2. ItemStack.isSameItemSameTags -> ItemStack.isSameItemSameComponents
        text = re.sub(r"\bisSameItemSameTags\b", "isSameItemSameComponents", text)

        # 3. NeoForgeMod.BLOCK_REACH.get() -> Attributes.BLOCK_INTERACTION_RANGE
        text = re.sub(
            r"NeoForgeMod\.BLOCK_REACH\.get\(\)",
            "net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE",
            text,
        )
        text = re.sub(
            r"NeoForgeMod\.BLOCK_REACH\b",
            "net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE",
            text,
        )

        # 4. DamageEventHandler
        if f.name == "DamageEventHandler.java":
            text = text.replace(
                "import net.neoforged.neoforge.event.entity.living.LivingHurtEvent;",
                "import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;",
            )
            text = text.replace("LivingHurtEvent event", "LivingIncomingDamageEvent event")
            # Inside onLivingDamage and onLivingDamage_Insight (both take LivingDamageEvent.Pre),
            # replace event.getAmount() / event.setAmount( with event.getNewDamage() / event.setNewDamage(
            parts = text.split("public static void onLivingDamage")
            if len(parts) > 1:
                new_parts = [parts[0]]
                for p in parts[1:]:
                    # Stop at next @SubscribeEvent or end of method
                    idx = p.find("@SubscribeEvent")
                    if idx == -1:
                        head, tail = p, ""
                    else:
                        head, tail = p[:idx], p[idx:]
                    head = head.replace("event.getAmount()", "event.getNewDamage()")
                    head = head.replace("event.setAmount(", "event.setNewDamage(")
                    new_parts.append(head + tail)
                text = "public static void onLivingDamage".join(new_parts)

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
