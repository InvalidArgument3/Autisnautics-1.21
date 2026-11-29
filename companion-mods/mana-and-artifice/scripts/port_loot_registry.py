"""Move the loot function/condition registrations off `FMLCommonSetupEvent`.

`LOOT_FUNCTION_TYPE` and `LOOT_CONDITION_TYPE` are frozen by the time setup events fire, so
`Registry.register(...)` there throws "Registry is already frozen". Both become DeferredRegisters on
the mod bus, like every other registry entry.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

REG = re.compile(
    r'Registry\.register\(\s*BuiltInRegistries\.LOOT_FUNCTION_TYPE,\s*RLoc\.create\("([\w/._-]+)"\),\s*'
    r'new LootItemFunctionType<>\(\s*([\w.]+)\.CODEC\s*\)\s*\);', re.S)


def main():
    path = SRC / "com" / "mna" / "loot" / "GlobalLootModifiers.java"
    text = path.read_text(encoding="utf-8")

    registrations = REG.findall(text)
    if not registrations:
        print("no loot function registrations found")
        return

    body = "\n".join(
        f'    public static final RegistryObject<LootItemFunctionType<?>> {name.upper().replace("-", "_").replace("/", "_")} =\n'
        f'            LOOT_FUNCTIONS.register("{name}", () -> new LootItemFunctionType<>({codec}.CODEC));'
        for name, codec in registrations)

    text = REG.sub("", text)
    # replace the emptied setup handler with the new DeferredRegister + entries
    text = re.sub(r"    @SubscribeEvent\n    public static final void init\(FMLCommonSetupEvent event\) \{.*?\n    \}\n",
                  "    /** Loot function types are registry entries in 1.21.1; SetupEvent is too late (frozen registry). */\n"
                  "    public static final DeferredRegister<LootItemFunctionType<?>> LOOT_FUNCTIONS =\n"
                  "            DeferredRegister.create(BuiltInRegistries.LOOT_FUNCTION_TYPE, \"mna\");\n\n"
                  + body + "\n", text, flags=re.S)
    text = text.replace("import net.neoforged.bus.api.SubscribeEvent;\n", "")
    text = text.replace("import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;\n", "")
    text = text.replace("import net.minecraft.core.Registry;\n", "")
    path.write_text(text, encoding="utf-8")
    print(f"{len(registrations)} loot functions moved to a DeferredRegister")


if __name__ == "__main__":
    main()
