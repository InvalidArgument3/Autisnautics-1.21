package com.mna.items.constructs.parts.arms;



import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import com.mna.api.ManaAndArtificeMod;
import com.mna.api.entities.construct.ConstructCapability;
import com.mna.api.entities.construct.ConstructMaterial;
import com.mna.api.entities.construct.ConstructSlot;
import com.mna.api.entities.construct.ItemConstructPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.NeoForgeMod;

public class ConstructPartGrabberArmRight extends ItemConstructPart {
    private ItemAttributeModifiers defaultModifiers;
    private int reachIncrease;

    public ConstructPartGrabberArmRight(ConstructMaterial material, int reachIncrease) {
        super(material, ConstructSlot.RIGHT_ARM, 1);
        this.reachIncrease = reachIncrease;
    }

    @Override
    public ConstructCapability[] getEnabledCapabilities() {
        return new ConstructCapability[]{ConstructCapability.MELEE_ATTACK, ConstructCapability.PLANT, ConstructCapability.CARRY, ConstructCapability.CRAFT};
    }

    @Override
    public float getAttackDamage() {
        return 1.0F;
    }

    @Override
    public int getAttackSpeedModifier() {
        return 5;
    }

    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        if (this.defaultModifiers == null) {
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            builder.add(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE, new AttributeModifier(com.mna.api.tools.RLoc.create("reach_distance"), this.reachIncrease, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            this.defaultModifiers = builder.build();
        }

        return this.defaultModifiers;
    }
}
