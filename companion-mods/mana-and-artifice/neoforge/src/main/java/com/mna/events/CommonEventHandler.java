package com.mna.events;

import net.neoforged.api.distmarker.Dist;
import com.mna.ManaAndArtifice;
import com.mna.api.ManaAndArtificeMod;
import com.mna.api.capabilities.IChunkMagic;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.entities.DamageHelper;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.tools.MATags;
import com.mna.blocks.BlockInit;
import com.mna.blocks.ritual.ChalkRuneBlock;
import com.mna.capabilities.chunkdata.ChunkMagicProvider;
import com.mna.capabilities.particles.ParticleAuraProvider;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.effects.EffectInit;
import com.mna.effects.beneficial.EffectCamouflage;
import com.mna.effects.interfaces.INoCreeperLingering;
import com.mna.enchantments.framework.EnchantmentInit;
import com.mna.entities.boss.BossMonster;
import com.mna.entities.boss.PigDragon;
import com.mna.entities.constructs.animated.Construct;
import com.mna.factions.Factions;
import com.mna.gui.containers.item.ContainerPractitionersPouch;
import com.mna.gui.containers.providers.NamedGuideBook;
import com.mna.interop.CuriosInterop;
import com.mna.items.ItemInit;
import com.mna.items.armor.CouncilArmorItem;
import com.mna.items.artifice.charms.ContingencyCharm;
import com.mna.items.artifice.curio.TrickeryBracelet;
import com.mna.items.relic.CrystallizedWind;
import com.mna.items.ritual.PractitionersPouch;
import com.mna.items.ritual.PractitionersPouchPatches;
import com.mna.items.runes.ItemRuneMarking;
import com.mna.items.sorcery.MagicStaff;
import com.mna.network.ServerMessageDispatcher;
import com.mna.spells.components.ComponentTrueInvisibility;
import com.mna.tools.EntityUtil;
import com.mna.tools.InventoryUtilities;
import com.mna.tools.StructureUtils;
import com.mna.tools.SummonUtils;
import com.mna.tools.math.MathUtils;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.capabilities.Opt;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.EntityEvent.Size;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemCraftedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent.PickupXp;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;
import net.neoforged.neoforge.event.level.BlockEvent.FluidPlaceBlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent.Start;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.SlotTypePreset;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.Menus;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;
import com.mna.port.ItemHelper;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME, value = Dist.CLIENT)
public class CommonEventHandler {
    @SubscribeEvent
    public static void onItemRightClick(RightClickItem event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && event.getItemStack().getItem() == Items.LEATHER) {
            handleRightClick_Leather(player, event);
        }
    }

    private static void handleRightClick_Leather(Player player, RightClickItem event) {
        ItemStack activestack = player.getItemInHand(event.getHand());
        float f = player.getXRot();
        float f1 = player.getYRot();
        Vec3 vec3d = player.getEyePosition(1.0F);
        float f2 = Mth.cos(-f1 * (float) (Math.PI / 180.0) - (float) Math.PI);
        float f3 = Mth.sin(-f1 * (float) (Math.PI / 180.0) - (float) Math.PI);
        float f4 = -Mth.cos(-f * (float) (Math.PI / 180.0));
        float f5 = Mth.sin(-f * (float) (Math.PI / 180.0));
        float f6 = f3 * f4;
        float f7 = f2 * f4;
        double d0 = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE).getValue();
        Vec3 vec3d1 = vec3d.add(f6 * d0, f5 * d0, f7 * d0);
        BlockHitResult raytraceresult = player.level().clip(new ClipContext(vec3d, vec3d1, Block.OUTLINE, Fluid.SOURCE_ONLY, player));
        if (raytraceresult.getType() == Type.BLOCK) {
            BlockState state = player.level().getBlockState(raytraceresult.getBlockPos());
            if (state == Blocks.WATER.defaultBlockState()) {
                ItemStack vellum = new ItemStack(ItemInit.VELLUM.get());
                if (!event.getEntity().addItem(vellum)) {
                    event.getEntity().drop(vellum, true);
                }

                activestack.shrink(1);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(EntityInteract event) {
        if (!GeneralConfigValues.SummonInteractions && event.getEntity() instanceof LivingEntity && SummonUtils.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockActivated(RightClickBlock event) {
        if (!handleWardBlockEvent(event.getLevel(), event.getPos(), event.getEntity())) {
            event.setCanceled(true);
        } else {
            Level world = event.getLevel();
            if (!world.isClientSide && world.getBlockState(event.getPos()).getBlock() == Blocks.LECTERN) {
                BlockEntity te = world.getBlockEntity(event.getPos());
                if (te instanceof LecternBlockEntity) {
                    ItemStack bookStack = ((LecternBlockEntity)te).getBook();
                    if (bookStack.getItem() == ItemInit.GUIDE_BOOK.get()) {
                        if (event instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
                        if (event.getEntity().isShiftKeyDown()) {
                            ((LecternBlockEntity)te).setBook(ItemStack.EMPTY);
                            LecternBlock.resetBookState(event.getEntity(), world, event.getPos(), world.getBlockState(event.getPos()), false);
                            if (!event.getEntity().addItem(bookStack)) {
                                event.getEntity().spawnAtLocation(bookStack);
                            }
                        } else if (!ManaAndArtificeMod.checkMagicUnlock((ServerLevel)world, event.getEntity())) {
                            Menus.openScreen((ServerPlayer)event.getEntity(), new NamedGuideBook());
                        }

                        return;
                    }
                }
            }

            var map = event.getItemStack().getTagEnchantments();
            if (map.getLevel(EnchantmentInit.RETURNING.asHolder()) > 0) {
                BlockState state = event.getLevel().getBlockState(event.getPos());
                if (state.getBlock() != BlockInit.RUNIC_ANVIL.get()) {
                    if (event instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
                }
            }
        }
    }

    private static boolean handleWardBlockEvent(Level world, BlockPos pos, @Nullable Player player) {
        if (player != null && player.isCreative()) {
            return true;
        }

        LevelChunk chunkAccess = world.getChunkAt(pos);
        Opt<IChunkMagic> chunkmagic = Opt.of(ChunkMagicProvider.get(chunkAccess));
        if (chunkmagic.isPresent() && chunkmagic.resolve().get().blockInteractionFor(pos, player)) {
            if (!player.level().isClientSide()) {
                if (player.getPersistentData().getInt("warded_notification_cooldown") == 0) {
                    player.sendSystemMessage(Component.translatable("helptip.mna.block_warded").withStyle(ChatFormatting.AQUA));
                    player.getPersistentData().putInt("warded_notification_cooldown", 10);
                }

                ServerMessageDispatcher.sendRenderWard((ServerPlayer)player, pos.asLong());
            }

            return false;
        } else {
            return true;
        }
    }

    private static void handleBossArenaBlockEvent(Level world, BlockEvent event, @Nullable Player player) {
        if (!GeneralConfigValues.DisableBossArenaProtection && (player == null || !player.isCreative())) {
            if (!(event.getState().getBlock() instanceof ChalkRuneBlock)) {
                if (world instanceof ServerLevel && StructureUtils.isPointInAnyStructure((ServerLevel)world, event.getPos(), MATags.Structures.BOSS_ARENAS)) {
                    if (player != null) {
                        int bosses = world.getEntities(player, new AABB(event.getPos()).inflate(64.0), e -> e.isAlive() && e instanceof BossMonster).size();
                        if (bosses == 0 && player.getPersistentData().getInt("boss_arena_notification_cooldown") == 0) {
                            player.sendSystemMessage(Component.translatable("helptip.mna.boss_break_denied").withStyle(ChatFormatting.AQUA));
                            player.getPersistentData().putInt("boss_arena_notification_cooldown", 1200);
                        }
                    }

                    if (event instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onExplosionStart(Start event) {
        Level world = event.getLevel();

        for (int i = 0; i < 7; i++) {
            BlockPos pos = i == 0
                ? BlockPos.containing(event.getExplosion().center())
                : getExplosionExtent(event.getExplosion(), Direction.values()[i - 1]);
            if (world instanceof ServerLevel && StructureUtils.isPointInAnyStructure((ServerLevel)world, pos, MATags.Structures.BOSS_ARENAS)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BreakEvent event) {
        Level world = (Level)event.getLevel();
        handleBossArenaBlockEvent(world, event, event.getPlayer());
        if (!handleWardBlockEvent(world, event.getPos(), event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onVanillaGameEvent(VanillaGameEvent event) {
        if (event.getVanillaEvent() == GameEvent.BLOCK_DESTROY) {
            BlockPos pos = BlockPos.containing(event.getEventPosition());
            LevelChunk chunkAccess = event.getLevel().getChunkAt(pos);
            Opt.of(ChunkMagicProvider.get(chunkAccess)).ifPresent(c -> c.removeBlockWard(pos));
        }
    }

    @SubscribeEvent
    public static void onFluidPlace(FluidPlaceBlockEvent event) {
        handleBossArenaBlockEvent((Level)event.getLevel(), event, null);
    }

    @SubscribeEvent
    public static void onBlockPlace(EntityPlaceEvent event) {
        handleBossArenaBlockEvent((Level)event.getLevel(), event, event.getEntity() instanceof Player ? (Player)event.getEntity() : null);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.getPersistentData().contains("mna:flung")) {
            long flingtime = player.getPersistentData().getLong("mna:fling_time");
            boolean flingEffect = player.level().getGameTime() - flingtime >= 3L;
            if (!player.isInWater() && !player.onGround()) {
                if (player.horizontalCollision) {
                    if (!CuriosInterop.IsItemInCurioSlot(ItemInit.AIR_CAST_RING.get(), player, SlotTypePreset.RING)
                        && !CrystallizedWind.FindOn(player)
                        && flingEffect) {
                        player.hurt(player.damageSources().flyIntoWall(), player.getPersistentData().getFloat("mna:flung") * 3.0F);
                        player.level()
                            .playSound(
                                null,
                                player.position().x,
                                player.position().y,
                                player.position().z,
                                SFX.Entity.Spellbreaker.SHIELD_BASH,
                                SoundSource.PLAYERS,
                                0.3F,
                                1.0F
                            );
                    }

                    player.getPersistentData().remove("mna:flung");
                }
            } else if (flingEffect) {
                player.getPersistentData().remove("mna:flung");
            }
        }

        int breakCD = player.getPersistentData().getInt("boss_arena_notification_cooldown");
        if (breakCD > 0) {
            player.getPersistentData().putInt("boss_arena_notification_cooldown", --breakCD);
        }

        int wardCD = player.getPersistentData().getInt("warded_notification_cooldown");
        if (wardCD > 0) {
            player.getPersistentData().putInt("warded_notification_cooldown", --wardCD);
        }

        if (player.getPersistentData().contains("mna_remove_flight")) {
            int remaining = player.getPersistentData().getInt("mna_remove_flight") - 1;
            ManaAndArtifice.instance.proxy.setFlightEnabled(player, false);
            if (remaining == 0) {
                player.getPersistentData().remove("mna_remove_flight");
            } else {
                player.getPersistentData().putInt("mna_remove_flight", remaining);
            }
        }

        if (!player.onGround()
            && player.getDeltaMovement().y < 0.0
            && player.fallDistance > 4.0F
            && player instanceof ServerPlayer
            && !player.hasEffect(MobEffects.SLOW_FALLING)
            && getDistanceToGround(player) <= Math.abs(player.getDeltaMovement().y * 10.0)) {
            ContingencyCharm.CheckAndConsumeCharmCharge((ServerPlayer)player, ContingencyCharm.ContingencyEvent.FALL);
        }

        Optional<SlotResult> trickery = Curios.findCurios(event.getEntity(), ItemInit.TRICKERY_BRACELET.get()).stream().findFirst();
        if (trickery.isPresent()) {
            boolean crouching = event.getEntity().isShiftKeyDown();
            if (crouching) {
                TrickeryBracelet.ApplyMoveSpeed(player);
            } else {
                TrickeryBracelet.RemoveMoveSpeed(player);
            }

            player.setInvisible(crouching || EntityUtil.shouldBeInvisible(player));
        } else {
            TrickeryBracelet.RemoveMoveSpeed(player);
        }

        if (!event.getEntity().level().isClientSide()
            && event.getEntity().isInWater()
            && event.getEntity().hasEffect(Effects.holder(EffectInit.MIST_FORM.get()))
            && event.getEntity().level().getGameTime() % 20L == 0L) {
            event.getEntity().hurt(DamageHelper.forType(DamageHelper.DISPERSE, event.getEntity().level().registryAccess()), 5.0F);
        }

        if (event.getEntity().hasEffect(Effects.holder(EffectInit.POSSESSION.get())) && event.getEntity().getPersistentData().contains("posessed_entity_id")) {
            int id = event.getEntity().getPersistentData().getInt("posessed_entity_id");
            Entity e = event.getEntity().level().getEntity(id);
            if (e == null || !(e instanceof Mob) || !e.isAlive()) {
                event.getEntity().getPersistentData().remove("posessed_entity_id");
                event.getEntity().removeEffect(Effects.holder(EffectInit.POSSESSION.get()));
            }
        }

        Opt.of(PlayerProgressionProvider.get(event.getEntity())).ifPresent(p -> {
            if (p.getAlliedFaction() == Factions.UNDEAD) {
                if (isPlayerInDaylight(event.getEntity()) && !event.getEntity().isInWaterRainOrBubble() && !event.getEntity().hasEffect(Effects.holder(EffectInit.SOAKED.get()))) {
                    if (event.getEntity().hasItemInSlot(EquipmentSlot.HEAD)) {
                        if (event.getEntity().level().getRandom().nextFloat() < 0.05F) {
                            ItemStack headslot = event.getEntity().getItemBySlot(EquipmentSlot.HEAD);
                            ItemHelper.hurtAndBreak(headslot, 1, event.getEntity(), e -> {});
                        }
                    } else {
                        event.getEntity().igniteForSeconds(8);
                    }
                } else if (event.getEntity().isInWater() && event.getEntity().getEffect(MobEffects.WATER_BREATHING) == null) {
                    event.getEntity().addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 1, false, false, true));
                }

                int frostWalkerLevelMH = player.getMainHandItem().getItem() instanceof MagicStaff ? player.getMainHandItem().getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.FROST_WALKER)) : 0;
                int frostWalkerLevelOH = player.getOffhandItem().getItem() instanceof MagicStaff ? player.getOffhandItem().getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.FROST_WALKER)) : 0;
                int frostWalkerLevel = Math.max(frostWalkerLevelMH, frostWalkerLevelOH);
                if (frostWalkerLevel > 0 && !event.getEntity().level().isClientSide()) {
                    MobEffectInstance existing = player.getEffect(Effects.holder(EffectInit.AURA_OF_FROST.get()));
                    if (existing == null || existing.getDuration() < 20) {
                        player.addEffect(new MobEffectInstance(Effects.holder(EffectInit.AURA_OF_FROST.get()), 201, frostWalkerLevel));
                    }
                }
            }
        });
        if (ItemInit.COUNCIL_ARMOR__CHEST.get().isSetEquipped(event.getEntity())) {
            CouncilArmorItem.tickReflectCharges(event.getEntity());
        }

        if (event.getEntity().level().isClientSide()) {
            Opt.of(ParticleAuraProvider.get(event.getEntity())).ifPresent(a -> {
                a.requestIfNeeded(player);
                Minecraft m = Minecraft.getInstance();
                if (!m.options.getCameraType().isFirstPerson() || a.showInFirstPerson()) {
                    a.spawn(event.getEntity().level(), event.getEntity().position(), Vec3.directionFromRotation(new Vec2(event.getEntity().getXRot(), event.getEntity().yBodyRot)));
                }
            });
            if (event.getEntity().autoSpinAttackTicks > 0 && event.getEntity().getItemInHand(InteractionHand.MAIN_HAND).getItem() == ItemInit.HELLFIRE_TRIDENT.get()) {
                Vec3 vel = event.getEntity().getDeltaMovement();

                for (int i = 0; i < 5; i++) {
                    event.getEntity()
                        .level()
                        .addParticle(
                            new MAParticleType(ParticleInit.HELLFIRE.get()),
                            event.getEntity().getX() + Math.random() * vel.x,
                            event.getEntity().getY() + Math.random() * vel.y,
                            event.getEntity().getZ() + Math.random() * vel.z,
                            0.0,
                            0.0,
                            0.0
                        );
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerPickupItem(ItemEntityPickupEvent.Pre event) {
        ItemStack pickedUpItem = event.getItemEntity().getItem();
        int originalQty = pickedUpItem.getCount();
        Inventory inv = event.getPlayer().getInventory();
        boolean modifiedCollection = false;
        int openSlot = -1;
        if (event.getPlayer().containerMenu instanceof ContainerPractitionersPouch cpp) {
            openSlot = event.getPlayer().getInventory().selected;
        }

        Optional<SlotResult> curioSlot = CuriosInterop.GetSingleItem(
            event.getPlayer(), ItemInit.PRACTITIONERS_POUCH.get(), ItemInit.MITHIONS_MAGNIFICENT_MBAG.get()
        );
        if (curioSlot.isPresent()) {
            ItemStack invStack = curioSlot.get().stack();
            if (!invStack.isEmpty() && invStack.getItem() instanceof PractitionersPouch) {
                PractitionersPouch pouchItem = (PractitionersPouch)invStack.getItem();
                if (pouchItem.getPatchLevel(invStack, PractitionersPouchPatches.COLLECTION) > 0 && pouchItem.hasRoomForItem(invStack, pickedUpItem)) {
                    pickedUpItem = pouchItem.insertItem(invStack, pickedUpItem);
                    modifiedCollection = originalQty != pickedUpItem.getCount();
                }

                if (pickedUpItem.isEmpty()) {
                    event.getPlayer().take(event.getItemEntity(), originalQty);
                    event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
                    event.getItemEntity().remove(RemovalReason.DISCARDED);
                    return;
                }

                if (pouchItem.getPatchLevel(invStack, PractitionersPouchPatches.VOID) > 0 && pouchItem.shouldVoidItem(invStack, pickedUpItem)) {
                    event.getPlayer().take(event.getItemEntity(), originalQty);
                    event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
                    event.getItemEntity().remove(RemovalReason.DISCARDED);
                    return;
                }
            }
        }

        if (!pickedUpItem.isEmpty()) {
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (openSlot != i) {
                    ItemStack invStack = inv.getItem(i);
                    if (!invStack.isEmpty() && invStack.getItem() instanceof PractitionersPouch) {
                        PractitionersPouch pouchItem = (PractitionersPouch)invStack.getItem();
                        if (pouchItem.getPatchLevel(invStack, PractitionersPouchPatches.COLLECTION) > 0 && pouchItem.hasRoomForItem(invStack, pickedUpItem)) {
                            pickedUpItem = pouchItem.insertItem(invStack, pickedUpItem);
                            modifiedCollection = originalQty != pickedUpItem.getCount();
                        }

                        if (pickedUpItem.isEmpty()) {
                            event.getPlayer().take(event.getItemEntity(), originalQty);
                            event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
                            event.getItemEntity().remove(RemovalReason.DISCARDED);
                            return;
                        }

                        if (pouchItem.getPatchLevel(invStack, PractitionersPouchPatches.VOID) > 0 && pouchItem.shouldVoidItem(invStack, pickedUpItem)) {
                            event.getPlayer().take(event.getItemEntity(), originalQty);
                            event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
                            event.getItemEntity().remove(RemovalReason.DISCARDED);
                            return;
                        }
                    }
                }
            }
        }

        if (modifiedCollection && !pickedUpItem.isEmpty()) {
            event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
            event.getItemEntity().setItem(pickedUpItem);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (living.getPersistentData().contains("mna_remove_ginvis")) {
            int remaining = living.getPersistentData().getInt("mna_remove_ginvis") - 1;
            EntityUtil.removeInvisibility(living);
            if (remaining == 0) {
                living.getPersistentData().remove("mna_remove_ginvis");
            } else {
                living.getPersistentData().putInt("mna_remove_ginvis", remaining);
            }
        }

        if (living.getPersistentData().contains("mna:flung")) {
            if (living.isInWater()) {
                living.getPersistentData().remove("mna:flung");
            } else if (living.horizontalCollision) {
                if (!living.onGround()) {
                    long flingtime = living.getPersistentData().getLong("mna:fling_time");
                    if (living.level().getGameTime() - flingtime >= 3L) {
                        living.hurt(
                            DamageHelper.createSourcedType(DamageTypes.FLY_INTO_WALL, living.level().registryAccess(), living),
                            living.getPersistentData().getFloat("mna:flung") * 3.0F
                        );
                        living.level()
                            .playSound(
                                null,
                                living.position().x,
                                living.position().y,
                                living.position().z,
                                SFX.Entity.Spellbreaker.SHIELD_BASH,
                                SoundSource.HOSTILE,
                                0.3F,
                                1.0F
                            );
                    }
                }

                living.getPersistentData().remove("mna:flung");
            }
        }

        boolean isInWater = living.isInWater();
        boolean isWet = living.isInWaterRainOrBubble();
        if (living.getEffect(Effects.holder(EffectInit.WATERY_GRAVE.get())) != null && isInWater) {
            living.push(0.0, -0.2, 0.0);
        }

        if (living.getEffect(Effects.holder(EffectInit.GRAVITY_WELL.get())) != null && !living.onGround() && !isInWater && !living.isInLava()) {
            living.push(0.0, -0.2, 0.0);
        }

        if (!living.hasEffect(Effects.holder(EffectInit.SOAKED.get()))) {
            if (isWet && !(living instanceof Player player && player.isSpectator())) {
                living.addEffect(new MobEffectInstance(Effects.holder(EffectInit.SOAKED.get()), 300, 0));
            }
        } else if (living.isOnFire()) {
            living.setRemainingFireTicks(0);
        }

        if (living instanceof Mob monster) {
            LivingEntity target = monster.getTarget();
            if (target != null) {
                MobEffectInstance effect = target.getEffect(Effects.holder(EffectInit.GREATER_INVISIBILITY.get()));
                boolean clearTarget = false;
                if (effect != null && !ComponentTrueInvisibility.IsDisabledFor(target) && monster.distanceToSqr(target) > 3.0) {
                    clearTarget = true;
                }

                effect = target.getEffect(MobEffects.INVISIBILITY);
                if (effect != null && monster.distanceToSqr(target) > 16.0) {
                    clearTarget = true;
                }

                effect = target.getEffect(Effects.holder(EffectInit.CAMOUFLAGE.get()));
                if (effect != null) {
                    float camoPercent = EffectCamouflage.getCamoflagePercent(target);
                    float disengageDistance = Mth.lerp(camoPercent, 8.0F, 50.0F);
                    if (monster.distanceToSqr(target) > disengageDistance) {
                        clearTarget = true;
                    }
                }

                effect = target.getEffect(Effects.holder(EffectInit.POSSESSION.get()));
                if (effect != null && effect.getAmplifier() == 2) {
                    clearTarget = true;
                }

                if (target instanceof Construct construct && construct.isDefeated()) {
                    clearTarget = true;
                }

                if (clearTarget) {
                    monster.setTarget(null);
                }
            }

            if (SummonUtils.isSummon(monster) && SummonUtils.getSummoner(monster) == null) {
                monster.kill();
            }
        }

        if (living.level().isClientSide() && living.isFallFlying()) {
            BlockPos pos = living.blockPosition();
            int count = 0;

            for (BlockState state = living.level().getBlockState(pos); state.getBlock() != Blocks.WATER && count < 3; count++) {
                pos = pos.below();
                state = living.level().getBlockState(pos);
            }

            if (count < 3) {
                Vec3 c = Vec3.atCenterOf(pos).add(-0.1, 0.5, -0.1);

                for (int i = 0; i < 5; i++) {
                    Vec3 tempPos = c.add(Math.random() * 0.2, 0.0, Math.random() * 0.2);
                    living.level().addParticle(ParticleTypes.SPLASH, tempPos.x, tempPos.y, tempPos.z, 0.0, 0.25, 0.0);
                }
            }
        }

        float desiredScale = 1.0F;
        CompoundTag tag = living.getPersistentData();
        float actualScale = tag.getFloat("mna_entity_scale");
        float prevScale = tag.getFloat("mna_entity_scale_prev");
        if (actualScale <= 0.0F) {
            actualScale = 1.0F;
        }

        MobEffectInstance effect = living.getEffect(Effects.holder(EffectInit.REDUCE.get()));
        if (effect != null) {
            desiredScale -= 0.1F * (effect.getAmplifier() + 1);
        }

        effect = living.getEffect(Effects.holder(EffectInit.ENLARGE.get()));
        if (effect != null) {
            desiredScale += 0.1F * (effect.getAmplifier() + 1);
            if (living instanceof Player player
                && player.getGameProfile() != null
                && player.getGameProfile().getId() != null
                && player.getGameProfile().getId().toString() == "c10026c1-3b38-401a-8e4a-590cba8037b4") {
                desiredScale += 0.5F * (effect.getAmplifier() + 1);
            }
        }

        if (desiredScale < 0.2F) {
            desiredScale = 0.2F;
        } else if (desiredScale > 5.0F) {
            desiredScale = 5.0F;
        }

        if (desiredScale != actualScale) {
            float delta = desiredScale < actualScale ? -0.1F : 0.1F;
            if (Math.abs(desiredScale - actualScale) < 0.1F) {
                actualScale = desiredScale;
                delta = 0.0F;
            }

            tag.putFloat("mna_entity_scale_prev", actualScale);
            tag.putFloat("mna_entity_scale", actualScale + delta);
            living.refreshDimensions();
        } else if (actualScale != prevScale) {
            tag.putFloat("mna_entity_scale_prev", actualScale);
            tag.putFloat("mna_entity_scale", actualScale);
            living.refreshDimensions();
        }
    }

    @SubscribeEvent
    public static void onEntityChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity entity = event.getEntity();
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && entity instanceof Mob monster) {
            boolean clearTarget = false;
            MobEffectInstance effect = target.getEffect(Effects.holder(EffectInit.GREATER_INVISIBILITY.get()));
            if (effect != null && !ComponentTrueInvisibility.IsDisabledFor(event.getEntity()) && monster.distanceToSqr(target) > 3.0) {
                clearTarget = true;
            }

            effect = target.getEffect(MobEffects.INVISIBILITY);
            if (effect != null && monster.distanceToSqr(target) > 16.0) {
                clearTarget = true;
            }

            effect = target.getEffect(Effects.holder(EffectInit.CAMOUFLAGE.get()));
            if (effect != null) {
                float camoPercent = EffectCamouflage.getCamoflagePercent(target);
                float disengageDistance = Mth.lerp(camoPercent, 8.0F, 50.0F);
                if (monster.distanceToSqr(target) > disengageDistance) {
                    clearTarget = true;
                }
            }

            if (target instanceof Construct construct && construct.isDefeated()) {
                clearTarget = true;
            }

            if (clearTarget) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onEntitySizeChange(Size event) {
        if (event.getEntity().isAddedToLevel() && event.getEntity() instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)event.getEntity();
            float scale = living.getPersistentData().getFloat("mna_entity_scale");
            if (scale != 1.0F) {
                event.setNewSize(event.getNewSize().scale(scale));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingJump(LivingJumpEvent event) {
        if (event.getEntity().getEffect(Effects.holder(EffectInit.PILGRIM.get())) != null) {
            event.getEntity().push((float)(event.getEntity().getDeltaMovement().x * 0.15), 0.25, (float)(event.getEntity().getDeltaMovement().z * 0.15));
        }

        MobEffectInstance enlorj = event.getEntity().getEffect(Effects.holder(EffectInit.ENLARGE.get()));
        if (enlorj != null) {
            int amp = enlorj.getAmplifier() + 1;
            event.getEntity()
                .push((float)(event.getEntity().getDeltaMovement().x * (0.1 * amp)), 0.05 * amp, (float)(event.getEntity().getDeltaMovement().z * (0.1 * amp)));
        }

        if (event.getEntity() instanceof Player) {
            Player player = (Player)event.getEntity();
            if (!ItemInit.DEMON_ARMOR_BOOTS.get().handlePlayerJump(player) && GeneralConfigValues.FixJumpBoost) {
                MobEffectInstance jumpEffect = event.getEntity().getEffect(MobEffects.JUMP);
                if (jumpEffect != null) {
                    float multiplier = (float)event.getEntity().getAttributeValue(Attributes.MOVEMENT_SPEED) * jumpEffect.getAmplifier();
                    event.getEntity()
                        .push((float)(event.getEntity().getDeltaMovement().x * multiplier), 0.0, (float)(event.getEntity().getDeltaMovement().z * multiplier));
                }
            }

            if (player.isCrouching() && !player.level().isClientSide) {
                int frostWalkerLevelMH = player.getMainHandItem().getItem() instanceof MagicStaff ? player.getMainHandItem().getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.FROST_WALKER)) : 0;
                int frostWalkerLevelOH = player.getOffhandItem().getItem() instanceof MagicStaff ? player.getOffhandItem().getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.FROST_WALKER)) : 0;
                int frostWalkerLevel = Math.max(frostWalkerLevelMH, frostWalkerLevelOH);
                if (frostWalkerLevel > 0) {
                    Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> {
                        if (p.getAlliedFaction() == Factions.UNDEAD) {
                            player.addEffect(new MobEffectInstance(Effects.holder(EffectInit.MIST_FORM.get()), 80 * frostWalkerLevel, 1));
                        }
                    });
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerChangeDimension(PlayerChangedDimensionEvent event) {
        if (event.getEntity().getEffect(Effects.holder(EffectInit.CHRONO_ANCHOR.get())) != null) {
            event.getEntity().removeEffect(Effects.holder(EffectInit.CHRONO_ANCHOR.get()));
        }

        SummonUtils.getSummons(event.getEntity(), event.getEntity().getServer().getLevel(event.getFrom())).forEach(s -> s.kill());
        Opt.of(PlayerMagicProvider.get(event.getEntity())).ifPresent(m -> {
            m.setSyncGrimoire();
            m.setSyncRote();
            m.getCantripData().setNeedsSync();
            m.getCastingResource().setNeedsSync();
            m.forceSync();
        });
        ServerMessageDispatcher.sendWellspringPowerNetworkSyncMessage(event.getTo(), (ServerPlayer)event.getEntity(), true);
    }

    @SubscribeEvent
    public static void onPlayerSleep(PlayerWakeUpEvent event) {
        BlockPos bp = event.getEntity().blockPosition();
        BlockState bedState = event.getEntity().level().getBlockState(bp);
        if (bedState.getBlock() == BlockInit.COFFIN.get()) {
            Player player = event.getEntity();
            Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> {
                if (p.getAlliedFaction() == Factions.UNDEAD) {
                    long lastRestTime = player.getPersistentData().getLong("last_coffin_boost");
                    long curTime = player.level().getGameTime();
                    float pct = MathUtils.clamp01((float)(curTime - lastRestTime) / GeneralConfigValues.UndeadCoffinSoulsDelay);
                    Opt.of(PlayerMagicProvider.get(event.getEntity())).ifPresent(m -> {
                        m.getCastingResource().restore((float)(m.getCastingResource().getMaxAmount() * GeneralConfigValues.UndeadCoffinSoulsRestored * pct));
                        player.getPersistentData().putLong("last_coffin_boost", curTime);
                    });
                }
            });
        }
    }

    @SubscribeEvent
    public static void onCreeperExplosionEnderguard(ExplosionEvent.Start event) {
        if (event.getExplosion().getDirectSourceEntity() instanceof Creeper creeper) {
            Optional<Player> player = creeper.level()
                .getEntitiesOfClass(Player.class, creeper.getBoundingBox().inflate(5.0), p -> ItemInit.ENDERGUARD_AMULET.get().isEquippedAndHasMana(p, 50.0F, false))
                .stream()
                .findFirst();
            if (player.isPresent()) {
                Curios.findFirstCurio(player.get(), ItemInit.ENDERGUARD_AMULET.get())
                    .ifPresent(
                        t -> {
                            if (ItemInit.ENDERGUARD_AMULET.get().consumeMana(t.stack(), 50.0F, player.get())) {
                                int count = 0;

                                while (count++ < 50) {
                                    double x = creeper.getX() + (creeper.getRandom().nextDouble() - 0.5) * 32.0;
                                    double y = Mth.clamp(
                                        creeper.getY() + (creeper.getRandom().nextInt(16) - 8), 0.0, creeper.level().getHeight() - 1
                                    );
                                    double z = creeper.getZ() + (creeper.getRandom().nextDouble() - 0.5) * 32.0;
                                    Vec3 newPos = new Vec3(x, y, z);
                                    if (newPos.distanceToSqr(player.get().position()) >= 36.0 && creeper.randomTeleport(x, y, z, true)) {
                                        if (event instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
                                        float f = creeper.isPowered() ? 2.0F : 1.0F;
                                        creeper.level()
                                            .explode(null, creeper.getX(), creeper.getY(), creeper.getZ(), 3.0F * f, ExplosionInteraction.MOB);
                                        creeper.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
                                        break;
                                    }
                                }
                            }
                        }
                    );
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLeftClickEmpty(LeftClickEmpty event) {
        Entity mount = event.getEntity().getVehicle();
        if (mount != null && mount instanceof Construct) {
            ((Construct)mount).soundHorn();
        }
    }

    @SubscribeEvent
    public static void onPlayerSize(Size event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player)event.getEntity();
            if (player.getActiveEffectsMap() != null) {
                MobEffectInstance mistForm = player.getEffect(Effects.holder(EffectInit.MIST_FORM.get()));
                if (mistForm != null && mistForm.getDuration() > 5) {
                    event.setNewSize(EntityDimensions.fixed(0.5F, 0.5F));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEntityDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof PathfinderMob && SummonUtils.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityDropXP(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof PathfinderMob && SummonUtils.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerPickupXP(PickupXp event) {
        Player player = event.getEntity();
        Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> {
            if (p.getAlliedFaction() == Factions.UNDEAD) {
                int enchantMagnitude = EnchantmentHelper.getEnchantmentLevel(EnchantmentInit.XP_TO_SOULS.asHolder(), player);
                if (enchantMagnitude > 0) {
                    if (event instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
                    ExperienceOrb orb = event.getOrb();
                    player.takeXpDelay = 2;
                    player.take(orb, 1);
                    int souls = orb.value * 5 * enchantMagnitude;
                    orb.value /= 2;
                    if (orb.value > 0) {
                        player.giveExperiencePoints(orb.value);
                    }

                    orb.remove(RemovalReason.KILLED);
                    Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> m.getCastingResource().restore(souls));
                }
            }
        });
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof AreaEffectCloud aec) {
            net.minecraft.world.item.alchemy.PotionContents pc = net.neoforged.fml.util.ObfuscationReflectionHelper.getPrivateValue(AreaEffectCloud.class, aec, "potionContents");
            if (pc != null && java.util.stream.StreamSupport.stream(pc.getAllEffects().spliterator(), false).anyMatch(e -> e.getEffect().value() instanceof INoCreeperLingering)) {
                event.setCanceled(true);
            }
        }

        if (event.getEntity() instanceof LivingEntity) {
            event.getEntity().getPersistentData().putFloat("mna_entity_scale", 1.0F);
            event.getEntity().getPersistentData().putFloat("mna_entity_scale_prev", 1.0F);
        }
    }

    @SubscribeEvent
    public static void canEntityContinueSleeping(CanContinueSleepingEvent event) {
        MobEffectInstance e = event.getEntity().getEffect(Effects.holder(EffectInit.COLD_DARK.get()));
        if (e != null) {
            event.setContinueSleeping(true);
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!event.getProjectile().level().isClientSide()
            && event.getProjectile() instanceof AbstractArrow
            && event.getProjectile().getPersistentData().contains("return_on_next_arrow_shot")) {
            Entity owner = ((AbstractArrow)event.getProjectile()).getOwner();
            if (owner != null && owner instanceof Player) {
                if (((AbstractArrow)event.getProjectile()).pickup == Pickup.CREATIVE_ONLY && !((Player)owner).isCreative()) {
                    return;
                }

                if (((AbstractArrow)event.getProjectile()).pickup == Pickup.DISALLOWED) {
                    return;
                }

                ItemStack returnStack = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, (CompoundTag)event.getProjectile().getPersistentData().get("return_stack"));
                if (!returnStack.isEmpty() && !((Player)owner).isCreative()) {
                    boolean drop = true;
                    if (event.getProjectile().getPersistentData().getBoolean("cannon_shot")) {
                        returnStack = InventoryUtilities.mergeToPlayerInvPrioritizeOffhand((Player)owner, returnStack);
                        drop = !returnStack.isEmpty();
                    } else {
                        drop = !((Player)owner).addItem(returnStack);
                    }

                    if (drop) {
                        ((Player)owner).drop(returnStack, true);
                    }
                }

                event.getProjectile().discard();
            }
        }
    }

    @SubscribeEvent
    public static void onArrowLoose(ArrowLooseEvent event) {
        if (event.hasAmmo() && event.getEntity() instanceof Player) {
            ItemStack itemstack = event.getEntity().getProjectile(event.getBow());
            if (!itemstack.isEmpty() && itemstack.getEnchantmentLevel(EnchantmentInit.RETURNING.asHolder()) > 0) {
                event.getEntity().getPersistentData().putBoolean("return_on_next_arrow_shot", true);
                ItemStack toReturn = itemstack.copy();
                toReturn.setCount(1);
                event.getEntity().getPersistentData().put("return_stack", toReturn.saveOptional(net.minecraft.core.RegistryAccess.EMPTY));
                return;
            }
        }

        event.getEntity().getPersistentData().remove("return_on_next_arrow_shot");
    }

    @SubscribeEvent
    public static void onEntityAddedToWorld(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof AbstractArrow) {
            AbstractArrow arrow = (AbstractArrow)event.getEntity();
            if (arrow.getOwner() != null && arrow.getOwner().getPersistentData().contains("return_on_next_arrow_shot")) {
                arrow.getPersistentData().putBoolean("return_on_next_arrow_shot", true);
                if (arrow.getOwner().getPersistentData().contains("return_stack")) {
                    arrow.getPersistentData().put("return_stack", arrow.getOwner().getPersistentData().get("return_stack"));
                }

                arrow.getOwner().getPersistentData().remove("return_on_next_arrow_shot");
                arrow.getOwner().getPersistentData().remove("return_stack");
            }
        }

        if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof EnderDragon) {
            EnderDragon dragon = (EnderDragon)event.getEntity();
            EndDragonFight fight = dragon.getDragonFight();
            if (fight != null && fight.hasPreviouslyKilledDragon()) {
                AABB search = dragon.getBoundingBox().inflate(256.0);
                List<ItemEntity> items = dragon.level()
                    .getEntities(dragon, search, e -> e instanceof ItemEntity)
                    .stream()
                    .map(e -> (ItemEntity)e)
                    .collect(Collectors.toList());
                boolean foundChop = items.stream().anyMatch(e -> e.getItem().getItem() == Items.PORKCHOP || e.getItem().getItem() == Items.COOKED_PORKCHOP);
                boolean foundCookie = items.stream().anyMatch(e -> e.getItem().getItem() == Items.COOKIE);
                if (foundChop && foundCookie) {
                    if (event instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
                    PigDragon pd = new PigDragon(dragon.level());
                    pd.setPos(dragon.position());
                    dragon.level().addFreshEntity(pd);
                    dragon.remove(RemovalReason.DISCARDED);
                    fight.setDragonKilled(dragon);
                } else {
                    dragon.level()
                        .getNearbyPlayers(new TargetingConditions(false).ignoreInvisibilityTesting().ignoreLineOfSight().range(256.0), null, search)
                        .stream()
                        .forEach(p -> p.sendSystemMessage(Component.translatable("helptip.mna.pigdragon").withStyle(ChatFormatting.AQUA)));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingGearChange(LivingEquipmentChangeEvent event) {
        int newLoyalty = event.getFrom().getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.LOYALTY));
        SummonUtils.setBonusSummons(event.getEntity(), newLoyalty);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerClone(Clone event) {
        if (event.isWasDeath()) {
            Player player = event.getEntity();
            Player original = event.getOriginal();
            CompoundTag soulbound_inventory = original.getPersistentData().getCompound("mna_soulbound_inventory");
            CompoundTag soulbound_curios = original.getPersistentData().getCompound("mna_soulbound_curios");
            CompoundTag last_death_data = original.getPersistentData().getCompound("mna_last_death_data");

            for (int i = 0; i < original.getInventory().getContainerSize(); i++) {
                if (soulbound_inventory.contains("slot_" + i)) {
                    CompoundTag itemTag = soulbound_inventory.getCompound("slot_" + i);
                    ItemStack soulboundStack = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, itemTag);
                    player.getInventory().setItem(i, soulboundStack);
                }
            }

            Curios.getCuriosHandler(player).ifPresent(c -> c.getCurios().forEach((identifier, stackHandler) -> {
                if (soulbound_curios.contains(identifier)) {
                    CompoundTag tagForIdentifier = soulbound_curios.getCompound(identifier);

                    for (int ix = 0; ix < stackHandler.getSlots(); ix++) {
                        if (tagForIdentifier.contains("slot_" + ix)) {
                            CompoundTag itemTagx = tagForIdentifier.getCompound("slot_" + ix);
                            ItemStack soulboundStackx = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, itemTagx);
                            stackHandler.getStacks().setStackInSlot(ix, soulboundStackx);
                        }
                    }
                }
            }));
            player.getPersistentData().put("mna_last_death_data", last_death_data);
            player.getPersistentData().remove("mna_soulbound_inventory");
            player.getPersistentData().remove("mna_soulbound_curios");
        }
    }

    public static void onCalculatingVisibility(LivingVisibilityEvent event) {
        if (event.getEntity().hasEffect(Effects.holder(EffectInit.CAMOUFLAGE.get()))) {
            float camoPercent = 1.0F - 0.6F * EffectCamouflage.getCamoflagePercent(event.getEntity());
            event.modifyVisibility(camoPercent);
        }

        if (event.getEntity().hasEffect(Effects.holder(EffectInit.GREATER_INVISIBILITY.get())) && !ComponentTrueInvisibility.IsDisabledFor(event.getEntity())) {
            event.modifyVisibility(0.0);
        }
    }

    @SubscribeEvent
    public static void onAdvancementComplete(AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ServerMessageDispatcher.sendAdvancementUnlocked(sp, event.getAdvancement());
        }
    }

    @SubscribeEvent
    public static void onEntityTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof LivingEntity living) {
            Level world = living.level();
            Opt.of(WorldMagicProvider.get(world)).ifPresent(m -> {
                if (m.isInterdicted(living, event.getPrev(), event.getTarget())) {
                    if (event instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
                    if (living instanceof Player player) {
                        player.sendSystemMessage(Component.translatable("gui.mna.interdicted"));
                    }
                }
            });
        }
    }

    @SubscribeEvent
    public static void onItemCrafted(ItemCraftedEvent event) {
        ItemStack outputStack = event.getCrafting();
        Container inventory = event.getInventory();
        ItemStack inputRune = ItemStack.EMPTY;
        int itemCount = 0;

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack ingredient = inventory.getItem(i);
            if (!ingredient.isEmpty()) {
                itemCount++;
            }

            if (ingredient.getItem() instanceof ItemRuneMarking) {
                inputRune = ingredient;
            }
        }

        if (itemCount == 1 && outputStack.getItem() instanceof ItemRuneMarking) {
            outputStack.set(net.minecraft.core.component.DataComponents.DYED_COLOR, inputRune.get(net.minecraft.core.component.DataComponents.DYED_COLOR));
        }
    }

    @SubscribeEvent
    public static void onWorldTick(LevelTickEvent.Post event) {
        {
            Opt.of(WorldMagicProvider.get(event.getLevel())).ifPresent(m -> m.getWellspringRegistry().resetDiminishing());
            int chunkRadius = 5;
            float decayRate = 0.01F;
            HashSet<Long> tickedChunks = new HashSet<>();

            for (Player player : event.getLevel().players()) {
                ChunkPos chunkPos = player.chunkPosition();

                for (int i = -chunkRadius; i <= chunkRadius; i++) {
                    for (int j = -chunkRadius; j <= chunkRadius; j++) {
                        if (event.getLevel().hasChunk(chunkPos.x + i, chunkPos.z + j)) {
                            long currentChunkCoord = new ChunkPos(chunkPos.x + i, chunkPos.z + j).toLong();
                            if (!tickedChunks.contains(currentChunkCoord)) {
                                tickedChunks.add(currentChunkCoord);
                                LevelChunk chunkData = event.getLevel().getChunk(chunkPos.x + i, chunkPos.z + j);
                                IChunkMagic chunkMagic = Opt.of(ChunkMagicProvider.get(chunkData)).orElse(null);
                                if (chunkMagic != null && chunkMagic.getResidualMagic() > 0.0F) {
                                    chunkMagic.removeResidualMagic(decayRate);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static float getDistanceToGround(Player player) {
        float distance = 0.0F;

        for (BlockPos pos = player.blockPosition();
            pos.getY() > player.level().getMinBuildHeight() && !player.level().getBlockState(pos).entityCanStandOnFace(player.level(), pos, player, Direction.UP);
            pos = pos.below()
        ) {
            distance++;
        }

        return distance;
    }

    private static boolean isPlayerInDaylight(Player player) {
        if (player.level().isDay() && !player.level().isClientSide()) {
            float f = player.getLightLevelDependentMagicValue();
            BlockPos blockpos = player.getVehicle() instanceof Boat
                ? BlockPos.containing(player.getX(), Math.round(player.getY()), player.getZ()).above()
                : BlockPos.containing(player.getX(), Math.round(player.getY()), player.getZ());
            if (f > 0.5F && player.level().random.nextFloat() * 30.0F < (f - 0.4F) * 2.0F && player.level().canSeeSky(blockpos)) {
                return true;
            }
        }

        return false;
    }

    private static BlockPos getExplosionExtent(Explosion explosion, Direction dir) {
        BlockPos pos = BlockPos.containing(explosion.center());
        Vec3i offset = dir.getNormal().multiply((int)Math.ceil(explosion.radius()));
        return pos.offset(offset);
    }

    @SubscribeEvent
    public static void onServerStartedSyncRecipes(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        com.mna.recipes.AMRecipeBase.syncFromRecipeManager(event.getServer().getRecipeManager());
    }

    @SubscribeEvent
    public static void onDatapackSyncRecipes(net.neoforged.neoforge.event.OnDatapackSyncEvent event) {
        com.mna.recipes.AMRecipeBase.syncFromRecipeManager(event.getPlayerList().getServer().getRecipeManager());
    }
}
