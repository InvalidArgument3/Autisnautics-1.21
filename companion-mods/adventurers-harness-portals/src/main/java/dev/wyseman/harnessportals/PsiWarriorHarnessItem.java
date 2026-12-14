package dev.wyseman.harnessportals;

import com.google.common.base.Suppliers;
import com.kompot.adventurersharness.harness.Harness;
import com.kompot.adventurersharness.harness.HarnessTier;
import com.kompot.adventurersharness.harness.WarriorHarnessItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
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
import vazkii.psi.api.exosuit.IPsiEventArmor;
import vazkii.psi.api.exosuit.PsiArmorEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * Tier 3 Combat Ebony-Ivory Psimetal Exosuit Battle Harness:
 * - Built on psi:psimetal_exosuit_chestplate reinforced with Ebony & Ivory Psimetal,
 *   Hyperclocked CAD Core, Ultradense CAD Battery, and a Nether Star.
 * - Armor: 9 defense, 3.0 toughness, 0.1 knockback resistance, 20 enchantability, fire-resistant.
 * - Native Psimetal Exosuit integration: 3-slot Spell Bullet socket (casts on damage),
 *   Psi-powered self-repair (IPsimetalTool.regen).
 * - Full Netherite Warrior Harness capabilities (6 limbs, Combat + Ranged modes, weapon/ammo slots).
 * - Daemon Overclock III: massive Psi pool/regen, -25% total spell cost, -40% regen cooldown,
 *   2x overflow recovery, +2 hearts, +35% melee compensation, -15% magic/explosion ward.
 */
public class PsiWarriorHarnessItem extends WarriorHarnessItem implements PsiHarnessTiered, IPsiEventArmor {
    public static final int DEFENSE = 9;
    public static final float TOUGHNESS = 3.0F;
    public static final float KNOCKBACK_RESISTANCE = 0.1F;
    public static final int ENCHANTABILITY = 20;

    private static final ResourceLocation LOOKS =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psi_warrior");

    private static final ResourceLocation ARMOR_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/armor/psi_warrior_layer_1.png"
    );

    private static final TagKey<Item> PSIMETAL_INGOTS = TagKey.create(
            Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/psimetal")
    );
    private static final TagKey<Item> EBONY_INGOTS = TagKey.create(
            Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/ebony_psimetal")
    );
    private static final TagKey<Item> IVORY_INGOTS = TagKey.create(
            Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/ivory_psimetal")
    );

    private static final Supplier<ItemAttributeModifiers> ATTRIBUTES = Suppliers.memoize(() -> {
        ResourceLocation id = ResourceLocation.withDefaultNamespace("armor." + ArmorItem.Type.CHESTPLATE.getName());
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, DEFENSE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, TOUGHNESS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .build();
    });

    public PsiWarriorHarnessItem(Item.Properties properties) {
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
    public int psiTier() {
        return 3;
    }

    @Override
    public double baseMaxPsiBonus() {
        return 1000.0D;
    }

    @Override
    public double daemonMaxPsiBonus() {
        return 2000.0D;
    }

    @Override
    public double baseRegenBonus() {
        return 10.0D;
    }

    @Override
    public double daemonRegenBonus() {
        return 15.0D;
    }

    @Override
    public float baseSpellCostReduction() {
        return 0.10F;
    }

    @Override
    public float daemonSpellCostReduction() {
        return 0.15F;
    }

    @Override
    public float daemonRegenCooldownReduction() {
        return 0.40F;
    }

    @Override
    public float daemonOverflowRecoveryBonus() {
        return 1.00F;
    }

    @Override
    public double daemonMaxHealthBonus() {
        return 4.0D;
    }

    @Override
    public double daemonMeleeCompensation() {
        return 0.35D;
    }

    @Override
    public float daemonVectorWard() {
        return 0.15F;
    }

    @Override
    public int capacitorCap() {
        return 1200;
    }

    @Override
    public int capacitorGainPerSec() {
        return 80;
    }

    @Override
    public int baseCapacitorPsiCost() {
        return 60;
    }

    @Override
    public int daemonCapacitorPsiCost() {
        return 40;
    }

    @Override
    public float capacitorPsiThreshold() {
        return 0.55F;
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
        return repair.is(PSIMETAL_INGOTS)
                || repair.is(EBONY_INGOTS)
                || repair.is(IVORY_INGOTS)
                || repair.is(Items.NETHERITE_INGOT);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide()) {
            PsiCapabilitiesCompat.regenDurability(stack, entity);
        }
    }

    @Override
    public void onEvent(ItemStack stack, PsiArmorEvent event) {
        PsiCapabilitiesCompat.handleArmorEvent(stack, event);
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
        if (PsiHarnessFuel.tryBundleInsertOnOther(stack, slot, action, player)) {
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
        if (PsiHarnessFuel.tryBundleInsertOtherOnMe(stack, other, slot, action, player, access)) {
            return true;
        }
        return super.overrideOtherStackedOnMe(stack, other, slot, action, player, access);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Harness.appendTooltip(stack, tooltip);
        tooltip.add(Component.translatable("tooltip.adventurers_harness_portals.psi_warrior_exosuit")
                .withStyle(ChatFormatting.BLUE));
        PsiHarnessEvents.appendPsiTooltips(this, tooltip);
    }
}
