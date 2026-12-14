package dev.wyseman.harnessportals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.ComponentItemHandler;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.IPsiBarDisplay;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.exosuit.PsiArmorEvent;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PsiPlayerData;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.armor.ItemPsimetalArmor;
import vazkii.psi.common.item.base.ModDataComponents;
import vazkii.psi.common.item.tool.IPsimetalTool;

/**
 * Isolated Psi capability & Psimetal Exosuit helper for PsiWarriorHarnessItem.
 * Only invoked when Psi is loaded so missing optional dependency never crashes.
 */
public final class PsiCapabilitiesCompat {
    private PsiCapabilitiesCompat() {
    }

    public static boolean isPsiLoaded() {
        return ModList.get().isLoaded("psi");
    }

    public static void registerWarriorCapabilities(RegisterCapabilitiesEvent event, Item warriorItem) {
        if (!isPsiLoaded()) {
            return;
        }
        Inner.register(event, warriorItem);
    }

    public static void regenDurability(ItemStack stack, Entity entity) {
        if (!isPsiLoaded()) {
            return;
        }
        Inner.regen(stack, entity);
    }

    public static void handleArmorEvent(ItemStack stack, Object rawEvent) {
        if (!isPsiLoaded() || !(rawEvent instanceof PsiArmorEvent event)) {
            return;
        }
        Inner.onEvent(stack, event);
    }

    private static final class Inner {
        private static void register(RegisterCapabilitiesEvent event, Item warriorItem) {
            ItemCapability<ISocketable, Void> socketableCap =
                    ItemCapability.createVoid(PsiCapabilities.SOCKETABLE, ISocketable.class);
            ItemCapability<IPsiBarDisplay, Void> barCap =
                    ItemCapability.createVoid(PsiCapabilities.PSI_BAR_DISPLAY, IPsiBarDisplay.class);
            ItemCapability<ISpellAcceptor, Void> acceptorCap =
                    ItemCapability.createVoid(PsiCapabilities.SPELL_ACCEPTOR, ISpellAcceptor.class);

            event.registerItem(socketableCap, (stack, ctx) -> new ItemPsimetalArmor.ArmorSocketable(stack, 3), warriorItem);
            event.registerItem(barCap, (stack, ctx) -> new ItemPsimetalArmor.ArmorSocketable(stack, 3), warriorItem);
            event.registerItem(acceptorCap, (stack, ctx) -> new ItemPsimetalArmor.ArmorSocketable(stack, 3), warriorItem);
            event.registerItem(
                    Capabilities.ItemHandler.ITEM,
                    (stack, ctx) -> new ComponentItemHandler(stack, ModDataComponents.BULLETS.get(), 3),
                    warriorItem
            );
        }

        private static void regen(ItemStack stack, Entity entity) {
            IPsimetalTool.regen(stack, entity);
        }

        private static void onEvent(ItemStack stack, PsiArmorEvent event) {
            if (!PsiArmorEvent.DAMAGE.equals(event.type)) {
                return;
            }
            Player player = event.getEntity();
            if (player == null || !IPsimetalTool.isEnabled(stack)) {
                return;
            }
            ItemStack cad = PsiAPI.getPlayerCAD(player);
            if (cad.isEmpty()) {
                return;
            }
            ISocketable socketable = ISocketable.socketable(stack);
            if (socketable == null) {
                return;
            }
            ItemStack bullet = socketable.getSelectedBullet();
            if (bullet.isEmpty()) {
                return;
            }
            PlayerData data = PsiPlayerData.get(player);
            int timesCast = stack.getOrDefault(ModDataComponents.TIMES_CAST.get(), 0);
            int deduction = (int) (data.calculateDamageDeduction((float) event.damage) * 0.75D);
            ItemCAD.cast(
                    player.level(),
                    player,
                    data,
                    bullet,
                    cad,
                    5,
                    0,
                    0.025F,
                    context -> {
                        context.tool = stack;
                        context.attackingEntity = event.attacker;
                        context.damageTaken = event.damage;
                        context.loopcastIndex = timesCast;
                    },
                    deduction
            );
            stack.set(ModDataComponents.TIMES_CAST.get(), timesCast + 1);
        }
    }
}
