"""Report classes whose bus annotation does not match their handlers.

NeoForge has two buses: the mod bus (Bus.MOD) for registration/lifecycle events and the game bus
(Bus.GAME) for in-game events. A handler on the wrong bus compiles and loads but never fires, which is
invisible until the feature silently does nothing.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

GAME_PREFIXES = ("net.neoforged.neoforge.event.", "net.neoforged.neoforge.client.event.",
                 "net.minecraftforge.event.")
MOD_PREFIXES = ("net.neoforged.fml.event.", "net.neoforged.neoforge.client.event.EntityRenderersEvent",
                "net.neoforged.neoforge.client.event.ModelEvent",
                "net.neoforged.neoforge.client.event.Register",
                "net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent",
                "net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent",
                "net.neoforged.neoforge.registries.NewRegistryEvent")

HANDLER = re.compile(r"@SubscribeEvent\s*\n\s*public static void \w+\((\w+) ")


def main():
    mismatches = []
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        if "@EventBusSubscriber" not in text:
            continue
        m = re.search(r"@EventBusSubscriber\(([^)]*)\)", text)
        bus = "MOD" if m and "Bus.MOD" in m.group(1) else "GAME"
        for handler in HANDLER.finditer(text):
            arg = handler.group(1)
            is_mod_event = any(arg in line for line in [])  # placeholder
            # resolve by name heuristics: mod-bus events start with FML/Register/Model/EntityRenderers
            looks_mod = arg.startswith(("FML", "Register", "Model", "EntityRenderers", "BuildCreative",
                                        "CommonSetup", "ClientSetup", "ServerSetup", "AddReloadListener",
                                        "GatherData", "InterModEnqueue", "InterModProcess", "ModifyBaking"))
            if bus == "MOD" and not looks_mod:
                mismatches.append((f.name, arg, "Bus.MOD handler for a game event"))
            elif bus == "GAME" and looks_mod:
                mismatches.append((f.name, arg, "Bus.GAME handler for a mod-bus event"))
    for name, arg, why in mismatches:
        print(f"{name}: {arg}  ({why})")
    print(f"{len(mismatches)} suspicious handlers")


if __name__ == "__main__":
    main()
