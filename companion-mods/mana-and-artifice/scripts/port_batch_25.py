from pathlib import Path

root = Path(r"U:\Games-NVME\Prism Launcher\instances\Autisnautics 1.21\minecraft\port\mana-and-artifice\neoforge\src\main\java\com\mna")

reps = [
    ("gui/radial/components/ItemStackRadialMenuItem.java", ".hasCustomHoverName()", ".has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)"),
    ("entities/constructs/ai/conditionals/ConstructHasName.java", ".hasCustomHoverName()", ".has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)"),
    ("entities/rituals/Ritual.java", "this.cachedDynamicStack.serializeNBT()", "this.cachedDynamicStack.saveOptional(net.minecraft.core.RegistryAccess.EMPTY)"),
    ("api/particles/parameters/ParticleItemStack.java", ".serializeNBT()", ".saveOptional(net.minecraft.core.RegistryAccess.EMPTY)"),
    ("entities/constructs/animated/Construct.java", ".getFeetBlockState()", ".getInBlockState()"),
    ("entities/faction/Deathcap.java", ".getFeetBlockState()", ".getInBlockState()"),
    ("effects/beneficial/EffectMistForm.java", ".getFeetBlockState()", ".getInBlockState()"),
    ("items/manaweaving/ItemManaweaverWand.java", 'NbtUtils.readBlockPos(Nbt.getTag(stack).getCompound("altar_location"))', 'NbtUtils.readBlockPos(Nbt.getTag(stack), "altar_location").orElse(null)'),
    ("items/artifice/ThaumaturgicCompass.java", 'NbtUtils.readBlockPos(Nbt.getTag(stack).getCompound("LodestonePos"))', 'NbtUtils.readBlockPos(Nbt.getTag(stack), "LodestonePos").orElse(null)'),
    ("enchantments/Cloudstep.java", "this.category.canEnchant(pStack.getItem())", "(pStack.getItem() instanceof net.minecraft.world.item.ArmorItem a && a.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.FEET)"),
    ("enchantments/Bouncing.java", "this.category.canEnchant(pStack.getItem())", "(pStack.getItem() instanceof net.minecraft.world.item.ArmorItem a && a.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.FEET)"),
    ("enchantments/TransitoryStep.java", "this.category.canEnchant(pStack.getItem())", "(pStack.getItem() instanceof net.minecraft.world.item.ArmorItem a && a.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.FEET)"),
]

for rel, old, new in reps:
    p = root / rel
    t = p.read_text(encoding="utf-8")
    if old in t:
        p.write_text(t.replace(old, new), encoding="utf-8")
        print("Updated", rel)
