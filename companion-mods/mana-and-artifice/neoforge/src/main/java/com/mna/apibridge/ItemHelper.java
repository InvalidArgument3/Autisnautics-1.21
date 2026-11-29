package com.mna.apibridge;

import com.mna.api.items.IItemHelper;
import com.mna.items.sorcery.Grimoire;
import com.mna.items.sorcery.MagicStaff;
import com.mna.items.sorcery.SpellBook;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import com.mna.port.Nbt;

public class ItemHelper implements IItemHelper {
    @Override
    public Item CreateStaff(Properties properties, float attackDamage, float attackSpeed) {
        return new MagicStaff(properties, attackDamage, attackSpeed);
    }

    @Override
    public Item CreateGrimoire(
        Properties properties,
        @Nullable ResourceLocation faction,
        @Nullable ResourceLocation openModel,
        @Nullable ResourceLocation closedModel,
        boolean renderBookInFirstPerson
    ) {
        return new Grimoire(properties, faction, openModel, closedModel, renderBookInFirstPerson);
    }

    @Override
    public Item CreateSpellBook(
        Properties properties, @Nullable ResourceLocation openModel, @Nullable ResourceLocation closedModel, boolean renderBookInFirstPerson
    ) {
        return new SpellBook(properties, openModel, closedModel, renderBookInFirstPerson);
    }

    @Override
    public boolean AreTagsEqual(ItemStack a, ItemStack b) {
        CompoundTag ta = Nbt.getTag(a);
        CompoundTag tb = Nbt.getTag(b);
        return ta != null && !ta.isEmpty() || tb != null && !tb.isEmpty() ? Objects.equals(ta, tb) : true;
    }
}
