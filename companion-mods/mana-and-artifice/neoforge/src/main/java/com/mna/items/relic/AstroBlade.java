package com.mna.items.relic;




import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import com.mna.api.items.IRelic;
import com.mna.api.items.IShowHud;
import com.mna.api.spells.ComponentApplicationResult;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedSpellEffect;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.enchantments.framework.EnchantmentInit;
import com.mna.gui.containers.providers.NamedAstroBlade;
import com.mna.inventory.ItemInventoryBase;
import com.mna.items.ItemInit;
import com.mna.items.base.ItemBagBase;
import com.mna.items.filters.ItemFilterGroup;
import com.mna.items.renderers.AstroBladeRenderer;
import com.mna.items.sorcery.ItemSpell;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.ItemAbilities;
import com.mna.port.NonNullLazy;
import org.apache.commons.lang3.mutable.MutableBoolean;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class AstroBlade extends ItemBagBase implements IShowHud, IRelic {
    public static final String NBT_AS_WARDEN = "as_warden";
    private final ArrayList<ResourceKey<Enchantment>> allowedEnchantments = new ArrayList<>();
    public static final int INVENTORY_SIZE = 2;
    public static final int SLOT_HANDLE = 0;
    public static final int SLOT_BLADE = 1;
    private final ItemAttributeModifiers defaultModifiers;

    public AstroBlade() {
        super(new Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(1));
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 10.0, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.4F, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        this.defaultModifiers = builder.build();
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new AstroBladeRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }

    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        var enchantments = book.getOrDefault(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);

        for (var ench : enchantments.keySet()) {
            if (!ench.unwrapKey().map(this.getAllowedEnchantments()::contains).orElse(false)) {
                return false;
            }
        }

        return true;
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, net.minecraft.core.Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(this.getAllowedEnchantments()::contains).orElse(false);
    }

    @Override
    public ItemFilterGroup filterGroup() {
        return ItemFilterGroup.ANY_SPELL;
    }

    @Override
    public MenuProvider getProvider(ItemStack stack) {
        return new NamedAstroBlade(stack);
    }

    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        ItemInventoryBase inv = new ItemInventoryBase(stack);
        ItemStack bladeSlot = inv.getStackInSlot(1);
        if (bladeSlot.getItem() == ItemInit.ENCHANTED_VELLUM.get()) {
            return super.onLeftClickEntity(stack, player, entity);
        }

        if (!bladeSlot.isEmpty() && SpellRecipe.stackContainsSpell(bladeSlot) && !player.level().isClientSide()) {
            SpellRecipe recipe = SpellRecipe.fromNBT(Nbt.getTag(bladeSlot));
            if (recipe.isValid()) {
                MutableBoolean consumed = new MutableBoolean(false);
                Opt.of(PlayerMagicProvider.get(player)).ifPresent(c -> {
                    if (c.getCastingResource().hasEnoughAbsolute(player, recipe.getManaCost())) {
                        c.getCastingResource().consume(player, recipe.getManaCost());
                        consumed.setTrue();
                    }
                });
                if (consumed.getValue()) {
                    SpellSource source = new SpellSource(player, InteractionHand.MAIN_HAND);
                    SpellContext context = new SpellContext(player.level(), recipe);
                    recipe.iterateComponents(
                        c -> {
                            int delay = (int)(c.getValue(com.mna.api.spells.attributes.Attribute.DELAY) * 20.0F);
                            boolean appliedComponent = false;
                            if (delay > 0) {
                                DelayedEventQueue.pushEvent(
                                    player.level(),
                                    new TimedDelayedSpellEffect(c.getPart().getRegistryName().toString(), delay, source, new SpellTarget(entity), c, context)
                                );
                                appliedComponent = true;
                            } else if (c.getPart().ApplyEffect(source, new SpellTarget(entity), c, context) == ComponentApplicationResult.SUCCESS) {
                                appliedComponent = true;
                            }

                            if (appliedComponent) {
                                SpellCaster.addComponentRoteProgress(player, c.getPart());
                            }
                        }
                    );
                }
            }
        }

        return super.onLeftClickEntity(stack, player, entity);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        if (!world.isClientSide) {
            ItemStack held = player.getItemInHand(hand);
            if (this.openGuiIfModifierPressed(held, player, world)) {
                return new InteractionResultHolder<>(InteractionResult.SUCCESS, held);
            }

            ItemInventoryBase inv = new ItemInventoryBase(held);
            ItemStack hiltSlot = inv.getStackInSlot(0);
            if (hiltSlot.getItem() == ItemInit.ENCHANTED_VELLUM.get()) {
                return new InteractionResultHolder<>(InteractionResult.PASS, player.getItemInHand(hand));
            }

            if (!hiltSlot.isEmpty()) {
                ItemSpell.castSpellOnUse(hiltSlot, world, player, hand, this::shouldConsumeMana);
                return new InteractionResultHolder<>(InteractionResult.SUCCESS, held);
            }
        }

        return new InteractionResultHolder<>(InteractionResult.PASS, player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        tooltip.add(Component.translatable("item.mna.astro_blade.lore_1").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.mna.astro_blade.lore_2").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("  "));
        super.appendHoverText(stack, worldIn, tooltip, flagIn);
    }

    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return this.defaultModifiers;
    }

    @Override
    public int getUseDuration(ItemStack p_41454_, net.minecraft.world.entity.LivingEntity entity) {
        return 99999;
    }

    public void onUseTick(Level pLevel, LivingEntity player, ItemStack stack, int count) {
        if (player instanceof Player) {
            ItemSpell.castSpellOnChannelTick(stack, (Player)player, count, this::shouldConsumeChanneledMana);
        }
    }

    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entityLiving) {
        if (entityLiving instanceof Player) {
            ((Player)entityLiving).releaseUsingItem();
        }

        return stack;
    }

    public float getDestroySpeed(ItemStack pStack, BlockState pState) {
        if (pState.is(Blocks.COBWEB)) {
            return 15.0F;
        } else {
            return pState.is(BlockTags.SWORD_EFFICIENT) ? 1.5F : 1.0F;
        }
    }

    public boolean isCorrectToolForDrops(BlockState pBlock) {
        return pBlock.is(Blocks.COBWEB);
    }

    public boolean canPerformAction(ItemStack stack, ItemAbility toolAction) {
        return ItemAbilities.DEFAULT_SWORD_ACTIONS.contains(toolAction);
    }

    protected ArrayList<ResourceKey<Enchantment>> getAllowedEnchantments() {
        this.allowedEnchantments.clear();
        if (this.allowedEnchantments.size() == 0) {
            this.allowedEnchantments.add(Enchantments.BANE_OF_ARTHROPODS);
            this.allowedEnchantments.add(Enchantments.FIRE_ASPECT);
            this.allowedEnchantments.add(Enchantments.KNOCKBACK);
            this.allowedEnchantments.add(Enchantments.LOOTING);
            this.allowedEnchantments.add(Enchantments.SMITE);
            this.allowedEnchantments.add(EnchantmentInit.BEHEADING.getKey());
            this.allowedEnchantments.add(EnchantmentInit.DURATION_MOD.getKey());
            this.allowedEnchantments.add(EnchantmentInit.RANGE_MOD.getKey());
            this.allowedEnchantments.add(EnchantmentInit.SPEED_MOD.getKey());
            this.allowedEnchantments.add(Enchantments.AQUA_AFFINITY);
            this.allowedEnchantments.add(Enchantments.CHANNELING);
            this.allowedEnchantments.add(Enchantments.EFFICIENCY);
            this.allowedEnchantments.add(Enchantments.FLAME);
            this.allowedEnchantments.add(Enchantments.LOYALTY);
            this.allowedEnchantments.add(Enchantments.LURE);
            this.allowedEnchantments.add(Enchantments.POWER);
            this.allowedEnchantments.add(Enchantments.QUICK_CHARGE);
            this.allowedEnchantments.add(Enchantments.THORNS);
            this.allowedEnchantments.add(Enchantments.FROST_WALKER);
            this.allowedEnchantments.add(Enchantments.SHARPNESS);
            this.allowedEnchantments.add(Enchantments.SWEEPING_EDGE);
        }

        return this.allowedEnchantments;
    }

    protected boolean shouldConsumeMana(ItemStack stack) {
        return true;
    }

    protected boolean shouldConsumeChanneledMana(Player player, ItemStack stack) {
        return true;
    }
}
