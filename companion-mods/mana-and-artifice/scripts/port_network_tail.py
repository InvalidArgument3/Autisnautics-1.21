"""Last mile of the networking move: Forge's per-connection sendTo and the 1.21.1 NBT helpers.

* `channel.sendTo(msg, connection, NetworkDirection.PLAY_TO_SERVER)` -> `channel.sendToServer(msg)`
* `NbtUtils.readBlockPos(tag.getCompound("k"))` -> `NbtUtils.readBlockPos(tag, "k")`, which returns
  an Optional in 1.21.1.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

SEND_TO = re.compile(
    r"MAPacketHandler\.network\s*\.\s*sendTo\(\s*(.*?),\s*Minecraft\.getInstance\(\)\.getConnection\(\)\.getConnection\(\),\s*NetworkDirection\.PLAY_TO_SERVER\s*\)",
    re.S)

READ_POS = re.compile(r"NbtUtils\.readBlockPos\((\w+)\.getCompound\(\"(\w+)\"\)\)")


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text

        text = SEND_TO.sub(lambda m: f"MAPacketHandler.network.sendToServer({m.group(1).strip()})", text)
        text = text.replace("import net.neoforged.neoforge.network.NetworkDirection;\n", "")
        text = READ_POS.sub(lambda m: f'NbtUtils.readBlockPos({m.group(1)}, "{m.group(2)}").orElse(net.minecraft.core.BlockPos.ZERO)', text)

        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
