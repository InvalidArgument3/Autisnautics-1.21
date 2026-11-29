package com.mna.items.sorcery;


import net.minecraft.world.item.Item;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.faction.FactionIDs;
import com.mna.api.items.inventory.ISpellBookInventory;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.gui.containers.providers.NamedGrimoire;
import com.mna.items.renderers.books.CouncilGrimoireBookRenderer;
import com.mna.items.renderers.books.DemonGrimoireBookRenderer;
import com.mna.items.renderers.books.FeyGrimoireBookRenderer;
import com.mna.items.renderers.books.GrimoireBookRenderer;
import com.mna.items.renderers.books.UndeadGrimoireBookRenderer;
import com.mna.spells.crafting.SpellRecipe;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import com.mna.port.NonNullLazy;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class Grimoire extends SpellBook {
    private final boolean showSubtitle;
    private final ResourceLocation forFaction;

    public Grimoire() {
        this(null, false);
    }

    public Grimoire(ResourceLocation faction, boolean renderBook) {
        super(renderBook);
        this.tier = faction == null ? 3 : 4;
        this.showSubtitle = faction != null;
        this.forFaction = faction;
    }

    public Grimoire(
        Properties properties,
        @Nullable ResourceLocation faction,
        @Nullable ResourceLocation openModel,
        @Nullable ResourceLocation closedModel,
        boolean renderInFirstPerson
    ) {
        super(properties, openModel, closedModel, renderInFirstPerson);
        this.tier = faction == null ? 3 : 4;
        this.showSubtitle = faction != null;
        this.forFaction = faction;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> {
                        if (Grimoire.this.forFaction == FactionIDs.COUNCIL) {
                            return new CouncilGrimoireBookRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
                        } else if (Grimoire.this.forFaction == FactionIDs.DEMONS) {
                            return new DemonGrimoireBookRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
                        } else if (Grimoire.this.forFaction == FactionIDs.FEY) {
                            return new FeyGrimoireBookRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
                        } else {
                            return Grimoire.this.forFaction == FactionIDs.UNDEAD
                                ? new UndeadGrimoireBookRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
                                : new GrimoireBookRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
                        }
                    }
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }

    @Override
    public MenuProvider getProvider(ItemStack stack) {
        return new NamedGrimoire();
    }

    @Override
    public ISpellBookInventory getInventory(ItemStack item, IPlayerMagic magic) {
        return magic == null ? null : magic.getGrimoireInventory();
    }

    @Override
    public CompoundTag getSpellCompound(ItemStack stack, Player player) {
        if (player == null) {
            return new CompoundTag();
        }

        IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(player)).orElse(null);
        if (magic == null) {
            return new CompoundTag();
        }

        ItemStack selectedStack = magic.getGrimoireInventory().getItem(getActiveSpellSlot(stack));
        return Nbt.getTag(selectedStack);
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        CompoundTag tag = Nbt.getOrCreateTag(stack);
        return tag.contains("cur_spell_use_duration") ? tag.getInt("cur_spell_use_duration") : 9999;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        if (!world.isClientSide) {
            ItemStack bookStack = player.getItemInHand(hand);
            ItemStack selectedStack = this.getSelectedStack(bookStack, player);
            SpellRecipe recipe = SpellRecipe.fromNBT(Nbt.getTag(selectedStack));
            if (recipe.isValid()) {
                CompoundTag bookTag = Nbt.getOrCreateTag(bookStack);
                bookTag.putInt("cur_spell_use_duration", recipe.getMaxChannelTime());
                Nbt.setTag(bookStack, bookTag);
            }
        }

        return super.use(world, player, hand);
    }

    @Override
    protected ItemStack getSelectedStack(ItemStack bookStack, @Nullable Player player) {
        if (bookStack.getItem() instanceof SpellBook) {
            SimpleContainer bookInv = (SimpleContainer)this.getInventory(
                bookStack, player != null ? Opt.of(PlayerMagicProvider.get(player)).orElse(null) : null
            );
            if (bookInv != null) {
                return bookInv.getItem(getActiveSpellSlot(bookStack));
            }
        }

        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        if (this.showSubtitle) {
            tooltip.add(Component.translatable(stack.getDescriptionId() + ".subtitle"));
        }

        super.appendHoverText(stack, worldIn, tooltip, flagIn);
    }

    public int getColor(ItemStack stack) {
        net.minecraft.world.item.component.DyedItemColor dyed = stack.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        return dyed != null ? dyed.rgb() : 5841080;
    }
}
