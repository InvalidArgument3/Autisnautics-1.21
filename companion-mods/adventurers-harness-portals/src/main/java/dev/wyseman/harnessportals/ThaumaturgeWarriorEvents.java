package dev.wyseman.harnessportals;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Grants the Void-Robe Thaumaturge's Battle Harness a Thaumium Fortress-style
 * 15% arcane/fire ward against magic (WITCH_RESISTANT_TO) and fire damage while worn.
 */
@EventBusSubscriber(modid = AdventurersHarnessPortals.MOD_ID)
public final class ThaumaturgeWarriorEvents {
    private ThaumaturgeWarriorEvents() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ThaumaturgeWarriorHarnessItem)) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO) || event.getSource().is(DamageTypeTags.IS_FIRE)) {
            event.setAmount(event.getAmount() * (1.0F - ThaumaturgeWarriorHarnessItem.MAGIC_FIRE_WARD));
        }
    }
}
