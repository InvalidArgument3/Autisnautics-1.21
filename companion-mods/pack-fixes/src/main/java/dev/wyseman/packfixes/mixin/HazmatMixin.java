package dev.wyseman.packfixes.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.nred.nuclearcraft.radiation.RadiationHelper", remap=false)
abstract class HazmatMixin {
    @Unique private static final ResourceLocation CROSS = ResourceLocation.parse("infernalcross:dimension");

    @Unique
    private static boolean packfixes$wears(LivingEntity entity, EquipmentSlot slot, String path) {
        var id = BuiltInRegistries.ITEM.getKey(entity.getItemBySlot(slot).getItem());
        return id.getNamespace().equals("sta") && id.getPath().equals(path);
    }

    // Leave internal contamination and resistance-bypassing sources to NuclearCraft.
    @Inject(method="addRadsToEntity(Lcom/nred/nuclearcraft/capability/radiation/entity/IEntityRads;Lnet/minecraft/world/entity/LivingEntity;DZZD)D",
        at=@At("HEAD"), cancellable=true)
    private static void packfixes$shield(@Coerce Object rads, LivingEntity entity, double amount,
            boolean ignoreResistance, boolean ignoreEnvironment, double rate, CallbackInfoReturnable<Double> result) {
        if (ignoreResistance || ignoreEnvironment || amount <= 0 || entity == null
                || !CROSS.equals(entity.level().dimension().location())) return;
        if (packfixes$wears(entity, EquipmentSlot.HEAD, "hazmat_hood")
                && packfixes$wears(entity, EquipmentSlot.CHEST, "hazmat_suit")
                && packfixes$wears(entity, EquipmentSlot.LEGS, "hazmat_trousers")
                && packfixes$wears(entity, EquipmentSlot.FEET, "hazmat_boots"))
            result.setReturnValue(0.0);
    }
}
