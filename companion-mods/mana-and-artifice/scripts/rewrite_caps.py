"""Move capability queries onto attachment accessors.

NeoForge 1.21.1 has no getCapability on entities/levels; M&A's state now lives in AttachmentTypes
(com.mna.capabilities.MAttachments) exposed through static accessors on the old provider classes.
Queries are rewritten as `Opt.of(Provider.get(receiver))`, where Opt is the LazyOptional-shaped
nullable adapter, so the existing `.orElse/.ifPresent/.map` chains keep working.

Add an entry to PROVIDERS as each capability is converted; the script is idempotent.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

# capability accessor field -> static accessor on the provider
PROVIDERS = {
    "PlayerMagicProvider.MAGIC": "PlayerMagicProvider.get",
    "PlayerProgressionProvider.PROGRESSION": "PlayerProgressionProvider.get",
    "PlayerRoteSpellsProvider.ROTE": "PlayerRoteSpellsProvider.get",
    "ChunkMagicProvider.MAGIC": "ChunkMagicProvider.get",
    "WorldMagicProvider.MAGIC": "WorldMagicProvider.get",
    "MAPFXProvider.MAPFX": "MAPFXProvider.get",
    "ParticleAuraProvider.AURA": "ParticleAuraProvider.get",
}

QUERY_RE = re.compile(r"\.getCapability\(\s*([\w.]+)\s*(?:,[^)]*)?\)")


def receiver_start(text, dot_idx):
    i = dot_idx
    depth = 0
    while i > 0:
        i -= 1
        ch = text[i]
        if ch in ")]":
            depth += 1
        elif ch in "([":
            depth -= 1
            if depth < 0:
                return i + 1
        elif depth == 0 and (ch in ";,{}=!" or ch == "\n"):
            return i + 1
        elif depth == 0 and not (ch.isalnum() or ch in "_$."):
            return i + 1
    return i


CAPABILITY_INTERFACES = ("IPlayerMagic", "IPlayerProgression", "IPlayerRoteSpells", "IChunkMagic",
                         "IWorldMagic", "MAPFX", "ParticleAura")
CAST_RE = re.compile(r"^\((?:%s)\)\s*" % "|".join(CAPABILITY_INTERFACES))


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        # repair accessor calls that were emitted with a cast of the capability interface
        text = re.sub(r"(\w+Provider\.get\()\((?:%s)\)" % "|".join(CAPABILITY_INTERFACES), r"\1", text)
        if "getCapability(" not in text:
            if text != f.read_text(encoding="utf-8"):
                f.write_text(text, encoding="utf-8")
            continue
        out = []
        i = 0
        for m in QUERY_RE.finditer(text):
            cap = m.group(1)
            accessor = PROVIDERS.get(cap)
            if not accessor:
                continue
            start = receiver_start(text, m.start())
            receiver = CAST_RE.sub("", text[start:m.start()].strip()).strip()
            if not receiver or receiver.endswith("Opt"):
                continue
            out.append((start, m.end(), receiver, accessor))
        if not out:
            continue
        for start, end, receiver, accessor in reversed(out):
            text = text[:start] + f"Opt.of({accessor}({receiver}))" + text[end:]
        if "import com.mna.port.capabilities.Opt;" not in text and "Opt.of(" in text:
            text = text.replace("import net.neoforged.bus.api.SubscribeEvent;",
                                "import net.neoforged.bus.api.SubscribeEvent;\nimport com.mna.port.capabilities.Opt;", 1)
            if "import com.mna.port.capabilities.Opt;" not in text:
                text = text.replace("package ", "package ", 1)
        text = text.replace("import net.neoforged.neoforge.common.util.LazyOptional;",
                            "import com.mna.port.capabilities.Opt;")
        text = re.sub(r"\bLazyOptional<", "Opt<", text)
        f.write_text(text, encoding="utf-8")
        changed += 1
    print(f"{changed} files rewritten")


if __name__ == "__main__":
    main()
