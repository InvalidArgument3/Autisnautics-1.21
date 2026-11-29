package com.mna.entities.attributes;

import net.minecraft.world.entity.ai.attributes.Attribute;
import com.mna.port.DeferredRegister;
import com.mna.port.RegistryObject;
import net.minecraft.core.registries.BuiltInRegistries;

public class AttributeInit {
    public static DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(BuiltInRegistries.ATTRIBUTE, "mna");
    public static RegistryObject<Attribute> PERCEPTION_DISTANCE = ATTRIBUTES.register("perception_distance", () -> new AttributePerceptionDistance(8.0));
    public static RegistryObject<Attribute> INTELLIGENCE = ATTRIBUTES.register("intelligence", () -> new AttributeIntelligence(8.0));
    public static RegistryObject<Attribute> RANGED_DAMAGE = ATTRIBUTES.register("ranged_damage", () -> new AttributeRangedDamage(0.0));
}
