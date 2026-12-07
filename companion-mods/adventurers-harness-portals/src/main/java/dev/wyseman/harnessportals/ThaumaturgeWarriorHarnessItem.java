package dev.wyseman.harnessportals;

import com.google.common.base.Suppliers;
import com.kompot.adventurersharness.harness.Harness;
import com.kompot.adventurersharness.harness.HarnessTier;
import com.kompot.adventurersharness.harness.WarriorHarnessItem;
import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

/**
 * Combat Void-Robe Thaumaturge's Harness:
 * - Built on the high-tier Void Thaumaturge Robe (thaumaturge:void_robe_chest)
 *   reinforced with Thaumium/Fortress combat plating and Void Metal limbs.
 * - Armor: 9 defense (Void Robe), 3.0 toughness (Thaumium Fortress), 0.1 knockback resistance
 * - Enchantability: 25 (Thaumium / Fortress signature arcane enchantability)
 * - Bonuses: 5% Vis Discount (IVisDiscountGear), Void Self-Repair (1 durability/sec),
 *   15% Magic & Fire damage ward (ThaumaturgeWarriorEvents), Runic Shielding compatible.
 * - Full Netherite Warrior Harness capabilities (6 limbs, Combat + Ranged modes, weapon/ammo slots).
 */
public class ThaumaturgeWarriorHarnessItem extends WarriorHarnessItem implements IVisDiscountGear {
    public static final int DEFENSE = 9;
    public static final float TOUGHNESS = 3.0F;
    public static final float KNOCKBACK_RESISTANCE = 0.1F;
    public static final int ENCHANTABILITY = 25;
    public static final int VIS_DISCOUNT = 5;
    public static final float MAGIC_FIRE_WARD = 0.15F;

    private static final ResourceLocation LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "thaumaturge_warrior");

    private static final ResourceLocation ARMOR_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/armor/thaumaturge_warrior_layer_1.png"
    );

    private static final TagKey<Item> VOID_INGOTS = TagKey.create(
            Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/void_metal")
    );
    private static final TagKey<Item> THAUMIUM_INGOTS = TagKey.create(
            Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/thaumium")
    );

    private static final Supplier<ItemAttributeModifiers> ATTRIBUTES = Suppliers.memoize(() -> {
        ResourceLocation id = ResourceLocation.withDefaultNamespace("armor." + ArmorItem.Type.CHESTPLATE.getName());
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, DEFENSE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, TOUGHNESS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .build();
    });

    public ThaumaturgeWarriorHarnessItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public HarnessTier tier() {
        return HarnessTier.NETHERITE;
    }

    @Override
    public ResourceLocation looks() {
        return LOOKS;
    }

    @Override
    public int getDefense() {
        return DEFENSE;
    }

    @Override
    public float getToughness() {
        return TOUGHNESS;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return ATTRIBUTES.get();
    }

    @Override
    public int getEnchantmentValue() {
        return ENCHANTABILITY;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(VOID_INGOTS) || repair.is(THAUMIUM_INGOTS) || repair.is(Items.NETHERITE_INGOT);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return VIS_DISCOUNT;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide() && entity instanceof LivingEntity && stack.isDamaged() && entity.tickCount % 20 == 0) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    @Override
    public ResourceLocation getArmorTexture(
            ItemStack stack,
            Entity entity,
            EquipmentSlot slot,
            ArmorMaterial.Layer layer,
            boolean innerModel
    ) {
        return ARMOR_TEXTURE;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (ThaumaturgeCrystalFuel.tryBundleInsertOnOther(stack, slot, action, player)) {
            return true;
        }
        return super.overrideStackedOnOther(stack, slot, action, player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(
            ItemStack stack,
            ItemStack other,
            Slot slot,
            ClickAction action,
            Player player,
            SlotAccess access
    ) {
        if (ThaumaturgeCrystalFuel.tryBundleInsertOtherOnMe(stack, other, slot, action, player, access)) {
            return true;
        }
        return super.overrideOtherStackedOnMe(stack, other, slot, action, player, access);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Harness.appendTooltip(stack, tooltip);
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_warrior_vis", VIS_DISCOUNT)
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_warrior_ward", Math.round(MAGIC_FIRE_WARD * 100))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_crystal_fuel")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.thaumaturge_warrior_repair")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
