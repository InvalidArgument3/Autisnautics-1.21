"""Move the mod's networking onto the NeoForge 1.21.1 payload system.

* MAPacketHandler's SimpleChannel becomes com.mna.port.net.Channel (same registerMessage shape).
* Message handlers take the port Context (getDirection / getSender / enqueueWork / setPacketHandled).
* The client handler reads its level from Minecraft instead of Forge's LogicalSidedProvider.
* PacketDistributor targets become Channel#sendTo* calls.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def rewrite_dispatch(text):
    # PLAYER.with(() -> player) / PLAYER.with(() -> (ServerPlayer)living)
    text = re.sub(r"MAPacketHandler\.network\.send\(\s*PacketDistributor\.PLAYER\.with\(\(\) -> (\(?[\w.()]+\)?)\)\s*,\s*",
                  r"MAPacketHandler.network.sendToPlayer(\1, ", text)
    text = re.sub(r"PacketDistributor\.ALL\.noArg\(\)\.send\(", "MAPacketHandler.network.sendToAll(", text)
    text = re.sub(r"MAPacketHandler\.network\.send\(\s*PacketDistributor\.ALL\.noArg\(\)\s*,\s*",
                  "MAPacketHandler.network.sendToAll(", text)
    text = re.sub(r"MAPacketHandler\.network\.send\(\s*PacketDistributor\.TRACKING_ENTITY_AND_SELF\.with\(\(\) -> ([^)]+)\)\s*,\s*",
                  r"MAPacketHandler.network.sendToTrackingEntityAndSelf(\1, ", text)
    text = re.sub(r"MAPacketHandler\.network\.send\(\s*PacketDistributor\.TRACKING_ENTITY\.with\(\(\) -> ([^)]+)\)\s*,\s*",
                  r"MAPacketHandler.network.sendToTrackingEntity(\1, ", text)
    text = re.sub(r"MAPacketHandler\.network\.send\(\s*PacketDistributor\.TRACKING_CHUNK\.with\(\(\) -> ([^)]+)\)\s*,\s*",
                  r"MAPacketHandler.network.sendToTrackingChunk(\1, ", text)
    text = re.sub(r"PacketDistributor\.SERVER\.noArg\(\)\.send\(", "MAPacketHandler.network.sendToServer(", text)
    return text


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text

        if f.name == "MAPacketHandler.java":
            text = text.replace("import net.neoforged.neoforge.network.simple.SimpleChannel;\n",
                                "import com.mna.port.net.Channel;\n")
            text = re.sub(r"static final SimpleChannel network = NetworkRegistry\.newSimpleChannel\([^;]*\);",
                          "static final Channel network = Channel.NETWORK;", text)
            text = text.replace("import net.neoforged.neoforge.network.NetworkRegistry;\n", "")
            if "RegisterPayloadHandlersEvent" not in text:
                text = text.replace("    @SubscribeEvent\n    public static void setup(",
                                    "    @SubscribeEvent\n    public static void registerPayloads(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {\n"
                                    "        network.registerPayloads(event);\n    }\n\n"
                                    "    @SubscribeEvent\n    public static void setup(", 1)

        if f.name in ("ClientMessageHandler.java", "ServerMessageHandler.java"):
            text = text.replace("import net.neoforged.neoforge.network.NetworkEvent.Context;",
                                "import com.mna.port.net.Context;")
            text = text.replace("import java.util.Optional;\n", "")
            text = re.sub(r"Optional<Level> clientWorld = LogicalSidedProvider\.CLIENTWORLD\.get\(sideReceived\);",
                          "java.util.Optional<Level> clientWorld = java.util.Optional.ofNullable(net.minecraft.client.Minecraft.getInstance().level);", text)
            text = text.replace("import net.neoforged.neoforge.common.util.LogicalSidedProvider;\n", "")

        text = rewrite_dispatch(text)

        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files moved onto the payload channel")


if __name__ == "__main__":
    main()
