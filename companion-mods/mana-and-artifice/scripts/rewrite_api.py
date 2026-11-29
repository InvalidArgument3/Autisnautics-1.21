"""Mechanical 1.20.1 -> 1.21.1 API rewrites that hold for every call site.

Each rule is (name, apply_fn) over one file's text; anything that needs judgement is left
for the hand passes. Operates on neoforge/src/main/java in place.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

REGISTRY_FIELDS = {
    "ITEMS": "ITEM",
    "BLOCKS": "BLOCK",
    "ENTITY_TYPES": "ENTITY_TYPE",
    "MOB_EFFECTS": "MOB_EFFECT",
    "POTIONS": "POTION",
    "RECIPE_SERIALIZERS": "RECIPE_SERIALIZER",
    "RECIPE_TYPES": "RECIPE_TYPE",
    "MENU_TYPES": "MENU",
    "ATTRIBUTES": "ATTRIBUTE",
    "PARTICLE_TYPES": "PARTICLE_TYPE",
    "BLOCK_ENTITY_TYPES": "BLOCK_ENTITY_TYPE",
    "SOUND_EVENTS": "SOUND_EVENT",
    "FLUIDS": "FLUID",
    "COMMAND_ARGUMENT_TYPES": "COMMAND_ARGUMENT_TYPE",
    "DATA_COMPONENT_TYPES": "DATA_COMPONENT_TYPE",
    "CREATIVE_MODE_TABS": "CREATIVE_MODE_TAB",
    "LOOT_MODIFIER_SERIALIZERS": "LOOT_MODIFIER_SERIALIZER",
    "CONDITION_SERIALIZERS": "CONDITION_SERIALIZER",
    "LOOT_POOL_ENTRY_TYPES": "LOOT_POOL_ENTRY_TYPE",
    "LOOT_SCORE_PROVIDER_TYPES": "LOOT_SCORE_PROVIDER_TYPE",
    "STRUCTURE_PIECE_TYPES": "STRUCTURE_PIECE",
    "FOLIAGE_PLACER_TYPES": "FOLIAGE_PLACER_TYPE",
    "TREE_DECORATOR_TYPES": "TREE_DECORATOR_TYPE",
    "PLACEMENT_MODIFIER_TYPES": "PLACEMENT_MODIFIER_TYPE",
    "TRIGGER_TYPES": "TRIGGER_TYPE",
    "POSITION_SOURCE_TYPES": "POSITION_SOURCE_TYPE",
    "RARITY": None,  # gone in 1.21.1
    "ENCHANTMENTS": None,
}


def split_generic_args(text, start):
    """Return the generic argument text of a <...> group starting at text[start] == '<'."""
    depth = 0
    for i in range(start, len(text)):
        if text[i] == "<":
            depth += 1
        elif text[i] == ">":
            depth -= 1
            if depth == 0:
                return text[start + 1:i], i
    return None, None


def registry_object_to_deferred_holder(text):
    out = []
    i = 0
    while True:
        j = text.find("RegistryObject<", i)
        if j < 0:
            out.append(text[i:])
            break
        args, end = split_generic_args(text, j + len("RegistryObject"))
        if args is None:
            out.append(text[i:])
            break
        out.append(text[i:j])
        out.append(f"DeferredHolder<{args}, {args}>")
        i = end + 1
    return "".join(out)


def fix_resource_locations(text):
    # two-arg constructor -> fromNamespaceAndPath
    text = re.sub(r"new ResourceLocation\(([^(),]+?),\s*([^()]+?)\)",
                  r"ResourceLocation.fromNamespaceAndPath(\1, \2)", text)
    # single-arg -> parse
    text = re.sub(r"new ResourceLocation\(", "ResourceLocation.parse(", text)
    return text


def fix_forge_registries(text):
    def repl(m):
        field = m.group(1)
        new = REGISTRY_FIELDS.get(field)
        if new is None:
            return m.group(0)
        return f"BuiltInRegistries.{new}"
    text = re.sub(r"\bForgeRegistries\.([A-Z_]+)\b", repl, text)
    text = re.sub(r"\bForgeRegistries\.([A-Za-z_]+)\.getValue\(",
                  lambda m: f"BuiltInRegistries.{REGISTRY_FIELDS[m.group(1)]}.get("
                  if REGISTRY_FIELDS.get(m.group(1)) else m.group(0), text)
    # fix the .getValue -> .get inside the replaced call when only the field name was rewritten
    text = re.sub(r"\bBuiltInRegistries\.([A-Z_]+)\.getValue\(", r"BuiltInRegistries.\1.get(", text)
    return text


def _vertex_renames(text):
    """VertexConsumer builder methods moved/renamed in 1.20.5+.

    Only touch lines that look like vertex building: a chained addVertex/vertex call or a
    builder-ish receiver, since .color()/.normal() also exist on unrelated types (ABGR32, Pose).
    """
    builder_re = re.compile(r"(?i)\b(builder|consumer|vc\d*|vertexbuffer)\b")
    out = []
    for line in text.splitlines(keepends=True):
        new = (line.replace(".uv(", ".setUv(")
                    .replace(".uv2(", ".setLight(")
                    .replace(".overlayCoords(", ".setOverlay(")
                    .replace(".endVertex()", ""))
        if "addVertex(" in new or builder_re.search(new):
            new = new.replace(".color(", ".setColor(").replace(".normal(", ".setNormal(")
        out.append(new)
    return "".join(out)


def _synched_data(text):
    """1.21.1 defines synced data on a Builder inside defineSynchedData(Builder)."""
    if "this.entityData.define(" not in text:
        return text
    text = text.replace("protected void defineSynchedData() {",
                        "protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {")
    text = text.replace("super.defineSynchedData();", "super.defineSynchedData(builder);")
    return text.replace("this.entityData.define(", "builder.define(")


def _selection_list(text):
    """1.21.1 AbstractSelectionList extends AbstractWidget: x0/y0/x1/y1 became getX/getY/getRight/getBottom."""
    if "ObjectSelectionList" not in text and "AbstractSelectionList" not in text:
        return text
    return (text.replace("this.x0", "this.getX()")
                .replace("this.y0", "this.getY()")
                .replace("this.x1", "this.getRight()")
                .replace("this.y1", "this.getBottom()"))


def _entity_type_generics(text):
    """Widen entity constructors to EntityType<? extends T> so EntityType.Builder infers T."""
    m = re.search(r"^\s*public\s+(?:final\s+)?class\s+(\w+)", text, re.M)
    if not m:
        return text
    cls = m.group(1)
    return text.replace(f"EntityType<{cls}>", f"EntityType<? extends {cls}>")


def _image_button(text):
    """`new ImageButton(...)` -> the port's 1.20.1-shaped SheetImageButton, keeping subclasses intact."""
    text = text.replace("new ImageButton(", "new SheetImageButton(")
    needs_sheet = "new SheetImageButton(" in text
    uses_type = re.search(r"(?<![\w.])ImageButton(?![\w])", text) is not None
    if needs_sheet and "import com.mna.port.SheetImageButton;" not in text:
        if "import net.minecraft.client.gui.components.ImageButton;" in text:
            text = text.replace("import net.minecraft.client.gui.components.ImageButton;",
                                "import net.minecraft.client.gui.components.ImageButton;\n"
                                "import com.mna.port.SheetImageButton;")
        else:
            text = text.replace("import net.minecraft.client.gui.GuiGraphics;",
                                "import net.minecraft.client.gui.GuiGraphics;\n"
                                "import com.mna.port.SheetImageButton;")
    if uses_type and "import net.minecraft.client.gui.components.ImageButton;" not in text:
        text = text.replace("import com.mna.port.SheetImageButton;",
                            "import net.minecraft.client.gui.components.ImageButton;\n"
                            "import com.mna.port.SheetImageButton;")
    return text


def _render_util(text):
    """GeckoLib 4.9 renamed RenderUtils -> RenderUtil; M&A's own *RenderUtils classes must survive."""
    text = text.replace("GuiRenderUtil ", "GuiRenderUtils ").replace("GuiRenderUtil.", "GuiRenderUtils.")
    text = text.replace("WorldRenderUtil ", "WorldRenderUtils ").replace("WorldRenderUtil.", "WorldRenderUtils.")
    text = text.replace("NeoNeoForgeMod", "NeoForgeMod")
    if "software.bernie.geckolib.util.RenderUtils" in text:
        text = text.replace("software.bernie.geckolib.util.RenderUtils", "software.bernie.geckolib.util.RenderUtil")
        text = re.sub(r"(?<!World)(?<!Gui)\bRenderUtils\.", "RenderUtil.", text)
    return text


RULES = [
    # registry wrappers: keep the 1.20.1 API, delegate to NeoForge's registration system
    ("RegistryObject import", lambda t: t.replace(
        "import net.neoforged.neoforge.registries.RegistryObject;",
        "import com.mna.port.RegistryObject;")),
    ("DeferredRegister import", lambda t: t.replace(
        "import net.neoforged.neoforge.registries.DeferredRegister;",
        "import com.mna.port.DeferredRegister;")),
    ("ResourceLocation constructors", fix_resource_locations),
    ("ForgeRegistries -> BuiltInRegistries", fix_forge_registries),
    ("VertexConsumer.vertex -> addVertex", lambda t: t.replace(".vertex(", ".addVertex(")),
    ("BlockPathTypes -> PathType", lambda t: t.replace("BlockPathTypes", "PathType")),
    ("drop ObjectHolder import", lambda t: t.replace(
        "import net.neoforged.neoforge.registries.ObjectHolder;\n", "")),
    ("PlayerEvent.player -> getEntity()", lambda t: t.replace("event.player", "event.getEntity()")),
    # 1.20.5+ renamed the VertexConsumer builder setters; the mod's own builders already use setColor,
    # so the rename is blanket with vanilla's ARGB32.color(...) helper excluded.
    ("VertexConsumer setters", lambda t: t
        .replace(".color(", ".setColor(")
        .replace(".normal(", ".setNormal(")
        .replace(".uv(", ".setUv(")
        .replace(".uv2(", ".setLight(")
        .replace(".overlayCoords(", ".setOverlay(")
        .replace(".endVertex()", "")
        .replace("ARGB32.setColor(", "ARGB32.color(")
        .replace("ABGR32.setColor(", "ABGR32.color(")
        .replace("FastColor.ARGB32.setColor(", "FastColor.ARGB32.color(")),
    ("drop the matrix arg of setNormal", lambda t: re.sub(
        r"\.setNormal\((?:matrix3f|matrix3fNormal|normalMatrix),\s*", ".setNormal(", t)),
    ("ForgeMod -> NeoForgeMod", lambda t: re.sub(r"(?<!Neo)ForgeMod\.", "NeoForgeMod.", t)
        .replace("NeoForgeMod.enableMilkFluid()", "")),
    ("IForgeRegistry -> MnaRegistry", lambda t: t
        .replace("net.neoforged.neoforge.registries.IForgeRegistry;", "com.mna.port.MnaRegistry;")
        .replace("IForgeRegistry<", "MnaRegistry<")
        .replace("IForgeRegistry.MissingFactory", "java.util.function.Function")
        .replace("IForgeRegistry", "MnaRegistry")),
    ("NeoForgeMod holder fields", lambda t: t
        .replace("NeoForgeMod.SWIM_SPEED.get()", "NeoForgeMod.SWIM_SPEED")
        .replace("NeoForgeMod.WATER_TYPE.get()", "NeoForgeMod.WATER_TYPE")
        .replace("NeoForgeMod.ENTITY_GRAVITY.get()", "Attributes.GRAVITY")
        .replace("NeoForgeMod.STEP_HEIGHT_ADDITION.get()", "Attributes.STEP_HEIGHT")
        .replace("NeoForgeMod.ENTITY_REACH.get()", "Attributes.ENTITY_INTERACTION_RANGE")),
    ("EnchantmentHelper.getEnchantments -> component", lambda t: re.sub(
        r"EnchantmentHelper\.getEnchantments\(([^()]*(?:\([^()]*\))?[^()]*)\)", r"\1.getEnchantments()", t)),
    ("renderBg parameter order", lambda t: re.sub(
        r"void renderBg\(GuiGraphics (\w+), float (\w+), int (\w+), int (\w+)\)",
        r"void renderBg(GuiGraphics \1, int \3, int \4, float \2)", t)),
    ("Screen.renderBackground arity", lambda t: re.sub(
        r"this\.renderBackground\((\w+)\);", r"super.renderBackground(\1, 0, 0, 0);", t)),
    ("damageItem override", lambda t: re.sub(
        r"@Override\s*\n(\s*)public <T extends LivingEntity> int damageItem\(", r"\1public <T extends LivingEntity> int damageItem(", t)),
    ("TierSortingRegistry -> port shim", lambda t: t.replace("TierSortingRegistry.", "TierSorting.")
        .replace("net.neoforged.neoforge.common.TierSortingRegistry;", "com.mna.port.TierSorting;")),
    ("appendHoverText TooltipContext", lambda t: re.sub(
        r"appendHoverText\(ItemStack (\w+), Level (\w+),",
        r"appendHoverText(ItemStack \1, net.minecraft.world.item.Item.TooltipContext \2,", t)),
    ("block entity update packets", lambda t: re.sub(
        r"@Override(\s*\n\s*)public void handleUpdateTag\(CompoundTag (\w+)\)",
        r"\1public void handleUpdateTag(net.minecraft.core.HolderLookup.Provider registries, CompoundTag \2)", t)
        .replace("super.handleUpdateTag(tag);", "super.handleUpdateTag(registries, tag);")),
    ("block entity data packet", lambda t: re.sub(
        r"@Override(\s*\n\s*)public void onDataPacket\((?:Connection|net.minecraft.network.Connection) (\w+), ClientboundBlockEntityDataPacket (\w+)\)",
        r"\1public void onDataPacket(net.minecraft.core.HolderLookup.Provider registries, ClientboundBlockEntityDataPacket \3)", t)),
    ("drop enchantment table override", lambda t: re.sub(
        r"@Override\s*\n(\s*)public boolean canApplyAtEnchantingTable\(", r"\1public boolean canApplyAtEnchantingTable(", t)),
    ("block entity capability queries", lambda t: re.sub(
        r"(\w[\w.]*)\.getCapability\(ForgeCapabilities\.ITEM_HANDLER,\s*([^)]+)\)", r"Caps.itemHandler(\1, \2)", t)
        .replace(".getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)", "__FLUID_ITEM__")
        .replace(".getCapability(ForgeCapabilities.FLUID_HANDLER, ", "__FLUID_BLOCK__")),
    ("fluid item capability", lambda t: re.sub(r"(\w[\w.]*)__FLUID_ITEM__", r"Caps.fluidHandlerItem(\1)", t)),
    ("LazyOptional -> Opt", lambda t: t
        .replace("import net.neoforged.neoforge.common.util.LazyOptional;", "import com.mna.port.capabilities.Opt;")
        .replace("LazyOptional.of(", "Opt.of(")
        .replace("LazyOptional.empty()", "Opt.empty()")
        .replace("LazyOptional<", "Opt<")
        .replace("LazyOptional.", "Opt.")),
    ("Opt import package", lambda t: t.replace(
        "import com.mna.port.Opt;", "import com.mna.port.capabilities.Opt;")),
    ("synched entity data builder", lambda t: _synched_data(t)),
    ("ObjectSelectionList bounds", lambda t: _selection_list(t)),
    ("entity ctor generics", lambda t: _entity_type_generics(t)),
    ("ContainerHelper -> InvHelper", lambda t: t
        .replace("ContainerHelper.saveAllItems(", "InvHelper.saveAllItems(")
        .replace("ContainerHelper.loadAllItems(", "InvHelper.loadAllItems(")),
    ("ImageButton -> SheetImageButton", lambda t: _image_button(t)),
    ("ForgeMod import", lambda t: t.replace(
        "import net.neoforged.neoforge.common.ForgeMod;",
        "import net.neoforged.neoforge.common.NeoForgeMod;")),
    # no-arg setNormal() came from Pose#normal() being caught by the blanket VertexConsumer rename
    ("Pose.setNormal() -> normal()", lambda t: t.replace(".setNormal()", ".normal()")),
    ("ForgeConfigSpec -> ModConfigSpec", lambda t: t
        .replace("net.neoforged.neoforge.common.ForgeConfigSpec", "net.neoforged.neoforge.common.ModConfigSpec")
        .replace("ForgeConfigSpec", "ModConfigSpec")),
    ("GeckoLib RenderUtils -> RenderUtil", lambda t: _render_util(t)),
    ("drop dead ForgeRegistries import", lambda t: t.replace(
        "import net.neoforged.neoforge.registries.ForgeRegistries;\n", "")),
    ("NonNullLazy -> port shim", lambda t: t.replace(
        "import net.neoforged.neoforge.common.util.NonNullLazy;",
        "import com.mna.port.NonNullLazy;")),
    # 1.21.1 renamed the attribute modifier operations
    ("AttributeModifier operations", lambda t: t
        .replace("Operation.ADDITION", "Operation.ADD_VALUE")
        .replace("Operation.MULTIPLY_BASE", "Operation.ADD_MULTIPLIED_BASE")
        .replace("Operation.MULTIPLY_TOTAL", "Operation.ADD_MULTIPLIED_TOTAL")),
    # and the modifier id is a ResourceLocation rather than a UUID string
    ("addAttributeModifier id", lambda t: re.sub(
        r'(addAttributeModifier\(\s*Attributes\.\w+\s*,\s*)"([0-9a-fA-F-]+)"',
        r'\1ResourceLocation.parse("\2")', t)),
    # ItemStack.of(CompoundTag) is ItemStack.parseOptional(RegistryAccess, CompoundTag) in 1.21.1
    ("ItemStack.of -> parseOptional", lambda t: t.replace(
        "ItemStack.of(", "ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, ")),
    ("MobEffectInstance holder args", lambda t: re.sub(
        r"new MobEffectInstance\((MAEffects\.[A-Z_0-9]+)",
        r"new MobEffectInstance(Effects.holder(\1)", t)),
    ("MobEffectInstance holder args (deferred)", lambda t: re.sub(
        r"new MobEffectInstance\((EffectInit\.[A-Z_0-9]+\.get\(\))",
        r"new MobEffectInstance(Effects.holder(\1)", t)),
    # 1.21.1 spawn packets take a ServerEntity and NeoForge supplies the spawn data itself
    ("entity spawn packet", lambda t: re.sub(
        r"public Packet<ClientGamePacketListener> getAddEntityPacket\(\)\s*\{\s*"
        r"return NetworkHooks\.getEntitySpawningPacket\(this\);\s*\}",
        "public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {\n"
        "        return super.getAddEntityPacket(serverEntity);\n"
        "    }", t)),
    ("IForgeMenuType -> IMenuTypeExtension", lambda t: t.replace("IForgeMenuType", "IMenuTypeExtension")),
    # Forge's NetworkHooks.openScreen -> player.openMenu through the compat helper
    ("NetworkHooks.openScreen -> Menus.openScreen", lambda t: t
        .replace("NetworkHooks.openScreen(", "Menus.openScreen(")
        .replace("import net.neoforged.neoforge.network.NetworkHooks;\n", "")),
    # NeoForge's ModelEvent.RegisterAdditional only takes ModelResourceLocation
    ("RegisterAdditional(RL) -> ModelResourceLocation", lambda t: re.sub(
        r'event\.register\((RLoc\.create\("[^"]*"\))\)',
        r'event.register(new ModelResourceLocation(\1, ""))', t)),
]


def main():
    dry = "--dry-run" in sys.argv
    files = list(SRC.rglob("*.java"))
    total = 0
    per_rule = {name: 0 for name, _ in RULES}
    for f in files:
        text = f.read_text(encoding="utf-8")
        new = text
        for name, fn in RULES:
            after = fn(new)
            if after != new:
                per_rule[name] += 1
            new = after
        if new != text:
            total += 1
            if not dry:
                f.write_text(new, encoding="utf-8")
    for name, n in per_rule.items():
        print(f"{n:>5} files  {name}")
    print(f"{total} files changed")


if __name__ == "__main__":
    main()
