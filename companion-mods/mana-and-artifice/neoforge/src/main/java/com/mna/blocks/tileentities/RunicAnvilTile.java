package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.blocks.tile.TileEntityWithInventory;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.events.RunicAnvilShouldActivateEvent;
import com.mna.blocks.runeforging.RunicAnvilBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.enchantments.auras.Aura;
import com.mna.events.EventDispatcher;
import com.mna.items.ItemInit;
import com.mna.items.armor.BrokenMageArmor;
import com.mna.items.ritual.PractitionersPatch;
import com.mna.items.ritual.PractitionersPouch;
import com.mna.items.ritual.PractitionersPouchPatches;
import com.mna.items.runes.Rune;
import com.mna.items.runes.RunePattern;
import com.mna.recipes.RecipeInit;
import com.mna.recipes.manaweaving.ManaweavingRecipe;
import com.mna.recipes.runeforging.RuneforgingRecipe;
import com.mna.tools.ContainerTools;
import com.mna.tools.InventoryUtilities;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IBlockEntityExtension;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

public class RunicAnvilTile extends TileEntityWithInventory implements IBlockEntityExtension, WorldlyContainer, GeoBlockEntity {
    private static final int MAX_ITEMS = 2;
    public static final int PATTERN_SLOT_INDEX = 0;
    public static final int MATERIAL_SLOT_INDEX = 1;
    public static final int TOOL_SLOT_INDEX = 2;
    public static final int ADVANCE_RESPONSE_ADVANCED = 0;
    public static final int ADVANCE_RESPONSE_NO_MATCH = 1;
    public static final int ADVANCE_RESPONSE_LOW_TIER = 2;
    public static final int ADVANCE_RESPONSE_CLIENT_WORLD = 3;
    public static final int ADVANCE_RESPONSE_CRAFTING_COMPLETE = 4;
    public static final int ADVANCE_RESPONSE_EVENT_CANCELED = 5;
    public int craftProgress = 0;
    public int maxCraftProgress = 10;
    private ItemStack __cachedRecipeOutput = ItemStack.EMPTY;
    private RuneforgingRecipe __cachedRecipe;
    private Optional<ManaweavingRecipe> __cachedEnchantRecipe;
    private boolean autoCacheRecipe = true;
    private boolean settingCraftOutput = false;
    private AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

    public RunicAnvilTile(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
        super(tileEntityTypeIn, pos, state, 2);
        this.__cachedRecipeOutput = ItemStack.EMPTY;
    }

    public RunicAnvilTile(BlockPos pos, BlockState state) {
        this(TileEntityInit.RUNIC_ANVIL.get(), pos, state);
    }

    public int advanceCrafting(Player crafter, int playerTier) {
        return this.advanceCrafting(crafter, playerTier, true);
    }

    public int advanceCrafting(Player crafter, int playerTier, boolean allowDurability) {
        int cacheResponse = this.cacheRecipe(crafter, playerTier);
        if (this.getLevel().isClientSide()) {
            return 3;
        }

        if (this.__cachedRecipeOutput.isEmpty()) {
            return cacheResponse;
        }

        this.craftProgress++;
        int targetProgress = this.getMaxCraftProgress();
        if (this.craftProgress < targetProgress) {
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 2);
            return 0;
        }

        this.craftProgress = 0;
        if (this.__cachedRecipe != null) {
            if (!EventDispatcher.DispatchRuneforgeCraft(this.__cachedRecipe, this.__cachedRecipeOutput, crafter)) {
                return 5;
            }
        } else if ((this.__cachedEnchantRecipe != null || this.__cachedRecipeOutput.getEnchantments().size() > 0)
            && !EventDispatcher.DispatchRuneforgeEnchant(this.__cachedRecipeOutput, crafter)) {
            return 5;
        }

        this.completeCraftingAndReset(crafter, allowDurability);
        this.getLevel().setBlockAndUpdate(this.getBlockPos(), (BlockState)this.getBlockState().setValue(RunicAnvilBlock.ACTIVE, false));
        this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 2);
        return 4;
    }

    private void completeCraftingAndReset(Player crafter, boolean allowPatternDurability) {
        this.settingCraftOutput = true;
        if (this.__cachedRecipe != null) {
            for (ItemStack byproduct : this.__cachedRecipe.rollByproducts(this.level.getRandom())) {
                InventoryUtilities.DropItemAt(byproduct, Vec3.atCenterOf(this.getBlockPos().above()), this.level, true);
            }
        }

        ItemStack patternStack = this.getItem(0);
        if (!allowPatternDurability || !(patternStack.getItem() instanceof RunePattern)) {
            this.setItem(0, this.__cachedRecipeOutput);
            this.setItem(1, ItemStack.EMPTY);
        } else if (!RunePattern.incrementDamage(patternStack)) {
            this.setItem(1, this.__cachedRecipeOutput);
        } else {
            this.getLevel().playSound(null, this.getBlockPos(), SoundEvents.NETHER_BRICKS_BREAK, SoundSource.BLOCKS, 1.0F, (float)(0.8 + Math.random() * 0.4));
            this.setItem(0, this.__cachedRecipeOutput);
            this.setItem(1, ItemStack.EMPTY);
        }

        this.settingCraftOutput = false;
        if (crafter != null & crafter instanceof ServerPlayer) {
            CustomAdvancementTriggers.RUNIC_ANVIL_CRAFT.trigger((ServerPlayer)crafter, this.getItem(0));
        }

        this.__cachedRecipeOutput = ItemStack.EMPTY;
        this.__cachedRecipe = null;
        this.__cachedEnchantRecipe = null;
    }

    public int getMaxCraftProgress() {
        return this.__cachedRecipe != null ? this.__cachedRecipe.getHits() : this.maxCraftProgress;
    }

    private int cacheRecipe(Player player, int playerTier) {
        int output = 1;
        if (this.cacheSpecialRecipes(playerTier)) {
            boolean isActive = (Boolean)this.getBlockState().getValue(RunicAnvilBlock.ACTIVE);
            if (!isActive) {
                this.getLevel().setBlock(this.worldPosition, (BlockState)this.getBlockState().setValue(RunicAnvilBlock.ACTIVE, true), 3);
            }
        } else {
            net.minecraft.world.item.crafting.CraftingInput inv = this.createDummyCraftingInventory();
            this.__cachedRecipe = this.getLevel().getRecipeManager().getRecipeFor(RecipeInit.RUNEFORGING_TYPE.get(), inv, this.level).map(net.minecraft.world.item.crafting.RecipeHolder::value).orElse(null);
            this.__cachedRecipeOutput = ItemStack.EMPTY;
            if (this.__cachedRecipe == null) {
                ItemStack rune = this.getItem(1);
                if (!rune.isEmpty()) {
                    output = this.cacheEnchantRecipe(rune, player, playerTier);
                }
            } else if (this.__cachedRecipe.getTier() <= playerTier) {
                this.__cachedRecipeOutput = this.__cachedRecipe.getResultItem();
                output = 0;
            } else {
                this.__cachedRecipe = null;
                this.__cachedRecipeOutput = ItemStack.EMPTY;
                output = 2;
            }

            boolean isActive = (Boolean)this.getBlockState().getValue(RunicAnvilBlock.ACTIVE);
            if (!this.__cachedRecipeOutput.isEmpty()) {
                if (!isActive) {
                    this.getLevel().setBlock(this.worldPosition, (BlockState)this.getBlockState().setValue(RunicAnvilBlock.ACTIVE, true), 3);
                }
            } else if (isActive) {
                this.level.setBlock(this.worldPosition, (BlockState)this.getBlockState().setValue(RunicAnvilBlock.ACTIVE, false), 0);
            }
        }

        this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        return output;
    }

    private int cacheEnchantRecipe(ItemStack rune, Player player, int playerTier) {
        net.minecraft.world.item.enchantment.ItemEnchantments enchantments = rune.getTagEnchantments();
        if (enchantments.isEmpty()) {
            this.__cachedEnchantRecipe = Optional.empty();
            this.__cachedRecipeOutput = ItemStack.EMPTY;
            return 1;
        }

        this.__cachedEnchantRecipe = this.getLevel()
            .getRecipeManager()
            .getRecipes()
            .stream()
            .filter(r -> r.value().getType() == RecipeInit.MANAWEAVING_RECIPE_TYPE.get() && ((ManaweavingRecipe)r.value()).matches(enchantments))
            .map(r -> (ManaweavingRecipe)r.value())
            .findFirst();
        int highestEnchantmentLevel = 0;

        for (var entry : enchantments.entrySet()) {
            if (entry.getIntValue() > highestEnchantmentLevel) {
                highestEnchantmentLevel = entry.getIntValue();
            }
        }

        int freeformTier = 5;
        if (highestEnchantmentLevel <= 2) {
            freeformTier = 3;
        } else if (highestEnchantmentLevel <= 4) {
            freeformTier = 4;
        }

        if (rune.getItem() == ItemInit.RUNE_PROJECTION.get() && GeneralConfigValues.ProjectionCanEnchantAnything) {
            this.__cachedEnchantRecipe = Optional.empty();
            freeformTier = 1;
        }

        if ((!this.__cachedEnchantRecipe.isPresent() || this.__cachedEnchantRecipe.get().getTier() <= playerTier)
            && (this.__cachedEnchantRecipe.isPresent() || playerTier >= freeformTier)) {
            this.__cachedRecipeOutput = this.getItem(0).copy();
            boolean compatible = true;

            for (var e : enchantments.entrySet()) {
                Aura aura = com.mna.enchantments.framework.EnchantmentInit.AURAS.stream()
                    .filter(h -> e.getKey().is(h.getKey()))
                    .map(com.mna.port.EnchantmentHolder::get)
                    .findFirst().orElse(null);
                if (player != null && aura != null && !aura.canEnchant(this.__cachedRecipeOutput, player)) {
                    compatible = false;
                    break;
                }

                if (!e.getKey().value().canEnchant(this.__cachedRecipeOutput)) {
                    compatible = false;
                    break;
                }
            }

            net.minecraft.world.item.enchantment.ItemEnchantments existingEnchants = this.__cachedRecipeOutput.getTagEnchantments();

            for (var ee : existingEnchants.entrySet()) {
                for (var e : enchantments.entrySet()) {
                    if (!e.getKey().equals(ee.getKey()) || e.getIntValue() <= ee.getIntValue()) {
                        Aura aura = com.mna.enchantments.framework.EnchantmentInit.AURAS.stream()
                            .filter(h -> e.getKey().is(h.getKey()))
                            .map(com.mna.port.EnchantmentHolder::get)
                            .findFirst().orElse(null);
                        if (player != null && aura != null && !aura.canEnchant(this.__cachedRecipeOutput, player)) {
                            compatible = false;
                            break;
                        }

                        if (!e.getKey().value().canEnchant(this.__cachedRecipeOutput)) {
                            compatible = false;
                            break;
                        }

                        if (e.getKey().equals(ee.getKey()) && e.getIntValue() <= ee.getIntValue()) {
                            compatible = false;
                            break;
                        }

                        if (player != null && aura != null && !aura.isCompatibleWith(ee.getKey().value(), player)) {
                            compatible = false;
                            break;
                        }

                        if (!Enchantment.areCompatible(e.getKey(), ee.getKey())) {
                            compatible = false;
                            break;
                        }
                    }
                }
            }

            if (compatible) {
                net.minecraft.world.item.enchantment.ItemEnchantments.Mutable merged = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(enchantments);
                existingEnchants.entrySet().forEach(ee -> {
                    if (merged.getLevel(ee.getKey()) < ee.getIntValue()) {
                        merged.set(ee.getKey(), ee.getIntValue());
                    }
                });
                EnchantmentHelper.setEnchantments(this.__cachedRecipeOutput, merged.toImmutable());
                return 0;
            } else {
                this.__cachedRecipeOutput = ItemStack.EMPTY;
                return 1;
            }
        } else {
            this.__cachedEnchantRecipe = null;
            this.__cachedRecipeOutput = ItemStack.EMPTY;
            return 2;
        }
    }

    private boolean cacheSpecialRecipes(int playerTier) {
        RunicAnvilShouldActivateEvent event = new RunicAnvilShouldActivateEvent(this.getItem(0), this.getItem(1));
        NeoForge.EVENT_BUS.post(event);
        return event.isAllowed() ? true : this.cachePouch() || this.cachePattern() || this.cacheRepairs();
    }

    private boolean cacheRepairs() {
        ItemStack armorStack = this.getItem(0);
        if (armorStack.getItem() instanceof BrokenMageArmor && BrokenMageArmor.hasRestore(armorStack)) {
            ItemStack patchStack = this.getItem(1);
            return patchStack.getItem() == ItemInit.INFUSED_SILK.get();
        } else {
            return false;
        }
    }

    private boolean cachePouch() {
        ItemStack pouchStack = this.getItem(0);
        if (!(pouchStack.getItem() instanceof PractitionersPouch)) {
            return false;
        }

        ItemStack patchStack = this.getItem(1);
        if (!(patchStack.getItem() instanceof PractitionersPatch)) {
            return false;
        }

        PractitionersPouchPatches patch = ((PractitionersPatch)patchStack.getItem()).getPatch();
        int patchLevel = ((PractitionersPatch)patchStack.getItem()).getLevel();
        return ((PractitionersPouch)pouchStack.getItem()).getPatchLevel(pouchStack, patch) >= patchLevel
            ? false
            : ((PractitionersPouch)pouchStack.getItem()).countAppliedPatchesForLimit(pouchStack, patchStack) < 4;
    }

    private boolean cachePattern() {
        ItemStack runeStack = this.getItem(0);
        if (!(runeStack.getItem() instanceof Rune)) {
            return false;
        }

        ItemStack patchStack = this.getItem(1);
        return patchStack.getItem() == Items.PAPER;
    }

    public ItemStack getOutputStack() {
        return this.__cachedRecipeOutput;
    }

    @Nullable
    public RuneforgingRecipe getCachedRecipe() {
        return this.__cachedRecipe;
    }

    private net.minecraft.world.item.crafting.CraftingInput createDummyCraftingInventory() {
        return ContainerTools.createTemporaryInput(2, 1, java.util.List.of(this.getItem(0), this.getItem(1)));
    }

    @Override
    public void saveAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        super.saveAdditional(compound, pRegistries);
        compound.putInt("craft_progress", this.craftProgress);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        this.craftProgress = compound.getInt("craft_progress");
        super.loadAdditional(compound, pRegistries);
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag base = super.getUpdateTag(pRegistries);
        base.put("invSync_1", this.getItem(0).saveOptional(pRegistries));
        base.put("invSync_2", this.getItem(1).saveOptional(pRegistries));
        base.putInt("craft_progress", this.craftProgress);
        return base;
    }

    
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        CompoundTag sub = tag.getCompound("invSync_1");
        this.setItem(0, ItemStack.parseOptional(registries, sub));
        CompoundTag sub2 = tag.getCompound("invSync_2");
        this.setItem(1, ItemStack.parseOptional(registries, sub2));
        this.craftProgress = tag.getInt("craft_progress");
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    
    public void onDataPacket(Connection conn, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag data = pkt.getTag();
        CompoundTag sub = data.getCompound("invSync_1");
        this.setItem(0, ItemStack.parseOptional(registries, sub));
        CompoundTag sub2 = data.getCompound("invSync_2");
        this.setItem(1, ItemStack.parseOptional(registries, sub2));
        this.craftProgress = data.getInt("craft_progress");
    }

    @Override
    public int getContainerSize() {
        return 2;
    }

    public int getMaxStackSize() {
        return this.settingCraftOutput ? 64 : 1;
    }

    public boolean pushItemStack(ItemStack stack, Player player, int playerTier) {
        if (stack.getCount() != 1) {
            return false;
        } else if (this.getItem(0).isEmpty()) {
            this.setItem(0, stack);
            return true;
        } else if (this.getItem(1).isEmpty()) {
            this.setInventorySlotContentsNoCache(1, stack);
            this.cacheRecipe(player, playerTier);
            return true;
        } else {
            return false;
        }
    }

    private void setInventorySlotContentsNoCache(int index, ItemStack stack) {
        this.autoCacheRecipe = false;
        this.setItem(index, stack);
        this.autoCacheRecipe = true;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        super.setItem(index, stack);
        if (this.autoCacheRecipe) {
            this.cacheRecipe(null, 5);
        }
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        return this.removeItemNoUpdate(index);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack output = super.removeItemNoUpdate(index);
        if (!output.isEmpty() && this.autoCacheRecipe) {
            this.cacheRecipe(null, 5);
        }

        return output;
    }

    public ItemStack popItemStack() {
        if (this.craftProgress > 0) {
            return ItemStack.EMPTY;
        } else {
            this.__cachedRecipeOutput = ItemStack.EMPTY;
            if (!this.getItem(1).isEmpty()) {
                return this.removeItemNoUpdate(1);
            } else {
                return !this.getItem(0).isEmpty() ? this.removeItemNoUpdate(0) : ItemStack.EMPTY;
            }
        }
    }

    public ItemStack[] getDisplayedItems() {
        return new ItemStack[]{this.getItem(0), this.getItem(1)};
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack itemStackIn, Direction direction) {
        if (itemStackIn.getCount() != 1) {
            return false;
        } else if (index == 1) {
            return !this.getItem(0).isEmpty() && this.getItem(1).isEmpty();
        } else {
            return index != 0 ? false : this.getItem(1).isEmpty() && this.getItem(0).isEmpty();
        }
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        if (!ItemStack.matches(this.getItem(index), stack)) {
            return false;
        } else if (index != 0) {
            return index == 1 ? !this.getItem(1).isEmpty() : false;
        } else {
            return this.getItem(1).isEmpty() && !this.getItem(0).isEmpty();
        }
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[]{0, 1};
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        registrar.add(
            new AnimationController<>(
                this,
                state -> this.getBlockState().getValue(RunicAnvilBlock.ACTIVE)
                    ? state.setAndContinue(RawAnimation.begin().thenPlay("animation.anvil_armature.in").thenLoop("animation.anvil_armature.idle"))
                    : state.setAndContinue(RawAnimation.begin().thenPlay("animation.anvil_armature.out").thenLoop("animation.anvil_armature.hidden"))
            )
        );
    }
}
