"""Count 1.20.1-isms in the decompiled source, to size up the 1.20.1 -> NeoForge 1.21.1 migration.

Read-only: scans ../src and prints counts per pattern, plus the files using each one.
"""
import collections
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "src"

PATTERNS = {
    # loader namespace
    "import net.minecraftforge": r"import net\.minecraftforge",
    "net.minecraftforge.eventbus": r"net\.minecraftforge\.eventbus",
    "net.minecraftforge.fml": r"net\.minecraftforge\.fml",
    "net.minecraftforge.registries": r"net\.minecraftforge\.registries",
    "net.minecraftforge.network": r"net\.minecraftforge\.network",
    "net.minecraftforge.common.capabilities": r"net\.minecraftforge\.common\.capabilities",
    "net.minecraftforge.items": r"net\.minecraftforge\.items",
    "net.minecraftforge.fluids": r"net\.minecraftforge\.fluids",
    "ForgeRegistries": r"\bForgeRegistries\b",
    # registry / lifecycle
    "RegistryObject": r"\bRegistryObject\b",
    "DeferredRegister": r"\bDeferredRegister\b",
    "IForgeRegistry": r"\bIForgeRegistry\b",
    "ObjectHolder": r"\bObjectHolder\b",
    # item data
    "getOrCreateTag": r"getOrCreateTag\(",
    ".getTag()": r"\.getTag\(\)",
    ".setTag(": r"\.setTag\(",
    "hasTag()": r"\.hasTag\(\)",
    "CompoundTag": r"\bCompoundTag\b",
    # capabilities
    "ICapabilityProvider": r"ICapabilityProvider",
    "Capability<": r"Capability<",
    "LazyOptional": r"\bLazyOptional\b",
    "capabilityOrNull": r"capabilityOrNull|getCapability\(",
    # ids
    "new ResourceLocation(": r"new ResourceLocation\(",
    "ResourceLocation.tryBuild": r"ResourceLocation\.tryBuild",
    "ResourceLocation.withDefaultNamespace": r"withDefaultNamespace",
    # rendering
    "PoseStack": r"\bPoseStack\b",
    "Matrix4f": r"\bMatrix4f\b",
    "GuiGraphics": r"\bGuiGraphics\b",
    "RenderType": r"\bRenderType\b",
    "ItemStackRenderers": r"ItemRenderer|ItemStackRenderers",
    # entities / attributes
    "EntityAttribute": r"\bEntityAttribute\b",
    "MobEffect ": r"\bMobEffect\b",
    "AttributeSupplier": r"AttributeSupplier",
    # recipes
    "RecipeSerializer": r"\bRecipeSerializer\b",
    "Ingredient": r"\bIngredient\b",
    # structures / worldgen
    "StructureFeature": r"\bStructureFeature\b",
    "StructureSettings": r"\bStructureSettings\b",
    # misc
    "DistExecutor": r"\bDistExecutor\b",
    "@OnlyIn": r"@OnlyIn",
    "Container": r"\bContainer\b",
    "AbstractContainerMenu": r"AbstractContainerMenu",
    "SimpleChannel": r"\bSimpleChannel\b|NetworkRegistry|PacketDistributor",
    "PlayerEvent": r"\bPlayerEvent\b",
    "LivingEvent": r"\bLivingEvent\b",
    "TickEvent": r"\bTickEvent\b",
    "ClientTickEvent": r"\bClientTickEvent\b",
    "finalizeSpawn": r"finalizeSpawn\(",
    "LevelReader": r"\bLevelReader\b",
    "RandomSource": r"\bRandomSource\b",
    "getServer()": r"getServer\(\)",
    "DataComponents": r"\bDataComponents\b",
}


def main():
    files = list(SRC.rglob("*.java"))
    compiles = [re.compile(p) for p in PATTERNS.values()]
    counts = collections.Counter()
    for f in files:
        text = f.read_text(encoding="utf-8", errors="replace")
        for (name, _), rx in zip(PATTERNS.items(), compiles):
            n = len(rx.findall(text))
            if n:
                counts[name] += n
    width = max(len(k) for k in PATTERNS)
    for name in PATTERNS:
        print(f"{name:<{width}}  {counts[name]:>6}")
    print(f"\n{len(files)} java files scanned")


if __name__ == "__main__":
    main()
