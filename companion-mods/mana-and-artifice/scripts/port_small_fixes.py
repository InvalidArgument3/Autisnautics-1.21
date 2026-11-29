"""Small 1.21.1 fixes: vanilla packet sends, stair/slab block states, Event.Result.

* `ClientboundUpdateMobEffectPacket(int, MobEffectInstance)` gained a `blend` boolean, and
  `PacketDistributor.TRACKING_ENTITY.with(...).send(x)` is `sendToPlayersTrackingEntity(entity, x)`.
* `StairBlock`/`SlabBlock` take a BlockState, not a supplier, in 1.21.1.
* Forge's bare `Result` enum is `net.neoforged.bus.api.Event.Result`.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text

        text = re.sub(
            r"PacketDistributor\.TRACKING_ENTITY\.with\(\(\) -> ([^)]+)\)\.send\(new ClientboundUpdateMobEffectPacket\(([^;]*?)\)\);",
            r"net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(\1, "
            r"new net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket(\2, true));", text)
        text = re.sub(
            r"new ClientboundUpdateMobEffectPacket\(([^;()]*?), ([^;()]*?)\)",
            r"new ClientboundUpdateMobEffectPacket(\1, \2, true)", text)

        text = re.sub(r"new StairBlock\(\s*\(\) -> ([\w.()]+),", r"new StairBlock(\1,", text)
        text = re.sub(r"new SlabBlock\(\s*\(\) -> ([\w.()]+),", r"new SlabBlock(\1,", text)

        if re.search(r"(?<![\w.])Result\.(ALLOW|DENY|DEFAULT|PASS)", text) and "Event.Result" not in text:
            text = re.sub(r"(?<![\w.])Result\.(ALLOW|DENY|DEFAULT|PASS)", r"net.neoforged.bus.api.Event.Result.\1", text)

        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
