"""Register M&A's advancement criteria through a DeferredRegister.

Two problems in the ported `CustomAdvancementTriggers`:
* the ids were over-snake-cased (`a_f_f_i_n_i_t_y__t_i_n_k_e_r`) because the ALL_CAPS field name went
  through a camel-case converter;
* 1.21.1's `trigger_type` registry is frozen by `FMLCommonSetupEvent`, so
  `CriteriaTriggers.register(...)` there throws "Registry is already frozen". Triggers have to be
  registered on the mod bus like any other registry entry.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PATH = ROOT / "neoforge" / "src" / "main" / "java" / "com" / "mna" / "advancements" / "CustomAdvancementTriggers.java"

REGISTER = re.compile(r'CriteriaTriggers\.register\("mna:([a-z_]+)", (\w+)\);')


def correct_name(field):
    """ARCANE_FURNACE_SMELT -> arcane_furnace_smelt (the port produced a_f_f_i_n_i...)."""
    return field.lower()


def main():
    text = PATH.read_text(encoding="utf-8")

    def repl(m):
        field = m.group(2)
        return f'TRIGGERS.register("{correct_name(field)}", () -> {field});'

    text, n = REGISTER.subn(repl, text)

    # add the DeferredRegister and drop the now-empty setup handler
    if "DeferredRegister<CriterionTrigger<?>> TRIGGERS" not in text:
        anchor = "public class CustomAdvancementTriggers {"
        text = text.replace(anchor, anchor + "\n"
                            "    /** 1.21.1 requires criterion triggers to be registry entries, not SetupEvent side effects. */\n"
                            "    public static final com.mna.port.DeferredRegister<CriterionTrigger<?>> TRIGGERS =\n"
                            "            com.mna.port.DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.TRIGGER_TYPES, \"mna\");\n")

    text = text.replace("    @SubscribeEvent\n    public static void commonLoad(FMLCommonSetupEvent event) {",
                        "    public static void registerTriggers() {")
    text = text.replace("import net.neoforged.bus.api.SubscribeEvent;\n", "")
    text = text.replace("import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;\n", "")
    PATH.write_text(text, encoding="utf-8")
    print(f"{n} trigger registrations rewritten onto the DeferredRegister")


if __name__ == "__main__":
    main()
