package com.mna.items.artifice.curio;


import net.minecraft.world.item.Item;
import com.mna.api.faction.IFaction;
import com.mna.api.items.ChargeableItem;
import com.mna.factions.Factions;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import com.mna.port.ItemHelper;

public class TrickeryBracelet extends ChargeableItem implements IPreEnchantedItem<TrickeryBracelet> {
    private static final float MAX_IRE = 1.6666666E-4F;
    private static final AttributeModifier TRICKERY_SPEED_BOOST = new AttributeModifier(
        com.mna.api.tools.RLoc.create("trickery_speed_boost"), 0.25, Operation.ADD_VALUE
    );

    public TrickeryBracelet() {
        super(new Properties().setNoRepair().rarity(Rarity.UNCOMMON), 6000.0F);
    }

    @Override
    public float getMaxIre() {
        return 1.6666666E-4F;
    }

    @Override
    protected boolean tickEffect(ItemStack stack, Player player, Level world, int slot, float mana, boolean selected) {
        if (player.isCrouching()) {
            Curios.findFirstCurio(player, this)
                .ifPresent(t -> ItemHelper.hurtAndBreak(t.stack(), 1, player, damager -> Curios.onBrokenCurio(t.slotContext())));
            return true;
        } else {
            return false;
        }
    }

    @Override
    public IFaction getFaction() {
        return Factions.FEY;
    }

    public static void ApplyMoveSpeed(Player player) {
        AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!attr.hasModifier(TRICKERY_SPEED_BOOST.id())) {
            attr.addTransientModifier(TRICKERY_SPEED_BOOST);
        }
    }

    public static void RemoveMoveSpeed(Player player) {
        AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr.hasModifier(TRICKERY_SPEED_BOOST.id())) {
            attr.removeModifier(TRICKERY_SPEED_BOOST.id());
        }
    }
}
