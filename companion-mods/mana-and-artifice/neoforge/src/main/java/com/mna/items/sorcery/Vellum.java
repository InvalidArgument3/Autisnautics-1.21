package com.mna.items.sorcery;


import net.minecraft.world.item.Item;
import com.mna.api.items.TieredItem;
import com.mna.api.spells.ICanContainSpell;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.items.ItemInit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import com.mna.port.Nbt;

public class Vellum extends TieredItem implements ICanContainSpell {
    public Vellum() {
        super(new Properties());
    }

    @Override
    public ItemStack setSpell(ItemStack stack, ISpellDefinition spell) {
        if (stack.getItem() != this) {
            return stack;
        }

        ItemStack output = new ItemStack(ItemInit.SPELL.get());
        spell.writeToNBT(Nbt.getOrCreateTag(output));
        return output;
    }
}
