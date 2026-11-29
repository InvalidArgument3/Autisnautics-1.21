package com.mna.blocks.tileentities.wizard_lab;

import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.IEldrinConsumerTile;
import com.mna.api.blocks.tile.PowerStatus;
import com.mna.api.events.GenericProgressionEvent;
import com.mna.api.events.ProgressionEventIDs;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.tools.MATags;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.items.ItemInit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

public class DisenchanterTile extends WizardLabTile implements IEldrinConsumerTile {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int INVENTORY_SIZE = 2;
    private float ticksRequired = 100.0F;
    private float powerPerTick = 1.0F;
    private PowerStatus fireConsumeStatus = PowerStatus.NOT_REQUESTING;
    private PowerStatus windConsumeStatus = PowerStatus.NOT_REQUESTING;
    private float firePowerAccum = 0.0F;
    private float windPowerAccum = 0.0F;

    public DisenchanterTile(BlockEntityType<?> type, BlockPos pos, BlockState state, int inventorySize) {
        super(type, pos, state, inventorySize);
    }

    public DisenchanterTile(BlockPos pos, BlockState state) {
        super(TileEntityInit.DISENCHANTER.get(), pos, state, 2);
    }

    @Override
    public boolean canActivate(Player player) {
        boolean baseActivate = this.canContinue();
        if (!baseActivate) {
            return false;
        }

        ItemStack input = this.getItem(0);
        if (input.getEnchantments().size() == 0) {
            return false;
        }

        ItemStack output = this.getItem(1);
        return output.getEnchantments().size() > 0 ? false : !MATags.isItemIn(input.getItem(), MATags.Items.DISENCHANT_BLACKLIST);
    }

    @Override
    protected boolean canContinue() {
        return this.hasStack(0) && this.hasStack(1) && !MATags.isItemIn(this.getItem(0).getItem(), MATags.Items.DISENCHANT_BLACKLIST);
    }

    @Override
    public float getPctComplete() {
        return this.getActiveTicks() / this.ticksRequired;
    }

    @Override
    protected List<Integer> getSyncedInventorySlots() {
        return Arrays.asList(0, 1);
    }

    @Override
    protected boolean canActiveTick() {
        this.fireConsumeStatus = PowerStatus.NOT_REQUESTING;
        this.windConsumeStatus = PowerStatus.NOT_REQUESTING;
        if (this.firePowerAccum < this.powerPerTick) {
            float amount = this.consume(this.getCrafter(), this.getBlockPos(), Vec3.atCenterOf(this.getBlockPos()), Affinity.FIRE, this.powerPerTick);
            this.firePowerAccum = this.firePowerAccum + Math.max(amount, 0.0F);
            this.fireConsumeStatus = this.calculatePowerStatus(this.powerPerTick, amount);
        } else if (this.fireConsumeStatus != PowerStatus.SUPPLIED) {
            this.fireConsumeStatus = PowerStatus.SUPPLIED;
        }

        if (this.windPowerAccum < this.powerPerTick) {
            float amount = this.consume(this.getCrafter(), this.getBlockPos(), Vec3.atCenterOf(this.getBlockPos()), Affinity.WIND, this.powerPerTick);
            this.windPowerAccum = this.windPowerAccum + Math.max(amount, 0.0F);
            this.windConsumeStatus = this.calculatePowerStatus(this.powerPerTick, amount);
        } else if (this.windConsumeStatus != PowerStatus.SUPPLIED) {
            this.windConsumeStatus = PowerStatus.SUPPLIED;
        }

        if (this.fireConsumeStatus.allowMachineOperation() && this.windConsumeStatus.allowMachineOperation()) {
            this.windPowerAccum = 0.0F;
            this.firePowerAccum = 0.0F;
            if (this.getActiveTicks() == 90 && !this.getLevel().isClientSide()) {
                this.getLevel()
                    .playSound(
                        null,
                        this.getBlockPos().getX(),
                        this.getBlockPos().getY(),
                        this.getBlockPos().getZ(),
                        SFX.Spell.Buff.ARCANE,
                        SoundSource.BLOCKS,
                        1.0F,
                        (float)(0.95 + Math.random() * 0.1F)
                    );
            }

            return true;
        } else {
            return false;
        }
    }

    @Override
    protected CompoundTag getMeta() {
        CompoundTag tag = new CompoundTag();
        this.writePowerConsumeStatus(this.fireConsumeStatus, tag, "firePowerStatus");
        tag.putFloat("firePowerAccum", this.firePowerAccum);
        this.writePowerConsumeStatus(this.windConsumeStatus, tag, "windPowerStatus");
        tag.putFloat("windPowerAccum", this.windPowerAccum);
        return tag;
    }

    @Override
    protected void loadMeta(CompoundTag tag) {
        this.fireConsumeStatus = this.readPowerConsumeStatus(tag, "firePowerStatus");
        this.windConsumeStatus = this.readPowerConsumeStatus(tag, "windPowerStatus");
        if (tag.contains("firePowerAccum")) {
            this.firePowerAccum = tag.getFloat("firePowerAccum");
        }

        if (tag.contains("windPowerAccum")) {
            this.windPowerAccum = tag.getFloat("windPowerAccum");
        }
    }

    @Override
    protected void onComplete() {
        ItemStack input = this.getItem(0);
        ItemStack output = this.getItem(1);
        net.minecraft.world.item.enchantment.ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(input);
        net.minecraft.world.item.enchantment.ItemEnchantments.Mutable remaining = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(enchantments);
        int indexToMove = (int)(enchantments.size() * Math.random());
        enchantments.entrySet().stream().skip(indexToMove).findFirst().ifPresent(e -> {
            net.minecraft.world.item.enchantment.ItemEnchantments.Mutable moved = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
            moved.set(e.getKey(), e.getIntValue());
            EnchantmentHelper.setEnchantments(output, moved.toImmutable());
            remaining.removeIf(h -> h.equals(e.getKey()));
        });
        net.minecraft.world.item.enchantment.ItemEnchantments remainingImm = remaining.toImmutable();
        if (input.is(Items.ENCHANTED_BOOK) && remainingImm.isEmpty()) {
            this.setItem(0, new ItemStack(Items.BOOK));
        } else {
            EnchantmentHelper.setEnchantments(input, remainingImm);
        }
        if (this.getCrafter() != null && !this.getLevel().isClientSide()) {
            Player crafter = this.getCrafter();
            if (crafter != null) {
                NeoForge.EVENT_BUS.post(new GenericProgressionEvent(crafter, ProgressionEventIDs.REMOVE_ENCHANTMENT));
                if (crafter instanceof ServerPlayer) {
                    CustomAdvancementTriggers.DISENCHANT.trigger((ServerPlayer)crafter, output);
                }
            }
        }
    }

    @Override
    protected void onDeactivated() {
        this.fireConsumeStatus = PowerStatus.NOT_REQUESTING;
        this.windConsumeStatus = PowerStatus.NOT_REQUESTING;
    }

    @Override
    public int getXPCost(Player crafter) {
        return 100;
    }

    @Override
    protected void tick() {
        super.tick();
        if (this.getLevel().isClientSide()) {
            this.spawnParticles();
        }
    }

    private void spawnParticles() {
        if (this.isActive()) {
            RandomSource rnd = this.level.random;
            float radius = 1.25F - this.getPctComplete();
            Vec3 pos = Vec3.upFromBottomCenterOf(this.getBlockPos(), 2.0);
            Vec3 offset = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize().scale(radius);
            this.level
                .addParticle(
                    new MAParticleType(ParticleInit.ARCANE_LERP.get()),
                    pos.x + offset.x,
                    pos.y + offset.y,
                    pos.z + offset.z,
                    pos.x,
                    pos.y,
                    pos.z
                );
            int numGlows = (int)(5.0F * this.getPctComplete());

            for (int i = 0; i < numGlows; i++) {
                this.level
                    .addParticle(
                        new MAParticleType(ParticleInit.ARCANE_MAGELIGHT.get()),
                        pos.x + offset.x,
                        pos.y + offset.y,
                        pos.z + offset.z,
                        0.0,
                        0.0,
                        0.0
                    );
            }

            if (this.getPctComplete() > 0.95) {
                for (int i = 0; i < 150; i++) {
                    this.level
                        .addParticle(
                            new MAParticleType(ParticleInit.BLUE_SPARKLE_GRAVITY.get()),
                            pos.x(),
                            pos.y() - 0.8,
                            pos.z(),
                            -0.5 + Math.random(),
                            0.01,
                            -0.5 + Math.random()
                        );
                }
            }
        }
    }

    @Override
    public HashMap<Affinity, PowerStatus> powerRequirementStatus() {
        HashMap<Affinity, PowerStatus> reqs = new HashMap<>();
        reqs.put(Affinity.FIRE, this.fireConsumeStatus);
        reqs.put(Affinity.WIND, this.windConsumeStatus);
        return reqs;
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends WizardLabTile> state) {
        return this.isActive()
            ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.laboratory_disenchantment_armature.active"))
            : state.setAndContinue(RawAnimation.begin().thenLoop("animation.laboratory_disenchantment_armature.idle"));
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side != Direction.DOWN && side != Direction.UP ? new int[]{0, 1} : new int[]{1};
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return !this.isActive();
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
        if (this.isActive()) {
            return false;
        }

        switch (index) {
            case 0:
                return this.getItem(index).isEmpty() && stack.getEnchantments().size() > 0;
            case 1:
                return this.getItem(index).isEmpty() && stack.getItem() == ItemInit.RUNE_PROJECTION.get();
            default:
                return false;
        }
    }
}
