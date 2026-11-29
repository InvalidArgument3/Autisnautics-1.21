package com.mna.blocks.tileentities.wizard_lab;


import net.minecraft.core.HolderLookup;
import com.mna.api.blocks.tile.TileEntityWithInventory;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.gui.containers.block.ContainerMagiciansWorkbench;
import com.mna.tools.InventoryUtilities;
import com.mna.tools.RecipeUtil;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.LinkedList;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import com.mna.port.Nbt;

public class MagiciansWorkbenchTile extends TileEntityWithInventory implements MenuProvider, Consumer<FriendlyByteBuf> {
    public static final int MAX_RECIPES = 8;
    public ResultContainer firstResultInv = new ResultContainer();
    public ResultContainer secondResultInv = new ResultContainer();
    private final LinkedList<MagiciansWorkbenchTile.RememberedRecipe> rememberedRecipes = new LinkedList<>();

    public MagiciansWorkbenchTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 38);
    }

    public MagiciansWorkbenchTile(BlockPos pos, BlockState state) {
        this(TileEntityInit.MAGICIANS_WORKBENCH.get(), pos, state);
    }

    public MagiciansWorkbenchTile readFrom(FriendlyByteBuf data) {
        return this;
    }

    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new ContainerMagiciansWorkbench(id, playerInventory, this);
    }

    public Component getDisplayName() {
        return Component.translatable("mna:container.magicians_workbench");
    }

    public void accept(FriendlyByteBuf data) {
        data.writeBlockPos(this.getBlockPos());
    }

    public void rememberRecipe(ItemStack output, ItemStack[] recipeItems) {
        if (!output.isEmpty()) {
            RecipeUtil.lookupCraftingRecipe(this.getLevel(), recipeItems).ifPresent(resolvedRecipe -> {
                for (MagiciansWorkbenchTile.RememberedRecipe recipe : this.rememberedRecipes) {
                    if (recipe.recipeId.equals(resolvedRecipe.id())) {
                        return;
                    }
                }

                if (this.popRecipe()) {
                    this.rememberedRecipes.add(new MagiciansWorkbenchTile.RememberedRecipe(resolvedRecipe.id(), output));
                    this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
                }
            });
        }
    }

    private boolean popRecipe() {
        if (this.rememberedRecipes.size() < 8) {
            return true;
        }

        for (int index = 0; index < this.rememberedRecipes.size(); index++) {
            if (!this.rememberedRecipes.get(index).isLocked) {
                this.rememberedRecipes.remove(index);
                return true;
            }
        }

        return false;
    }

    public boolean toggleRecipeLock(int recipeIndex) {
        if (recipeIndex >= this.getRememberedRecipeItems().size()) {
            return false;
        }

        MagiciansWorkbenchTile.RememberedRecipe recipe = this.getRememberedRecipeItems().get(recipeIndex);
        if (recipe == null) {
            return false;
        }

        recipe.isLocked = !recipe.isLocked;
        this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        return true;
    }

    public LinkedList<MagiciansWorkbenchTile.RememberedRecipe> getRememberedRecipeItems() {
        return this.rememberedRecipes;
    }

    private StackedContents fillStackedContents() {
        StackedContents contents = new StackedContents();

        for (int i = ContainerMagiciansWorkbench.INVENTORY_STORAGE_START; i <= ContainerMagiciansWorkbench.INVENTORY_STORAGE_END; i++) {
            contents.accountSimpleStack(this.getItem(i));
        }

        return contents;
    }

    public Pair<MagiciansWorkbenchTile.AutoCraftResult, ItemStack> craftFromRemembered(ItemStack desiredItem) {
        Optional<MagiciansWorkbenchTile.RememberedRecipe> remembered = this.rememberedRecipes
            .stream()
            .filter(rr -> ItemStack.isSameItemSameComponents(rr.output, desiredItem))
            .findFirst();
        if (!remembered.isPresent()) {
            return new Pair(MagiciansWorkbenchTile.AutoCraftResult.NO_RECIPE, ItemStack.EMPTY);
        }

        StackedContents contents = this.fillStackedContents();
        if (!contents.canCraft(remembered.get().getRecipe(this.level), (IntList)null)) {
            return new Pair(MagiciansWorkbenchTile.AutoCraftResult.MISSING_ITEMS, ItemStack.EMPTY);
        }

        InvWrapper myInvWrapper = new InvWrapper(this);

        for (Ingredient ingred : remembered.get().getRecipe(this.level).getIngredients()) {
            if (!ingred.isEmpty()) {
                for (int i = ContainerMagiciansWorkbench.INVENTORY_STORAGE_START; i <= ContainerMagiciansWorkbench.INVENTORY_STORAGE_END; i++) {
                    ItemStack existing = this.getItem(i);
                    if (!existing.isEmpty() && ingred.test(existing)) {
                        ItemStack resultStack = existing.getCraftingRemainingItem();
                        existing.shrink(1);
                        if (!InventoryUtilities.mergeIntoInventory(myInvWrapper, resultStack)) {
                            Vec3 dropPos = Vec3.atCenterOf(this.getBlockPos());
                            ItemEntity drop = new ItemEntity(this.getLevel(), dropPos.x, dropPos.y, dropPos.z, resultStack);
                            drop.setDeltaMovement(0.0, 0.25, 0.0);
                            drop.setDefaultPickUpDelay();
                            this.getLevel().addFreshEntity(drop);
                        }
                        break;
                    }
                }
            }
        }

        return new Pair(MagiciansWorkbenchTile.AutoCraftResult.SUCCESS, remembered.get().output.copy());
    }

    @Override
    public void saveAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        super.saveAdditional(compound, pRegistries);
        ListTag recall = new ListTag();

        for (MagiciansWorkbenchTile.RememberedRecipe recipe : this.rememberedRecipes) {
            try {
                CompoundTag output = new CompoundTag();
                com.mna.port.ItemHelper.save(recipe.getOutput(this.level), output);
                output.putBoolean("isLocked", recipe.isLocked);
                output.putString("recipeId", recipe.recipeId.toString());
                recall.add(output);
            } catch (Throwable var6) {
            }
        }

        compound.put("rememberedRecipes", recall);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        ListTag recall = compound.getList("rememberedRecipes", 10);
        this.rememberedRecipes.clear();
        if (recall != null) {
            for (int i = 0; i < recall.size(); i++) {
                CompoundTag rememberedRecipe = (CompoundTag)recall.get(i);
                if (rememberedRecipe.contains("recipeId")) {
                    ResourceLocation recipeId = ResourceLocation.parse(rememberedRecipe.getString("recipeId"));
                    ItemStack output = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, rememberedRecipe);
                    if (!output.isEmpty()) {
                        MagiciansWorkbenchTile.RememberedRecipe rec = new MagiciansWorkbenchTile.RememberedRecipe(recipeId, output);
                        rec.isLocked = rememberedRecipe.getBoolean("isLocked");
                        this.rememberedRecipes.add(rec);
                    }
                }
            }
        }

        super.loadAdditional(compound, pRegistries);
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, pRegistries);
        return tag;
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        this.loadAdditional(tag, registries);
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        this.loadAdditional(pkt.getTag(), registries);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return index < 18 || index > 37;
    }

    public boolean canPlaceItem(int index, ItemStack stack) {
        return index < 18 || index > 37;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack itemStackIn, Direction direction) {
        return index < 18 || index > 37;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] slots = new int[18];
        int i = 0;

        while (i < 18) {
            slots[i] = i++;
        }

        return slots;
    }

    public enum AutoCraftResult {
        MISSING_ITEMS,
        NO_RECIPE,
        SUCCESS;
    }

    public class RememberedRecipe {
        public final ResourceLocation recipeId;
        private ItemStack output;
        private Ingredient[] ingredients;
        private CraftingRecipe recipe;
        private boolean isLocked;
        private boolean hasResolved = false;

        public RememberedRecipe(ResourceLocation recipeId, ItemStack output) {
            this.recipeId = recipeId;
            this.isLocked = false;
        }

        public void lock() {
            this.isLocked = true;
        }

        public void unlock() {
            this.isLocked = false;
        }

        public boolean isLocked() {
            return this.isLocked;
        }

        public ItemStack getOutput(Level world) {
            if (!this.hasResolved) {
                this.resolveRecipe(world);
            }

            return this.output;
        }

        public Ingredient[] getComponents(Level world) {
            if (!this.hasResolved) {
                this.resolveRecipe(world);
            }

            return this.ingredients;
        }

        @Nullable
        public CraftingRecipe getRecipe(Level world) {
            if (!this.hasResolved) {
                this.resolveRecipe(world);
            }

            return this.recipe;
        }

        private void resolveRecipe(Level world) {
            world.getRecipeManager().byKey(this.recipeId).ifPresent(recipe -> {
                if (recipe.value() instanceof CraftingRecipe cr) {
                    this.output = cr.getResultItem(world.registryAccess());
                    this.ingredients = cr.getIngredients().toArray(new Ingredient[0]);
                    this.recipe = cr;
                }
            });
            this.hasResolved = true;
        }
    }
}
