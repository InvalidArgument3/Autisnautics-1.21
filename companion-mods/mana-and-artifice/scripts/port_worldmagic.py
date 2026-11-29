"""Finish the WorldMagic provider conversion (it has a constructor argument, so port_providers skips it)."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PATH = ROOT / "neoforge" / "src" / "main" / "java" / "com" / "mna" / "capabilities" / "worlddata" / "WorldMagicProvider.java"

GET = """
    /** 1.20.1 exposed this as a Capability; 1.21.1 keeps the state in an AttachmentType. */
    public static IWorldMagic get(net.neoforged.neoforge.attachment.IAttachmentHolder holder) {
        return holder.getData(MAttachments.WORLD_MAGIC.get());
    }
"""

SERIALIZER = """
    /** Bridges the existing NBT logic to NeoForge's attachment serializer. */
    public static final class Serializer implements IAttachmentSerializer<Tag, IWorldMagic> {
        private final WorldMagicProvider logic = new WorldMagicProvider();

        @Override
        public IWorldMagic read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
            IWorldMagic value = new WorldMagic();
            this.logic.read(value, tag);
            return value;
        }

        @Override
        public Tag write(IWorldMagic value, HolderLookup.Provider registries) {
            return this.logic.write(value);
        }
    }
"""


def main():
    text = PATH.read_text(encoding="utf-8")
    text = text.replace("implements ICapabilitySerializable<Tag>", "")
    text = re.sub(r"^\s*public static final Capability<[^>]+> \w+ = CapabilityManager\.get\(.*?\);\n", "", text, flags=re.M)
    text = re.sub(r"^\s*private final LazyOptional<[^>]+> holder = .*?;\n", "", text, flags=re.M)
    text = re.sub(r"\n\s*@Override\s*\n\s*public <T> LazyOptional<T> getCapability\([^{]*\{.*?\n\s*\}\n", GET, text, flags=re.S)
    text = re.sub(r"public Tag serializeNBT\(\)", "public Tag write(IWorldMagic value)", text)
    text = re.sub(r"public void deserializeNBT\(Tag nbt\)", "public void read(IWorldMagic value, Tag nbt)", text)
    text = text.replace("this.holder.orElse(null)", "value").replace("this.holder.resolve().get()", "value")
    text = text.replace("public WorldMagicProvider(boolean isOverworld) {",
                        "public WorldMagicProvider() {\n        this(false);\n    }\n\n    public WorldMagicProvider(boolean isOverworld) {")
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
            first_nl = text.index("\n")
            text = text[:first_nl + 1] + needed + text[first_nl + 1:]
    text = text.rstrip()
    if text.endswith("}"):
        text = text[:-1] + SERIALIZER + "}\n"
    PATH.write_text(text, encoding="utf-8")
    print("ported WorldMagicProvider")


if __name__ == "__main__":
    main()
