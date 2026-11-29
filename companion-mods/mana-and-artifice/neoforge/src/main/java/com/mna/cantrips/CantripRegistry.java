package com.mna.cantrips;

import com.google.common.collect.Lists;
import com.mna.ManaAndArtifice;
import com.mna.api.cantrips.ICantrip;
import com.mna.api.cantrips.ICantripRegistry;
import com.mna.api.capabilities.IChunkMagic;
import com.mna.api.capabilities.IPlayerCantrip;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.faction.IFaction;
import com.mna.api.items.IAreaItem;
import com.mna.api.items.IPositionalItem;
import com.mna.api.sound.SFX;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.collections.Components;
import com.mna.api.spells.collections.Shapes;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedEvent;
import com.mna.api.tools.RLoc;
import com.mna.capabilities.chunkdata.ChunkMagicProvider;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.EntityInit;
import com.mna.entities.utility.PresentItem;
import com.mna.entities.utility.SpellFX;
import com.mna.items.ItemInit;
import com.mna.items.manaweaving.ItemManaweaverWand;
import com.mna.network.ServerMessageDispatcher;
import com.mna.network.messages.to_server.RequestWardDataMessage;
import com.mna.spells.SpellCaster;
import com.mna.spells.components.ComponentGust;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.BlockUtils;
import com.mna.tools.TeleportHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.apache.commons.lang3.mutable.MutableObject;
import org.apache.commons.lang3.tuple.Triple;
import org.apache.logging.log4j.util.TriConsumer;
import com.mna.port.Nbt;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;
import com.mna.port.ItemHelper;

public class CantripRegistry implements ICantripRegistry {
    private static ItemStack IGNITE_CANTRIP_SPELL = new ItemStack(ItemInit.SPELL.get());
    private static ItemStack TRANSMUTE_CANTRIP_SPELL = new ItemStack(ItemInit.SPELL.get());
    private List<ICantrip> cantrips = new ArrayList<>();
    public static final CantripRegistry INSTANCE = new CantripRegistry();

    public CantripRegistry() {
        SpellRecipe recipe = new SpellRecipe();
        recipe.setShape(Shapes.TOUCH);
        recipe.addComponent(Components.FIRE_DAMAGE);
        recipe.changeComponentAttributeValue(0, Attribute.DAMAGE, 0.0F);
        recipe.writeToNBT(Nbt.getOrCreateTag(IGNITE_CANTRIP_SPELL));
        Nbt.getTag(IGNITE_CANTRIP_SPELL).putBoolean("default_cantrip", true);
        recipe = new SpellRecipe();
        recipe.setShape(Shapes.TOUCH);
        recipe.addComponent(Components.TRANSMUTE);
        recipe.changeShapeAttributeValue(Attribute.RADIUS, 1.0F);
        recipe.writeToNBT(Nbt.getOrCreateTag(TRANSMUTE_CANTRIP_SPELL));
        Nbt.getTag(TRANSMUTE_CANTRIP_SPELL).putBoolean("default_cantrip", true);
        this.registerCantrip(
                RLoc.create("ignite"),
                RLoc.create("textures/gui/cantrips/ignite.png"),
                1,
                CantripRegistry::applySpellAtTargetOnDelay,
                IGNITE_CANTRIP_SPELL,
                RLoc.create("manaweave_patterns/square"),
                RLoc.create("manaweave_patterns/triangle")
            )
            .setRequiredAdvancement(RLoc.create("tier_1/advance_tier_2"));
        this.registerCantrip(
            RLoc.create("transmute"),
            RLoc.create("textures/gui/cantrips/transmute.png"),
            1,
            CantripRegistry::applySpellAtTargetOnDelay,
            TRANSMUTE_CANTRIP_SPELL,
            RLoc.create("manaweave_patterns/square"),
            RLoc.create("manaweave_patterns/square")
        );
        this.registerCantrip(
                RLoc.create("halp"),
                RLoc.create("textures/gui/cantrips/halp.png"),
                1,
                CantripRegistry::firework,
                ItemStack.EMPTY,
                RLoc.create("manaweave_patterns/square"),
                RLoc.create("manaweave_patterns/slash")
            )
            .dynamicItem(Items.FIREWORK_ROCKET);
        this.registerCantrip(
            RLoc.create("gust"),
            RLoc.create("textures/gui/cantrips/gust.png"),
            1,
            CantripRegistry::gust,
            ItemStack.EMPTY,
            RLoc.create("manaweave_patterns/slash"),
            RLoc.create("manaweave_patterns/backslash")
        );
        this.registerCantrip(
            RLoc.create("ascend"),
            RLoc.create("textures/gui/cantrips/ascend.png"),
            1,
            CantripRegistry::ascend,
            ItemStack.EMPTY,
            RLoc.create("manaweave_patterns/triangle"),
            RLoc.create("manaweave_patterns/backslash")
        );
        this.registerCantrip(
            RLoc.create("dispel"),
            RLoc.create("textures/gui/cantrips/dispel.png"),
            2,
            CantripRegistry::dispel,
            ItemStack.EMPTY,
            RLoc.create("manaweave_patterns/circle"),
            RLoc.create("manaweave_patterns/triangle")
        );
        this.registerCantrip(
            RLoc.create("drought"),
            RLoc.create("textures/gui/cantrips/drought.png"),
            2,
            CantripRegistry::drought,
            ItemStack.EMPTY,
            RLoc.create("manaweave_patterns/circle"),
            RLoc.create("manaweave_patterns/circle"),
            RLoc.create("manaweave_patterns/circle")
        );
        this.registerCantrip(
                RLoc.create("ward"),
                RLoc.create("textures/gui/cantrips/ward.png"),
                2,
                CantripRegistry::ward,
                ItemStack.EMPTY,
                RLoc.create("manaweave_patterns/circle"),
                RLoc.create("manaweave_patterns/slash")
            )
            .dynamicItem(null);
        this.registerCantrip(
            RLoc.create("reveal_ward"),
            RLoc.create("textures/gui/cantrips/ward_reveal.png"),
            2,
            CantripRegistry::reveal_ward,
            ItemStack.EMPTY,
            RLoc.create("manaweave_patterns/circle"),
            RLoc.create("manaweave_patterns/diamond")
        );
        this.registerCantrip(
            RLoc.create("grimoire"),
            RLoc.create("textures/gui/cantrips/grimoire.png"),
            3,
            CantripRegistry::summonGrimoire,
            ItemStack.EMPTY,
            RLoc.create("manaweave_patterns/triangle"),
            RLoc.create("manaweave_patterns/inverted_triangle")
        );
        this.registerCantrip(
            RLoc.create("faction_grimoire"),
            RLoc.create("textures/gui/cantrips/grimoire2.png"),
            4,
            CantripRegistry::summonFactionGrimoire,
            ItemStack.EMPTY,
            RLoc.create("manaweave_patterns/hourglass"),
            RLoc.create("manaweave_patterns/triangle"),
            RLoc.create("manaweave_patterns/inverted_triangle")
        );
        this.registerCantrip(
                RLoc.create("freeform_spell_a"),
                RLoc.create("textures/gui/cantrips/chevron_1.png"),
                3,
                CantripRegistry::applySpellAtTargetOnDelay,
                ItemStack.EMPTY,
                RLoc.create("manaweave_patterns/triangle"),
                RLoc.create("manaweave_patterns/circle")
            )
            .dynamicItem(ItemInit.SPELL.get());
        this.registerCantrip(
                RLoc.create("freeform_spell_b"),
                RLoc.create("textures/gui/cantrips/chevron_2.png"),
                4,
                CantripRegistry::applySpellAtTargetOnDelay,
                ItemStack.EMPTY,
                RLoc.create("manaweave_patterns/diamond"),
                RLoc.create("manaweave_patterns/square")
            )
            .dynamicItem(ItemInit.SPELL.get());
        this.registerCantrip(
                RLoc.create("freeform_spell_c"),
                RLoc.create("textures/gui/cantrips/chevron_3.png"),
                5,
                CantripRegistry::applySpellAtTargetOnDelay,
                ItemStack.EMPTY,
                RLoc.create("manaweave_patterns/knot2"),
                RLoc.create("manaweave_patterns/split_triangle")
            )
            .dynamicItem(ItemInit.SPELL.get());
    }

    @Override
    public ICantrip registerCantrip(
        ResourceLocation id,
        ResourceLocation icon,
        int tier,
        TriConsumer<Player, ICantrip, InteractionHand> effector,
        ItemStack spell,
        ResourceLocation... defaultCombination
    ) {
        if (this.cantrips.stream().anyMatch(cx -> cx.getId().equals(id))) {
            ManaAndArtifice.LOGGER.error("Attempted to register duplicate cantrips with id " + id);
            return null;
        } else {
            ICantrip c = new Cantrip(id, effector, spell, defaultCombination)
                .setTier(tier)
                .setDelay(60)
                .setSound(SFX.Event.Player.MANAWEAVE_PATTERN_MATCH)
                .setIcon(icon);
            this.cantrips.add(c);
            return c;
        }
    }

    public static void applySpellAtTargetOnDelay(Player player, ICantrip cantrip, InteractionHand hand) {
        Opt.of(PlayerMagicProvider.get(player))
            .ifPresent(
                m -> m.getCantripData()
                    .getCantrip(cantrip.getId())
                    .ifPresent(
                        c -> {
                            SpellRecipe spell = SpellRecipe.fromNBT(com.mna.port.Nbt.getTag(c.getStack()));
                            if (spell.isValid()) {
                                DelayedEventQueue.pushEvent(
                                    player.level(),
                                    new TimedDelayedEvent<>(
                                        player.getUUID().toString() + "cantrip", 60, Triple.of(player, cantrip, hand), CantripRegistry::applySpellAtTarget
                                    )
                                );
                            }
                        }
                    )
            );
    }

    public static void applySpellAtTarget(String id, Triple<Player, ICantrip, InteractionHand> data) {
        if (data.getLeft() != null && data.getMiddle() != null) {
            InteractionHand checkHand = ((Player)data.getLeft()).getUsedItemHand();
            if (!(((Player)data.getLeft()).getItemInHand(checkHand).getItem() instanceof ItemManaweaverWand)) {
                checkHand = checkHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                if (!(((Player)data.getLeft()).getItemInHand(checkHand).getItem() instanceof ItemManaweaverWand)) {
                    ((Player)data.getLeft()).sendSystemMessage(Component.translatable("item.mna.manaweaver_wand.cantrip_wand_removed"));
                    return;
                }
            }

            InteractionHand useHand = checkHand;
            com.mna.port.capabilities.Opt.of(PlayerMagicProvider.get(((Player)data.getLeft())))
                .ifPresent(m -> m.getCantripData().getCantrip(((ICantrip)data.getMiddle()).getId()).ifPresent(c -> {
                    CompoundTag tag = com.mna.port.Nbt.getTag(c.getStack());
                    boolean isDefaultCantrip = tag.getBoolean("default_cantrip");
                    SpellRecipe recipe = SpellRecipe.fromNBT(tag);
                    if (recipe.isValid()) {
                        if (!isDefaultCantrip) {
                            recipe.getShape().getContainedAttributes().forEach(a -> recipe.getShape().resetValueToDefault(a));
                            recipe.iterateComponents(comp -> comp.getContainedAttributes().forEach(a -> comp.resetValueToDefault(a)));
                        }

                        if (!recipe.getShape().getPart().isChanneled() && recipe.getReagents((Player)data.getLeft(), null, null).size() == 0) {
                            SpellCaster.Affect(c.getStack(), recipe, ((Player)data.getLeft()).level(), new SpellSource((LivingEntity)data.getLeft(), useHand));
                        }
                    }
                }));
        }
    }

    public static void summonGrimoire(Player player, ICantrip cantrip, InteractionHand hand) {
        Vec3 vec = player.getEyePosition(0.0F).add(player.getLookAngle().scale(2.0));
        PresentItem entity = new PresentItem(player.level(), vec.x, vec.y - 0.5, vec.z, new ItemStack(ItemInit.GRIMOIRE.get()));
        entity.setDefaultPickUpDelay();
        player.level().addFreshEntity(entity);
    }

    public static void summonFactionGrimoire(Player player, ICantrip cantrip, InteractionHand hand) {
        Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> {
            IFaction f = p.getAlliedFaction();
            ItemStack stack = f.getFactionGrimoire();
            if (stack.isEmpty()) {
                player.sendSystemMessage(Component.translatable("cantrip.mna.faction_grimoire_nofaction"));
            } else {
                Vec3 vec = player.getEyePosition(0.0F).add(player.getLookAngle().scale(2.0));
                PresentItem entity = new PresentItem(player.level(), vec.x, vec.y - 0.5, vec.z, stack);
                entity.setDefaultPickUpDelay();
                player.level().addFreshEntity(entity);
            }
        });
    }

    public static void dispel(Player player, ICantrip cantrip, InteractionHand hand) {
        player.removeEffectsCuredBy(net.neoforged.neoforge.common.EffectCures.MILK);
        SpellRecipe recipe = new SpellRecipe();
        recipe.setShape(Shapes.SELF);
        recipe.addComponent(Components.TRUE_INVISIBILITY);
        SpellFX fx = new SpellFX(EntityInit.SPELL_FX.get(), player.level());
        fx.setCaster(player);
        fx.setRecipe(recipe);
        fx.setPos(player.getX(), player.getY(), player.getZ());
        player.level().addFreshEntity(fx);
    }

    public static void drought(Player player, ICantrip cantrip, InteractionHand hand) {
        Level world = player.level();
        BlockPos pos = player.blockPosition();
        Queue<Tuple<BlockPos, Integer>> queue = Lists.newLinkedList();
        queue.add(new Tuple<>(pos, 0));
        int i = 0;

        while (!queue.isEmpty()) {
            Tuple<BlockPos, Integer> tuple = queue.poll();
            BlockPos blockpos = (BlockPos)tuple.getA();
            int j = (Integer)tuple.getB();

            for (Direction direction : Direction.values()) {
                BlockPos blockpos1 = blockpos.relative(direction);
                BlockState blockstate = world.getBlockState(blockpos1);
                FluidState fluidstate = world.getFluidState(blockpos1);
                if (fluidstate.is(FluidTags.WATER)) {
                    if (blockstate.getBlock() instanceof BucketPickup
                        && ((BucketPickup)blockstate.getBlock()).pickupBlock(null, world, blockpos1, blockstate) != ItemStack.EMPTY) {
                        i++;
                        if (j < 6) {
                            queue.add(new Tuple<>(blockpos1, j + 1));
                        }
                    } else if (blockstate.getBlock() instanceof LiquidBlock) {
                        world.setBlock(blockpos1, Blocks.AIR.defaultBlockState(), 3);
                        i++;
                        if (j < 6) {
                            queue.add(new Tuple<>(blockpos1, j + 1));
                        }
                    } else if (ComponentGust.BlockStateIsGustable(blockstate)) {
                        BlockEntity tileentity = blockstate.hasBlockEntity() ? world.getBlockEntity(blockpos1) : null;
                        Block.dropResources(blockstate, world, blockpos1, tileentity);
                        world.setBlock(blockpos1, Blocks.AIR.defaultBlockState(), 3);
                        i++;
                        if (j < 6) {
                            queue.add(new Tuple<>(blockpos1, j + 1));
                        }
                    }
                }
            }

            if (i > 64) {
                break;
            }
        }
    }

    public static void gust(Player player, ICantrip cantrip, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            int radius = 4;
            int height = 2;

            for (int i = -radius; i <= radius; i++) {
                for (int k = -radius; k <= radius; k++) {
                    for (int j = 0; j < height; j++) {
                        BlockPos pos = player.blockPosition().offset(i, j, k);
                        BlockState state = player.level().getBlockState(pos);
                        if (ComponentGust.BlockStateIsGustable(state) && BlockUtils.destroyBlock(player, player.level(), pos, true, Tiers.WOOD)) {
                            BlockUtils.updateBlockState(player.level(), pos);
                        }
                    }
                }
            }
        }
    }

    public static void ascend(Player player, ICantrip cantrip, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            int maxSpaceAbove = 6;
            BlockPos checkPos = player.blockPosition().above(2);
            BlockState state = null;
            int count = 0;

            do {
                state = player.level().getBlockState(checkPos);
                checkPos = checkPos.above();
            } while (!state.isSolid() && ++count < maxSpaceAbove);

            if (!state.isSolid()) {
                player.sendSystemMessage(Component.translatable("cantrip.mna.ascend.no_ceiling"));
                return;
            }

            for (checkPos = checkPos.above(); checkPos.getY() < player.level().getMaxBuildHeight(); checkPos = checkPos.above()) {
                state = player.level().getBlockState(checkPos);
                if (state.isAir()) {
                    BlockState above = player.level().getBlockState(checkPos.above());
                    if (above.isAir()) {
                        break;
                    }
                }
            }

            if (checkPos.getY() == player.level().getMaxBuildHeight()) {
                player.sendSystemMessage(Component.translatable("cantrip.mna.ascend.no_valid_point"));
                return;
            }

            player.level()
                .playSound(
                    null,
                    player.position().x,
                    player.position().y,
                    player.position().z,
                    SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS,
                    1.0F,
                    1.0F
                );
            TeleportHelper.teleportEntity(player, player.level().dimension(), Vec3.atBottomCenterOf(checkPos));
        }
    }

    public static void ward(Player player, ICantrip cantrip, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            DelayedEventQueue.pushEvent(
                player.level(),
                new TimedDelayedEvent<>(player.getUUID().toString() + "cantrip", 60, Triple.of(player, cantrip, hand), CantripRegistry::applyWard)
            );
        }
    }

    public static void reveal_ward(Player player, ICantrip cantrip, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            AABB bounds = new AABB(serverPlayer.blockPosition()).inflate(2.0);
            new RequestWardDataMessage(bounds).Handle(serverPlayer.serverLevel(), serverPlayer);
        }
    }

    public static void applyWard(String id, Triple<Player, ICantrip, InteractionHand> data) {
        Player player = (Player)data.getLeft();
        Level level = player.level();
        Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
            ItemStack heldOffhand = data.getRight() == InteractionHand.MAIN_HAND ? player.getOffhandItem() : player.getMainHandItem();
            ArrayList<Long> ward_positions = new ArrayList<>();
            if (heldOffhand.getItem() instanceof IAreaItem<?> areaItem) {
                AABB bounds = areaItem.getBounds(heldOffhand);
                if (bounds != null) {
                    for (int x = (int)bounds.minX; x <= (int)bounds.maxX; x++) {
                        for (int y = (int)bounds.minY; y <= (int)bounds.maxY; y++) {
                            for (int z = (int)bounds.minZ; z <= (int)bounds.maxZ; z++) {
                                BlockPos pos = new BlockPos(x, y, z);
                                BlockState state = level.getBlockState(pos);
                                if (!state.isAir()) {
                                    ward_positions.add(pos.asLong());
                                }
                            }
                        }
                    }
                }
            } else if (heldOffhand.getItem() instanceof IPositionalItem<?> positional) {
                BlockPos point = positional.getLocation(heldOffhand);
                if (point != null) {
                    BlockState state = level.getBlockState(point);
                    if (!state.isAir()) {
                        ward_positions.add(point.asLong());
                    }
                }
            } else {
                double range = 4.5;

                try {
                    range = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE);
                } catch (Throwable t) {
                    range = 4.5;
                }

                HitResult raytraceresult = player.pick(range, 0.0F, false);
                if (raytraceresult != null && raytraceresult.getType() == Type.BLOCK) {
                    BlockPos target = ((BlockHitResult)raytraceresult).getBlockPos();
                    BlockState state = level.getBlockState(target);
                    if (!state.isAir()) {
                        ward_positions.add(target.asLong());
                    }
                }
            }

            if (ward_positions.size() == 0) {
                player.sendSystemMessage(Component.translatable("cantrip.mna.ward.no_target"));
            } else {
                Optional<IPlayerCantrip> cantrip = m.getCantripData().getCantrip(((ICantrip)data.getMiddle()).getId());
                ItemStack bypassItem = cantrip.isPresent() ? cantrip.get().getStack() : ItemStack.EMPTY;
                HashMap<ChunkPos, IChunkMagic> allAffectedChunks = new HashMap<>();
                ward_positions.stream().forEach(lx -> allAffectedChunks.computeIfAbsent(new ChunkPos(lx), chunkPos -> {
                    BlockPos posx = BlockPos.of(lx);
                    if (!player.level().isLoaded(posx)) {
                        return null;
                    }

                    LevelChunk chunkAccess = player.level().getChunkAt(posx);
                    return Opt.of(ChunkMagicProvider.get(chunkAccess)).orElse(null);
                }));
                boolean all_warded = true;

                for (Long l : ward_positions) {
                    IChunkMagic magic = allAffectedChunks.get(new ChunkPos(l));
                    if (!magic.isWarded(l)) {
                        all_warded = false;
                        break;
                    }
                }

                for (Long l : ward_positions) {
                    IChunkMagic magic = allAffectedChunks.get(new ChunkPos(l));
                    BlockPos pos = BlockPos.of(l);
                    if (all_warded) {
                        magic.removeBlockWard(pos, player);
                    } else {
                        magic.wardBlock(pos, player, bypassItem);
                        ServerMessageDispatcher.sendRenderWard((ServerLevel)level, pos.asLong());
                    }
                }
            }
        });
    }

    public static void firework(Player player, ICantrip cantrip, InteractionHand hand) {
        Vec3 vec = player.position().add(player.getForward().normalize().scale(4.0)).add(0.0, 1.0, 0.0);
        MutableObject<ItemStack> fireworkStack = new MutableObject(ItemStack.EMPTY);
        Opt.of(PlayerMagicProvider.get(player))
            .ifPresent(m -> m.getCantripData().getCantrip(cantrip.getId()).ifPresent(c -> fireworkStack.setValue(c.getStack())));
        if (((ItemStack)fireworkStack.getValue()).isEmpty() || ((ItemStack)fireworkStack.getValue()).getItem() != Items.FIREWORK_ROCKET) {
            ItemStack defaultStack = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag explosion = new CompoundTag();
            CompoundTag fw = Nbt.getOrCreateTagElement(defaultStack, "Fireworks");
            DyeColor explosionColor = DyeColor.values()[(int)(Math.random() * DyeColor.values().length)];
            DyeColor explosionFade = DyeColor.values()[(int)(Math.random() * DyeColor.values().length)];
            explosion.putByte("Type", (byte)0);
            explosion.putIntArray("Colors", new int[]{explosionColor.getFireworkColor()});
            explosion.putIntArray("FadeColors", new int[]{explosionFade.getFireworkColor()});
            fw.putByte("Flight", (byte)2);
            ListTag explosions = new ListTag();
            explosions.add(explosion);
            fw.put("Explosions", explosions);
            fireworkStack.setValue(defaultStack);
        }

        FireworkRocketEntity firework = new FireworkRocketEntity(
            player.level(), null, vec.x, vec.y, vec.z, (ItemStack)fireworkStack.getValue()
        );
        player.level().addFreshEntity(firework);
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 1, false, false));
        Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> {
            if (p.hasAlliedFaction() && p.getAllyCooldown() <= 0) {
                p.summonRandomAlly(player);
            }
        });
    }

    @Override
    public int countRegisteredCantrips() {
        return this.cantrips.size();
    }

    @Nullable
    @Override
    public Optional<ICantrip> getCantrip(ResourceLocation cantripID) {
        return this.cantrips.stream().filter(c -> c.getId().equals(cantripID)).findFirst();
    }

    @Override
    public List<ICantrip> getCantrips() {
        return this.cantrips;
    }

    @Override
    public List<ICantrip> getCantrips(Player player) {
        int tier = 0;
        IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(player)).orElse(null);
        if (progression != null) {
            tier = progression.getTier();
        }

        int resolvedTier = tier;
        return this.getCantrips()
            .stream()
            .filter(
                c -> c.getTier() > resolvedTier
                    ? false
                    : c.getRequiredAdvancement() == null || ManaAndArtifice.instance.proxy.playerHasAdvancement(player, c.getRequiredAdvancement())
            )
            .collect(Collectors.toList());
    }

    @Override
    public List<ICantrip> getCantrips(int tier) {
        return this.getCantrips().stream().filter(c -> c.getTier() <= tier && c.getRequiredAdvancement() == null).collect(Collectors.toList());
    }
}
