package com.mna.items.sorcery;


import net.minecraft.world.item.Item;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.capabilities.IPlayerRoteSpells;
import com.mna.api.faction.IFaction;
import com.mna.api.items.TieredItem;
import com.mna.api.spells.SpellCraftingContext;
import com.mna.api.spells.SpellPartTags;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.api.spells.parts.Shape;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.capabilities.playerdata.rote.PlayerRoteSpellsProvider;
import com.mna.items.ItemInit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;

public class ItemTornJournalPage extends TieredItem {
    public static final String NBT_COMPONENT = "part";
    public static final String NBT_THESIS = "thesis";
    private final boolean isThesis;

    public ItemTornJournalPage(boolean isThesis) {
        super(new Properties().stacksTo(16).rarity(isThesis ? Rarity.UNCOMMON : Rarity.RARE));
        this.isThesis = isThesis;
    }

    public void appendHoverText(ItemStack p_41421_, Item.TooltipContext p_41422_, List<Component> p_41423_, TooltipFlag p_41424_) {
        ISpellComponent comp = this.getComponent(p_41421_);
        if (comp != null) {
            ChatFormatting color = ChatFormatting.WHITE;
            if (comp.getFactionRequirement() != null) {
                color = comp.getFactionRequirement().getTornJournalPageFactionColor();
            }

            if (this.isThesis) {
                p_41423_.add(
                    Component.translatable("item.mna.spell_part_thesis.contains")
                        .withStyle(ChatFormatting.ITALIC)
                        .append(Component.translatable(comp.getRegistryName().toString()).withStyle(color))
                );
            } else {
                p_41423_.add(
                    Component.translatable("item.mna.torn_journal_page.contains")
                        .withStyle(ChatFormatting.ITALIC)
                        .append(Component.translatable(comp.getRegistryName().toString()).withStyle(color))
                );
            }

            Player p = ManaAndArtifice.instance.proxy.getClientPlayer();
            if (p != null) {
                IPlayerRoteSpells rote = Opt.of(PlayerRoteSpellsProvider.get(p)).orElse(null);
                if (rote != null) {
                    if (rote.isRote(comp)) {
                        p_41423_.add(Component.translatable("item.mna.torn_journal_page.rote").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GOLD));
                    } else {
                        p_41423_.add(Component.translatable("item.mna.torn_journal_page.not_rote").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GOLD));
                    }
                }
            }
        } else {
            p_41423_.add(Component.translatable("item.mna.torn_journal_page.empty").withStyle(ChatFormatting.ITALIC));
        }

        super.appendHoverText(p_41421_, p_41422_, p_41423_, p_41424_);
    }

    @Nullable
    public ISpellComponent getComponent(ItemStack stack) {
        if (Nbt.hasTag(stack) && Nbt.getTag(stack).contains("part")) {
            ResourceLocation rLoc = ResourceLocation.parse(Nbt.getTag(stack).getString("part"));
            SpellEffect effect = Registries.SpellEffect.get().getValue(rLoc);
            if (effect != null) {
                return effect;
            }

            Shape shape = Registries.Shape.get().getValue(rLoc);
            return shape != null ? shape : Registries.Modifier.get().getValue(rLoc);
        } else {
            return null;
        }
    }

    public boolean isThesis(ItemStack stack) {
        return !Nbt.hasTag(stack) ? false : Nbt.getTag(stack).getBoolean("thesis");
    }

    public void setComponent(ItemStack stack, ISpellComponent component) {
        Nbt.getOrCreateTag(stack).putString("part", component.getRegistryName().toString());
        Nbt.getOrCreateTag(stack).putBoolean("thesis", this.isThesis);
    }

    public void setRandomComponent(ItemStack stack, @Nullable IFaction faction) {
        ArrayList<ISpellComponent> all = new ArrayList<>();
        SpellCraftingContext ctx = new SpellCraftingContext(null);
        all.addAll(
            Registries.Shape
                .get()
                .getValues()
                .stream()
                .filter(s -> !s.isSilverSpell() && s.isCraftable(ctx) ? faction == null || s.getFactionRequirement() == faction : false)
                .collect(Collectors.toList())
        );
        all.addAll(
            Registries.SpellEffect
                .get()
                .getValues()
                .stream()
                .filter(
                    s -> s.getUseTag() != SpellPartTags.DONOTUSE && !s.isSilverSpell() && s.isCraftable(ctx)
                        ? faction == null || s.getFactionRequirement() == faction
                        : false
                )
                .collect(Collectors.toList())
        );
        all.addAll(
            Registries.Modifier
                .get()
                .getValues()
                .stream()
                .filter(s -> !s.isSilverSpell() && s.isCraftable(ctx) ? faction == null || s.getFactionRequirement() == faction : false)
                .collect(Collectors.toList())
        );
        this.setComponent(stack, all.get((int)(Math.random() * all.size())));
    }

    public static ItemStack getRandomPage(RandomSource random) {
        ItemStack rnd = new ItemStack(ItemInit.TORN_JOURNAL_PAGE.get());
        ItemInit.TORN_JOURNAL_PAGE.get().setRandomComponent(rnd, null);
        return rnd;
    }

    public static ItemStack getRandomPage(Random random, @Nullable IFaction faction) {
        ItemStack rnd = new ItemStack(ItemInit.TORN_JOURNAL_PAGE.get());
        ItemInit.TORN_JOURNAL_PAGE.get().setRandomComponent(rnd, faction);
        return rnd;
    }
}
