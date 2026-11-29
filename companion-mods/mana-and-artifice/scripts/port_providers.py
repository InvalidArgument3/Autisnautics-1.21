"""Convert the mod's 1.20.1 capability providers to NeoForge AttachmentType accessors.

Each provider follows the same 1.20.1 shape (ICapabilitySerializable<Tag> + Capability + LazyOptional
holder + serializeNBT/deserializeNBT). 1.21.1 keeps the same per-object state as an AttachmentType, so
the provider becomes a static accessor plus an IAttachmentSerializer, and MAttachments owns the type.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CAPS = ROOT / "neoforge" / "src" / "main" / "java" / "com" / "mna" / "capabilities"

# provider file -> (interface type, factory expr, attachment field name, patched provider class)
PROVIDERS = {
    "chunkdata/ChunkMagicProvider.java": ("IChunkMagic", "ChunkMagic::new", "CHUNK_MAGIC"),
    "entity/MAPFXProvider.java": ("MAPFX", "MAPFX::new", "MAPFX"),
    "particles/ParticleAuraProvider.java": ("ParticleAura", "ParticleAura::new", "PARTICLE_AURA"),
    "playerdata/progression/PlayerProgressionProvider.java": ("IPlayerProgression", "PlayerProgression::new", "PROGRESSION"),
    "playerdata/rote/PlayerRoteSpellsProvider.java": ("IPlayerRoteSpells", "PlayerRoteSpells::new", "ROTE_SPELLS"),
}

GET_METHOD = """
    /** 1.20.1 exposed this as a Capability; 1.21.1 keeps the state in an AttachmentType. */
    public static {type} get(net.neoforged.neoforge.attachment.IAttachmentHolder holder) {{
        return holder.getData(MAttachments.{field}.get());
    }}
"""

SERIALIZER = """
    /** Bridges the existing NBT logic to NeoForge's attachment serializer. */
    public static final class Serializer implements IAttachmentSerializer<Tag, {type}> {{
        private final {cls} logic = new {cls}();

        @Override
        public {type} read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {{
            {type} value = {factory};
            this.logic.read(value, tag);
            return value;
        }}

        @Override
        public Tag write({type} value, HolderLookup.Provider registries) {{
            return this.logic.write(value);
        }}
    }}
"""


def main():
    changed = 0
    for rel, (type_name, factory, field) in PROVIDERS.items():
        path = CAPS / rel
        text = path.read_text(encoding="utf-8")
        cls = path.stem
        original = text

        text = re.sub(r"implements ICapabilitySerializable<Tag>", "", text)
        text = re.sub(r"^\s*public static final Capability<[^>]+> \w+ = CapabilityManager\.get\(.*?\);\n", "", text,
                      flags=re.M)
        text = re.sub(r"^\s*private final LazyOptional<[^>]+> holder = .*?;\n", "", text, flags=re.M)
        # getCapability -> static attachment accessor
        text = re.sub(r"\n\s*@Override\s*\n\s*public <T> LazyOptional<T> getCapability\([^{]*\{.*?\n\s*\}\n",
                      GET_METHOD.format(type=type_name, field=field), text, flags=re.S)
        # serialize/deserialize -> write/read(value)
        text = re.sub(r"public Tag serializeNBT\(\)", f"public Tag write({type_name} value)", text)
        text = re.sub(r"public void deserializeNBT\(Tag nbt\)", f"public void read({type_name} value, Tag nbt)", text)
        text = text.replace("this.holder.resolve().get()", "value").replace("this.holder.orElseThrow()", "value")
        text = text.replace("this.holder.orElse(null)", "value")
        # imports
        for dead in ("import net.neoforged.neoforge.common.capabilities.Capability;\n",
                     "import net.neoforged.neoforge.common.capabilities.CapabilityManager;\n",
                     "import net.neoforged.neoforge.common.capabilities.CapabilityToken;\n",
                     "import net.neoforged.neoforge.common.capabilities.ICapabilitySerializable;\n",
                     "import net.neoforged.neoforge.common.util.LazyOptional;\n"):
            text = text.replace(dead, "")
        for needed in ("import net.neoforged.neoforge.attachment.IAttachmentHolder;\n",
                       "import net.neoforged.neoforge.attachment.IAttachmentSerializer;\n",
                       "import net.minecraft.core.HolderLookup;\n",
                       "import com.mna.capabilities.MAttachments;\n"):
            if needed.strip() not in text:
                text = text.replace("import com.mna.ManaAndArtifice;\n",
                                    "import com.mna.ManaAndArtifice;\n" + needed, 1)
        text = text.rstrip()
        if text.endswith("}"):
            text = text[:-1] + SERIALIZER.format(type=type_name, cls=cls, factory=factory) + "}\n"
        if text != original:
            path.write_text(text, encoding="utf-8")
            changed += 1
            print(f"ported {rel}")
    print(f"{changed} providers ported")


if __name__ == "__main__":
    main()
