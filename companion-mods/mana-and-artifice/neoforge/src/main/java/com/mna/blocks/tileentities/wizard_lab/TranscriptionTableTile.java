package com.mna.blocks.tileentities.wizard_lab;

import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.IEldrinConsumerTile;
import com.mna.api.blocks.tile.PowerStatus;
import com.mna.api.events.GenericProgressionEvent;
import com.mna.api.events.ProgressionEventIDs;
import com.mna.api.sound.SFX;
import com.mna.api.spells.ICanContainSpell;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.tools.MATags;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.items.ItemInit;
import com.mna.items.artifice.charms.ContingencyCharm;
import com.mna.items.runes.StoneRune;
import com.mna.items.sorcery.BookOfRote;
import com.mna.spells.crafting.SpellRecipe;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

public class TranscriptionTableTile extends WizardLabTile implements IEldrinConsumerTile {
    public static final int SLOT_INK = 0;
    public static final int SLOT_LAPIS = 1;
    public static final int SLOT_BOOK = 2;
    public static final int SLOT_INPUT = 3;
    public static final int INVENTORY_SIZE = 4;
    private static final int LAPIS_REQUIRED_PER_TIER = 10;
    private static final int LAPIS_REQUIRED_PER_TIER_RECHARGE = 2;
    private static final int LAPIS_REQUIRED_PER_TIER_GLYPH = 1;
    private static final int INK_REQUIRED_PER_TIER = 1;
    private float ticksRequired = 100.0F;
    private SpellRecipe copyRecipe;
    private PowerStatus powerConsumeStatus = PowerStatus.NOT_REQUESTING;
    private float powerAccumulation = 0.0F;
    private Affinity requiredAffinity = Affinity.UNKNOWN;

    public TranscriptionTableTile(BlockEntityType<?> type, BlockPos pos, BlockState state, int inventorySize) {
        super(type, pos, state, inventorySize);
    }

    public TranscriptionTableTile(BlockPos pos, BlockState state) {
        super(TileEntityInit.TRANSCRIPTION_TABLE.get(), pos, state, 4);
    }

    @Override
    public boolean canActivate(Player player) {
        ItemStack spellSlotItem = this.getItem(3);
        ItemStack bookStack = this.getItem(2);
        if (!bookStack.isEmpty() && bookStack.getItem() instanceof ICanContainSpell) {
            ISpellDefinition spell = ((ICanContainSpell)bookStack.getItem()).getSpell(bookStack, player);
            return this.hasStack(3)
                && this.hasStack(0)
                && this.getItem(0).getDamageValue() + this.getInkRequired() <= this.getItem(0).getMaxDamage()
                && this.hasStack(1)
                && this.getItem(1).getCount() >= this.getLapisRequired(player)
                && this.hasStack(2)
                && spellSlotItem.getItem() instanceof ICanContainSpell
                && ((ICanContainSpell)spellSlotItem.getItem()).canAcceptSpell(spellSlotItem, spell);
        } else {
            return false;
        }
    }

    @Override
    protected boolean canContinue() {
        ItemStack spellSlotItem = this.getItem(3);
        ItemStack bookStack = this.getItem(2);
        if (!bookStack.isEmpty() && bookStack.getItem() instanceof ICanContainSpell) {
            ISpellDefinition spell = ((ICanContainSpell)bookStack.getItem()).getSpell(bookStack, this.getCrafter());
            return this.copyRecipe != null
                && this.hasStack(3)
                && this.hasStack(2)
                && spellSlotItem.getItem() instanceof ICanContainSpell
                && ((ICanContainSpell)spellSlotItem.getItem()).canAcceptSpell(spellSlotItem, spell);
        } else {
            return false;
        }
    }

    @Override
    public float getPctComplete() {
        return this.getActiveTicks() / this.ticksRequired;
    }

    public int getLapisRequired(@Nullable Player player) {
        if (this.copyRecipe != null && this.hasStack(3)) {
            ItemStack inputStack = this.getItem(3);
            if (inputStack.getItem() instanceof ContingencyCharm) {
                ISpellDefinition spell = ((ICanContainSpell)inputStack.getItem()).getSpell(inputStack, player);
                if (this.copyRecipe.isSame(spell, false, true, true)) {
                    return this.copyRecipe.getTier(this.level) * 2;
                }
            }

            return MATags.isItemIn(inputStack.getItem(), MATags.Items.STONE_RUNES)
                ? this.copyRecipe.getTier(this.level) * 1
                : this.copyRecipe.getTier(this.level) * 10;
        } else {
            return 0;
        }
    }

    public int getInkRequired() {
        return this.copyRecipe != null && this.hasStack(3) ? this.copyRecipe.getTier(this.level) * 1 : 0;
    }

    @Override
    protected List<Integer> getSyncedInventorySlots() {
        return Arrays.asList(0, 1, 2, 3);
    }

    @Override
    protected void onCraftStart(Player crafter) {
        ItemStack book = this.getItem(2);
        if (!book.isEmpty() && book.getItem() instanceof BookOfRote) {
            ItemStack input = this.getItem(3);
            if (!input.isEmpty() && input.getItem() instanceof ICanContainSpell) {
                ItemStack lapis = this.getItem(1);
                lapis.shrink(this.getLapisRequired(crafter));
                ItemStack ink = this.getItem(0);
                if (!this.getLevel().isClientSide()) {
                    ink.hurtAndBreak(this.getInkRequired(), (ServerLevel)this.level, (ServerPlayer)crafter, item -> {});
                    if (ink.getDamageValue() >= ink.getMaxDamage()) {
                        this.setItem(0, ItemStack.EMPTY);
                    }
                }

                if (!this.getLevel().isClientSide()) {
                    CompoundTag spellTag = ItemInit.ROTE_BOOK.get().getSpellCompound(book, crafter);
                    this.copyRecipe = SpellRecipe.fromNBT(spellTag);
                    if (!this.copyRecipe.isValid()) {
                        this.setInactive();
                    } else {
                        this.requiredAffinity = this.copyRecipe.getHighestAffinity().getShiftAffinity();
                    }
                }
            } else {
                this.setInactive();
            }
        } else {
            this.setInactive();
        }
    }

    public float getPowerPerTick() {
        return this.getItem(3).getItem() instanceof StoneRune ? 0.2F : 0.75F;
    }

    @Override
    protected boolean canActiveTick() {
        if (this.copyRecipe != null && this.copyRecipe.isValid()) {
            float amount = this.consume(this.getCrafter(), this.getBlockPos(), Vec3.atCenterOf(this.getBlockPos()), this.requiredAffinity, this.getPowerPerTick());
            this.powerConsumeStatus = this.calculatePowerStatus(this.getPowerPerTick(), amount);
            this.powerAccumulation = this.powerAccumulation + Math.max(amount, 0.0F);
            if (this.powerAccumulation < this.getPowerPerTick()) {
                return false;
            }

            this.powerAccumulation = 0.0F;
            return true;
        } else {
            if (!this.getLevel().isClientSide()) {
                this.setInactive();
            }

            return false;
        }
    }

    @Override
    protected void onComplete() {
        ItemStack output = this.getItem(3).copy();
        if (!output.isEmpty()) {
            output = ((ICanContainSpell)output.getItem()).setSpell(output, this.copyRecipe);
            ((ICanContainSpell)output.getItem()).setTranscribedSpell(output);
            if (this.getItem(2).has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
                Nbt.setHoverName(output, this.getItem(2).getHoverName());
            }

            this.setItem(3, output);
            if (this.getCrafter() != null && !this.getLevel().isClientSide()) {
                Player crafter = this.getCrafter();
                if (crafter != null) {
                    NeoForge.EVENT_BUS.post(new GenericProgressionEvent(crafter, ProgressionEventIDs.TRANSCRIBE_SPELL));
                    if (crafter instanceof ServerPlayer) {
                        CustomAdvancementTriggers.TRANSCRIBE_SPELL.trigger((ServerPlayer)crafter, this.copyRecipe, output);
                    }
                }
            }

            if (!this.getLevel().isClientSide()) {
                this.getLevel()
                    .playSound(
                        null,
                        this.getBlockPos().getX(),
                        this.getBlockPos().getY(),
                        this.getBlockPos().getZ(),
                        SFX.Event.Eldrin.DRAW_IN_ITEM,
                        SoundSource.BLOCKS,
                        1.0F,
                        (float)(0.95 + Math.random() * 0.1F)
                    );
            }
        }
    }

    @Override
    protected void onDeactivated() {
        this.powerConsumeStatus = PowerStatus.NOT_REQUESTING;
    }

    @Override
    protected CompoundTag getMeta() {
        CompoundTag tag = new CompoundTag();
        if (this.copyRecipe != null) {
            this.copyRecipe.writeToNBT(tag);
        }

        this.writePowerConsumeStatus(this.powerConsumeStatus, tag);
        tag.putFloat("powerAccum", this.powerAccumulation);
        tag.putInt("affinity", this.requiredAffinity.ordinal());
        return tag;
    }

    @Override
    protected void loadMeta(CompoundTag tag) {
        this.copyRecipe = SpellRecipe.fromNBT(tag);
        this.powerConsumeStatus = this.readPowerConsumeStatus(tag);
        if (tag.contains("powerAccum")) {
            this.powerAccumulation = tag.getFloat("powerAccum");
        }

        if (tag.contains("affinity")) {
            int aff = tag.getInt("affinity");
            this.requiredAffinity = Affinity.values()[aff % Affinity.values().length];
        }
    }

    @Override
    public int getXPCost(Player crafter) {
        return 20;
    }

    @Override
    public HashMap<Affinity, PowerStatus> powerRequirementStatus() {
        HashMap<Affinity, PowerStatus> reqs = new HashMap<>();
        reqs.put(this.requiredAffinity, this.powerConsumeStatus);
        return reqs;
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends WizardLabTile> state) {
        return this.isActive()
            ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.laboratory_transcription_armature.active"))
            : state.setAndContinue(RawAnimation.begin().thenLoop("animation.laboratory_transcription_armature.idle"));
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[]{0, 1, 3};
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        if (this.isActive()) {
            return false;
        } else {
            return index != 3 ? true : direction == Direction.UP || direction == Direction.DOWN;
        }
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
        if (this.isActive()) {
            return false;
        }

        ItemStack existing = this.getItem(index);
        switch (index) {
            case 0:
                return stack.getItem() == ItemInit.ARCANIST_INK.get() && (existing.isEmpty() || existing.getCount() < existing.getMaxStackSize());
            case 1:
                return stack.getItem() == Items.LAPIS_LAZULI && (existing.isEmpty() || existing.getCount() < existing.getMaxStackSize());
            case 2:
            default:
                return false;
            case 3:
                return stack.getItem() instanceof ICanContainSpell inter && inter.canAcceptSpell(stack, this.copyRecipe) && existing.isEmpty();
        }
    }
}
