import re
from pathlib import Path

PATH = Path("neoforge/src/main/java/com/mna/advancements/CustomAdvancementTriggers.java")
text = PATH.read_text(encoding="utf-8")
text = re.sub(r"@EventBusSubscriber\([^)]*\)\s*\n", "", text)
text = text.replace("import net.neoforged.fml.common.EventBusSubscriber;\n", "")
text = text.replace("import net.neoforged.fml.common.EventBusSubscriber.Bus;\n", "")
PATH.write_text(text, encoding="utf-8")
print("dropped @EventBusSubscriber from CustomAdvancementTriggers")

# same situation for the loot conditions class if it lost its handler
MALOOT = Path("neoforge/src/main/java/com/mna/loot/conditions/MALootConditions.java")
if MALOOT.exists():
    t = MALOOT.read_text(encoding="utf-8")
    if "@SubscribeEvent" in t:
        old = 'Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, RLoc.create("player-faction"), PlayerFactionCheck.PLAYER_FACTION);'
        new = 'event.register(Registries.LOOT_CONDITION_TYPE, RLoc.create("player-faction"), () -> PlayerFactionCheck.PLAYER_FACTION);'
        if old in t:
            t = t.replace(old, new)
            t = t.replace("import net.minecraft.core.Registry;\n", "")
            t = t.replace("import net.minecraft.core.registries.BuiltInRegistries;\n", "")
            MALOOT.write_text(t, encoding="utf-8")
            print("loot condition now uses RegisterEvent#register")
