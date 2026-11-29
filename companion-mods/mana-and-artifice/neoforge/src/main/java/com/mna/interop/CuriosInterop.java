package com.mna.interop;

import com.mna.items.ItemInit;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mna.port.capabilities.Opt;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.apache.commons.lang3.mutable.MutableBoolean;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.SlotTypePreset;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import com.mna.port.ItemHelper;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class CuriosInterop {
    @SubscribeEvent
    public static void clientCurioSetup(FMLClientSetupEvent evt) {
        CuriosRendererRegistry.register(ItemInit.FLUID_JUG.get(), () -> new CurioRenderer());
        CuriosRendererRegistry.register(ItemInit.FLUID_JUG_INFINITE_LAVA.get(), () -> new CurioRenderer());
        CuriosRendererRegistry.register(ItemInit.FLUID_JUG_INFINITE_WATER.get(), () -> new CurioRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_PHYLACTERY.get(), () -> new CurioRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_AMETHYST.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_AUM.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_BLUEICE.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.BONE_SCYTHE.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_CERUBLOSSOM.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_CHIMERITE.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_DESERTNOVA.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_EMERALD.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_GLASS.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_GOLD.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_ICE.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_IRON.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_LAPIS.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_NETHERQUARTZ.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_PRISMARINECRYSTAL.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_PRISMARINESHARD.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_REDSTONE.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_SKULL.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_SKULL_ALT.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_TARMA.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_VINTEUM.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_WAKEBLOOM.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.STAFF_FOX.get(), () -> new StaffRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_AMETHYST.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_AUM.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_BLUEICE.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_CERUBLOSSOM.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_CHIMERITE.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_DESERTNOVA.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_EMERALD.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_GLASS.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_GOLD.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_ICE.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_IRON.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_LAPIS.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_NETHERQUARTZ.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_PRISMARINECRYSTAL.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_PRISMARINESHARD.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_REDSTONE.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_SKULL.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_SKULL_ALT.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_TARMA.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_VINTEUM.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.WAND_WAKEBLOOM.get(), () -> new WandRenderer());
        CuriosRendererRegistry.register(ItemInit.SPELL_BOOK.get(), () -> new BookRenderer());
        CuriosRendererRegistry.register(ItemInit.GRIMOIRE.get(), () -> new BookRenderer());
        CuriosRendererRegistry.register(ItemInit.GRIMOIRE_COUNCIL.get(), () -> new BookRenderer());
        CuriosRendererRegistry.register(ItemInit.GRIMOIRE_DEMON.get(), () -> new BookRenderer());
        CuriosRendererRegistry.register(ItemInit.GRIMOIRE_FEY.get(), () -> new BookRenderer());
        CuriosRendererRegistry.register(ItemInit.GRIMOIRE_UNDEAD.get(), () -> new BookRenderer());
        CuriosRendererRegistry.register(ItemInit.ROTE_BOOK.get(), () -> new BookRenderer());
        CuriosRendererRegistry.register(ItemInit.HAT_FEZ.get(), () -> new HatRenderer());
        CuriosRendererRegistry.register(ItemInit.HAT_LARGE_WITCH.get(), () -> new HatRenderer());
        CuriosRendererRegistry.register(ItemInit.HAT_STYLED_SKULL.get(), () -> new HatRenderer());
        CuriosRendererRegistry.register(ItemInit.HAT_TALL_COWBOY.get(), () -> new HatRenderer());
    }

    public static boolean IsItemInCurioSlot(Item item, LivingEntity entity, SlotTypePreset slot) {
        MutableBoolean exists = new MutableBoolean(false);
        CuriosApi.getCuriosInventory(entity)
            .ifPresent(
                handler -> handler.findFirstCurio(item)
                    .ifPresent(slotResult -> exists.setValue(slotResult.slotContext().identifier().equalsIgnoreCase(slot.getIdentifier())))
            );
        return exists.booleanValue();
    }

    public static Optional<SlotResult> GetSingleItem(LivingEntity entity, Item... items) {
        Optional<SlotResult> output = Optional.empty();
        Optional<ICuriosItemHandler> curioInventory = CuriosApi.getCuriosInventory(entity);
        if (curioInventory.isPresent()) {
            for (Item item : items) {
                Optional<SlotResult> slotRes = curioInventory.get().findFirstCurio(item);
                if (slotRes.isPresent()) {
                    output = slotRes;
                    break;
                }
            }
        }

        return output;
    }

    public static Optional<SlotResult> GetSingleItem(LivingEntity entity, Class<? extends Item> clazz) {
        Optional<SlotResult> output = Optional.empty();
        Optional<ICuriosItemHandler> curioInventory = CuriosApi.getCuriosInventory(entity);
        if (curioInventory.isPresent()) {
            Optional<SlotResult> slotRes = curioInventory.get().findFirstCurio(is -> clazz.isInstance(is.getItem()));
            if (slotRes.isPresent()) {
                output = slotRes;
            }
        }

        return output;
    }

    public static ItemStack GetNthCurio(LivingEntity entity, String identifier, int n) {
        Optional<ICuriosItemHandler> inv = CuriosApi.getCuriosInventory(entity);
        if (inv.isPresent()) {
            Optional<SlotResult> slotResult = inv.get().findCurio(identifier, n);
            if (slotResult.isPresent()) {
                return slotResult.get().stack();
            }
        }

        return ItemStack.EMPTY;
    }

    public static void DamageCurioInSlot(Item item, LivingEntity entity, SlotTypePreset slot, int damage) {
        CuriosApi.getCuriosInventory(entity)
            .ifPresent(
                handler -> handler.findFirstCurio(item)
                    .ifPresent(
                        slotResult -> ItemHelper.hurtAndBreak(slotResult.stack(), damage, entity, damager -> CuriosApi.broadcastCurioBreakEvent(slotResult.slotContext()))
                    )
            );
    }

    public static ItemStack getCurioFromSlot(LivingEntity entity, SlotContext curioSlotContext) {
        Optional<ICuriosItemHandler> inv = CuriosApi.getCuriosInventory(entity);
        if (inv.isPresent()) {
            Optional<SlotResult> slotResult = inv.get().findCurio(curioSlotContext.identifier(), curioSlotContext.index());
            if (slotResult.isPresent()) {
                return slotResult.get().stack();
            }
        }

        return ItemStack.EMPTY;
    }
}
