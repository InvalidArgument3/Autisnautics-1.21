package com.mna.events;

import com.mna.ManaAndArtifice;
import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.capabilities.resource.CastingResourceIDs;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.entities.DamageHelper;
import com.mna.api.entities.IFactionEnemy;
import com.mna.api.entities.construct.ConstructMaterial;
import com.mna.api.events.BonefeatherCharmUsedEvent;
import com.mna.api.events.CoalfeatherCharmUsedEvent;
import com.mna.api.events.ReedfeatherCharmUsedEvent;
import com.mna.api.items.ChargeableItem;
import com.mna.api.sound.SFX;
import com.mna.blocks.tileentities.pylon.RechargePylonTile;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.config.GeneralConfig;
import com.mna.effects.EffectInit;
import com.mna.entities.boss.WitherLich;
import com.mna.entities.constructs.animated.Construct;
import com.mna.entities.summon.BloodGolem;
import com.mna.entities.utility.DisplayDamage;
import com.mna.factions.Factions;
import com.mna.interop.CuriosInterop;
import com.mna.items.ItemInit;
import com.mna.items.armor.CouncilArmorItem;
import com.mna.items.armor.FeyArmorItem;
import com.mna.items.artifice.charms.ContingencyCharm;
import com.mna.items.relic.CrystallizedWind;
import com.mna.items.sorcery.CrystalPhylactery;
import com.mna.items.sorcery.ItemSpell;
import com.mna.items.sorcery.PhylacteryStaff;
import com.mna.spells.components.ComponentShacklesOfPain;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.BlockUtils;
import com.mna.tools.EntityUtil;
import com.mna.tools.InventoryUtilities;
import com.mna.tools.ProjectileHelper;
import com.mna.tools.SummonUtils;
import com.mna.tools.TeleportHelper;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.SlotTypePreset;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;
import com.mna.port.ItemHelper;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class DamageEventHandler {
    @SubscribeEvent(receiveCanceled = true)
    public static void onLivingFallAlways(LivingFallEvent event) {
        event.getEntity().getPersistentData().remove("mna:flung");
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity living = event.getEntity();
        if (!living.hasEffect(Effects.holder(EffectInit.MIST_FORM.get())) && !CrystallizedWind.FindOn(event.getEntity())) {
            if (living.hasEffect(Effects.holder(EffectInit.PILGRIM.get())) || living.hasEffect(Effects.holder(EffectInit.ENLARGE.get())) || living.hasEffect(Effects.holder(EffectInit.REDUCE.get()))) {
                event.setDistance(event.getDistance() - 2.0F);
            }

            if (living instanceof Player player) {
                if (player.getVehicle() instanceof Construct ridingConstruct) {
                    event.setCanceled(true);
                    return;
                }

                if (ItemInit.DEMON_ARMOR_BOOTS.get().handlePlayerMeteorJumpImpact(player, event.getDistance())) {
                    event.setCanceled(true);
                    return;
                }

                if (player.getEffect(Effects.holder(EffectInit.GRAVITY_WELL.get())) != null) {
                    event.setDistance(event.getDistance() * 2.0F);
                }

                if (player.getInventory().getItem(EquipmentSlot.CHEST.getIndex()).getItem() == ItemInit.SPECTRAL_ELYTRA.get()) {
                    event.setDistance(event.getDistance() - 5.0F);
                }

                if (!event.isCanceled()) {
                    checkAndConsumeBonefeather(event, player);
                }
            }
        } else {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        LivingEntity living = event.getEntity();
        if (living != null && source != null) {
            if (!source.is(DamageTypes.IN_WALL)
                || !living.hasEffect(Effects.holder(EffectInit.MIST_FORM.get()))
                    && !living.hasEffect(Effects.holder(EffectInit.ELDRIN_FLIGHT.get()))
                    && (!living.hasEffect(Effects.holder(EffectInit.POSSESSION.get())) || living.getEffect(Effects.holder(EffectInit.POSSESSION.get())).getAmplifier() != 2)) {
                if (living instanceof Player) {
                    if (checkAndConsumeReedfeather(event, (Player)living)) {
                        return;
                    }

                    if (checkAndConsumeCoalfeather(event, (Player)living)) {
                        return;
                    }
                }

                if (living.hasEffect(Effects.holder(EffectInit.FORTIFICATION.get()))
                    && !source.is(DamageTypeTags.IS_FALL)
                    && !source.is(DamageTypes.IN_WALL)
                    && !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                    && !source.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
                    event.setCanceled(true);
                    living.hurt(
                        DamageHelper.createSourcedType(DamageTypes.FELL_OUT_OF_WORLD, living.level().registryAccess(), source.getEntity()),
                        (float)GeneralConfigValues.FossilizeDamage
                    );
                } else {
                    if (source.getDirectEntity() instanceof Projectile) {
                        boolean shouldReflect = false;
                        boolean shouldReflectAtShooter = false;
                        Entity sourceEntity = source.getEntity();
                        if (living.hasEffect(Effects.holder(EffectInit.WIND_WALL.get())) && (sourceEntity == null || sourceEntity.canChangeDimensions(sourceEntity.level(), sourceEntity.level()))) {
                            shouldReflect = true;
                            MobEffectInstance windWall = living.getEffect(Effects.holder(EffectInit.WIND_WALL.get()));
                            if (windWall != null) {
                                shouldReflectAtShooter = windWall.getAmplifier() > 0;
                            }
                        } else if (event.getEntity() instanceof Player) {
                            Player player = (Player)event.getEntity();
                            if (ItemInit.COUNCIL_ARMOR__CHEST.get().isSetEquipped(living)) {
                                shouldReflect = CouncilArmorItem.consumeReflectCharget(player);
                                shouldReflectAtShooter = true;
                            } else if (ItemInit.FEY_ARMOR_CHEST.get().isSetEquipped(living)) {
                                shouldReflect = FeyArmorItem.randomReflectChance();
                                shouldReflectAtShooter = true;
                            }
                        }

                        if (shouldReflect) {
                            event.setCanceled(true);
                            ProjectileHelper.ReflectProjectile(living, (Projectile)source.getDirectEntity(), shouldReflectAtShooter, 10.0F);
                            return;
                        }
                    }

                    if (!source.is(DamageTypeTags.IS_PROJECTILE)
                        && source.getEntity() != null
                        && source.getEntity() instanceof LivingEntity
                        && source.getEntity().distanceToSqr(event.getEntity()) < GeneralConfigValues.MeleeDistance
                        && ItemInit.FEY_ARMOR_CHEST.get().isSetEquipped(living)
                        && FeyArmorItem.randomTeleportChance()
                        && TeleportHelper.randomTeleport((LivingEntity)source.getEntity(), 16.0F, 10)) {
                        event.setCanceled(true);
                    } else {
                        if (source.is(DamageTypeTags.IS_FIRE)) {
                            if (ItemInit.DEMON_ARMOR_CHEST.get().isSetEquipped(living)) {
                                event.setCanceled(true);
                                return;
                            }

                            if (ItemInit.EMBERGLOW_BRACELET.get().isEquippedAndHasMana(living, 1.0F, true)) {
                                event.setCanceled(true);
                                return;
                            }
                        }

                        if (source.is(DamageTypeTags.IS_EXPLOSION) && ItemInit.DEMON_ARMOR_CHEST.get().isSetEquipped(living)) {
                            event.setCanceled(true);
                        }
                    }
                }
            } else {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        Entity source = event.getSource().getEntity();
        LivingEntity hurtEntity = event.getEntity();
        if ((event.getSource().is(DamageTypeTags.IS_FALL) || event.getSource().is(DamageTypes.FLY_INTO_WALL))
            && CrystallizedWind.FindOn(hurtEntity)) {
            event.setCanceled(true);
        } else {
            if (source != null && source instanceof LivingEntity sourceLiving) {
                if (event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)) {
                    if (hurtEntity.hasEffect(Effects.holder(EffectInit.AMPLIFY_MAGIC.get()))) {
                        int amplifier = hurtEntity.getEffect(Effects.holder(EffectInit.AMPLIFY_MAGIC.get())).getAmplifier() + 1;
                        event.setAmount(event.getAmount() * (1.0F + amplifier * 0.1F));
                    }

                    if (hurtEntity.hasEffect(Effects.holder(EffectInit.DAMPEN_MAGIC.get()))) {
                        int amplifier = hurtEntity.getEffect(Effects.holder(EffectInit.DAMPEN_MAGIC.get())).getAmplifier() + 1;
                        event.setAmount(event.getAmount() * (1.0F - amplifier * 0.1F));
                    }
                }

                if (hurtEntity.hasEffect(Effects.holder(EffectInit.FRAILTY.get()))) {
                    int amplifier = hurtEntity.getEffect(Effects.holder(EffectInit.FRAILTY.get())).getAmplifier() + 1;
                    event.setAmount(event.getAmount() * (1.0F + amplifier * 0.2F));
                }

                double dist = hurtEntity.distanceToSqr(sourceLiving);
                boolean retaliate = dist <= 25.0;
                if (retaliate && hurtEntity.getUseItem().getItem() == ItemInit.BOUND_SHIELD.get() && canEntityBlock(event.getSource(), hurtEntity)) {
                    SpellRecipe recipe = ItemInit.BOUND_SHIELD.get().getRecipe(hurtEntity.getUseItem());
                    if (hurtEntity instanceof Player player) {
                        if (!player.getCooldowns().isOnCooldown(ItemInit.BOUND_SHIELD.get())) {
                            ItemInit.BOUND_SHIELD.get().affectTarget(recipe, hurtEntity, sourceLiving, hurtEntity.getUsedItemHand());
                            player.getCooldowns().addCooldown(ItemInit.BOUND_SHIELD.get(), recipe.getCooldown(player));
                        }
                    } else {
                        ItemInit.BOUND_SHIELD.get().affectTarget(recipe, hurtEntity, sourceLiving, hurtEntity.getUsedItemHand());
                    }
                }
            }

            boolean reduce = !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !event.getSource().is(DamageTypeTags.IS_FALL)
                && !event.getSource().is(DamageTypes.IN_WALL)
                && !event.getSource().is(DamageTypes.STARVE)
                && !event.getSource().is(DamageTypeTags.IS_DROWNING)
                && !event.getSource().is(DamageTypes.CRAMMING)
                && !event.getSource().is(DamageTypeTags.BYPASSES_RESISTANCE);
            MobEffectInstance mana_shield = hurtEntity.getEffect(Effects.holder(EffectInit.MANA_SHIELD.get()));
            if (mana_shield != null && reduce && event.getSource().getEntity() != null) {
                Player mana_shield_source = resolveManaShieldSource(hurtEntity);
                if (mana_shield_source != null) {
                    float reduction = mana_shield.getAmplifier() + 1;
                    float reductionCost = EffectInit.MANA_SHIELD.get().getReductionCost(mana_shield.getAmplifier() + 1);
                    Opt.of(PlayerMagicProvider.get(mana_shield_source)).ifPresent(m -> {
                        float amountReduced = reduction;
                        if (m.getCastingResource().getAmount() <= amountReduced * reductionCost) {
                            amountReduced = m.getCastingResource().getAmount() / reductionCost;
                        }

                        m.getCastingResource().consume(mana_shield_source, amountReduced * reductionCost);
                        m.forceSync(1);
                        if (m.getCastingResource().getAmount() <= 0.0F) {
                            hurtEntity.removeEffect(Effects.holder(EffectInit.MANA_SHIELD.get()));
                        }

                        event.setAmount(event.getAmount() - amountReduced);
                    });
                } else {
                    hurtEntity.removeEffect(Effects.holder(EffectInit.MANA_SHIELD.get()));
                }

                if (event.getAmount() == 0.0F) {
                    event.setCanceled(true);
                    return;
                }
            }

            if (source instanceof Player sourcePlayer
                && !event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)
                && !event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                && !event.getSource().is(DamageTypeTags.IS_FIRE)
                && !event.getSource().is(DamageTypeTags.IS_EXPLOSION)
                && !event.getSource().is(DamageTypeTags.IS_FALL)
                && source.distanceTo(hurtEntity) <= GeneralConfigValues.MeleeDistance) {
                ItemStack mainHand = sourcePlayer.getMainHandItem();
                ItemStack offHand = sourcePlayer.getOffhandItem();
                boolean mainHandIsSword = mainHand.getItem() instanceof SwordItem
                    || mainHand.getItem() == ItemInit.ASTRO_BLADE.get()
                    || mainHand.getItem() == ItemInit.BONE_SCYTHE.get();
                boolean offhandIsSword = offHand.getItem() instanceof SwordItem
                    || offHand.getItem() == ItemInit.ASTRO_BLADE.get()
                    || offHand.getItem() == ItemInit.BONE_SCYTHE.get();
                if ((mainHandIsSword && offHand.getItem() instanceof ItemSpell || offhandIsSword && mainHand.getItem() instanceof ItemSpell)
                    && CuriosInterop.IsItemInCurioSlot(ItemInit.BATTLEMAGE_AMULET.get(), sourcePlayer, SlotTypePreset.NECKLACE)) {
                    IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(sourcePlayer)).orElse(null);
                    if (magic != null) {
                        float pct = 1.0F - magic.getCastingResource().getAmount() / magic.getCastingResource().getMaxAmount();
                        event.setAmount(event.getAmount() + 5.0F * pct);
                    }
                }
            }

            if (event.getAmount() > 0.0F) {
                if (hurtEntity instanceof Player player && !CrystallizedWind.FindOn(player)) {
                    MobEffectInstance lev = hurtEntity.getEffect(Effects.holder(EffectInit.LEVITATION.get()));
                    if (lev != null) {
                        Player target = (Player)event.getEntity();
                        boolean wasFlying = target.getAbilities().flying;
                        int amplifier = lev.getAmplifier();
                        int duration = lev.isInfiniteDuration() ? 1200 : lev.getDuration();
                        target.removeEffect(Effects.holder(EffectInit.LEVITATION.get()));
                        duration /= 2;
                        if (duration > 100) {
                            target.addEffect(new MobEffectInstance(Effects.holder(EffectInit.LEVITATION.get()), duration, amplifier));
                            ManaAndArtifice.instance.proxy.setFlightEnabled(target, true);
                            target.getAbilities().flying = wasFlying;
                        }
                    }
                }

                if (hurtEntity.hasEffect(Effects.holder(EffectInit.BIND_WOUNDS.get()))) {
                    hurtEntity.removeEffect(Effects.holder(EffectInit.BIND_WOUNDS.get()));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        MobEffectInstance fire_shield = event.getEntity().getEffect(Effects.holder(EffectInit.FIRE_SHIELD.get()));
        MobEffectInstance briar_shield = event.getEntity().getEffect(Effects.holder(EffectInit.BRIARTHORN_BARRIER.get()));
        MobEffectInstance life_tap = event.getEntity().getEffect(Effects.holder(EffectInit.LIFE_TAP.get()));
        boolean reduce = !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && !event.getSource().is(DamageTypeTags.IS_FALL)
            && !event.getSource().is(DamageTypes.IN_WALL)
            && !event.getSource().is(DamageTypes.STARVE)
            && !event.getSource().is(DamageTypeTags.IS_DROWNING)
            && !event.getSource().is(DamageTypes.CRAMMING)
            && !event.getSource().is(DamageTypeTags.BYPASSES_RESISTANCE);
        if (event.getSource().is(DamageTypes.WITHER) && ItemInit.WITHERGUARD_AMULET.get().isEquippedAndHasMana(event.getEntity(), 1.0F, true)) {
            event.setNewDamage(0.0F);
        } else {
            if (event.getSource().getEntity() instanceof Player player) {
                if (player.getPersistentData().getBoolean("hellfiretrident")) {
                    if (player.autoSpinAttackTicks > 0 && event.getSource().getMsgId() == "player") {
                        event.setNewDamage(event.getNewDamage() * 2.0F);
                    }

                    player.getPersistentData().putBoolean("hellfiretrident", false);
                }

                EntityUtil.suppressInvisibilityEffects(player);
            }

            if (reduce
                && event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)
                && ItemInit.WARDING_AMULET.get().isEquippedAndHasMana(event.getEntity(), 1.0F, true)) {
                event.setNewDamage(event.getNewDamage() - event.getNewDamage() * 0.2F);
            }

            if (event.getSource().is(DamageTypeTags.IS_FIRE) && fire_shield != null && reduce) {
                float reduction = event.getNewDamage() * 0.1F * (fire_shield.getAmplifier() + 1);
                event.setNewDamage(event.getNewDamage() - reduction);
            }

            Entity source = event.getSource().getEntity();
            if (source != null && source instanceof LivingEntity sourceLiving && source != event.getEntity()) {
                LivingEntity living = event.getEntity();
                double dist = living.distanceToSqr(sourceLiving);
                boolean retaliate = dist <= 25.0;
                if (retaliate && event.getEntity().getUseItem().getItem() == ItemInit.BOUND_SHIELD.get() && canEntityBlock(event.getSource(), living)) {
                    SpellRecipe recipe = ItemInit.BOUND_SHIELD.get().getRecipe(living.getUseItem());
                    if (living instanceof Player player) {
                        if (!player.getCooldowns().isOnCooldown(ItemInit.BOUND_SHIELD.get())) {
                            ItemInit.BOUND_SHIELD.get().affectTarget(recipe, living, sourceLiving, living.getUsedItemHand());
                            player.getCooldowns().addCooldown(ItemInit.BOUND_SHIELD.get(), recipe.getCooldown(player));
                        }
                    } else {
                        ItemInit.BOUND_SHIELD.get().affectTarget(recipe, living, sourceLiving, living.getUsedItemHand());
                    }
                }

                if (briar_shield != null) {
                    if (event.getSource().getMsgId().equals("thorns")
                        || event.getSource().getMsgId().equals("poison")
                        || event.getSource().getMsgId().equals("sting")
                        || event.getSource().getMsgId().equals("cactus")
                        || event.getSource().getMsgId().equals("sweetBerryBush")) {
                        float reduction = event.getNewDamage() * 0.1F * (briar_shield.getAmplifier() + 1);
                        event.setNewDamage(event.getNewDamage() - reduction);
                    }

                    if (retaliate) {
                        float damage = (briar_shield.getAmplifier() + 1) * 2;
                        sourceLiving.hurt(
                            DamageHelper.forType(DamageHelper.BRIARS, sourceLiving.level().registryAccess()), damage * GeneralConfig.getDamageMultiplier()
                        );
                    }
                }

                if (fire_shield != null && retaliate) {
                    float damage = (fire_shield.getAmplifier() + 1) * 2;
                    sourceLiving.hurt(sourceLiving.damageSources().inFire(), damage * GeneralConfig.getDamageMultiplier());
                }

                if (life_tap != null) {
                    float pct = 0.05F;
                    if (sourceLiving.getPersistentData().contains("life_tap_pct")) {
                        pct = sourceLiving.getPersistentData().getFloat("life_tap_pct");
                    }

                    float healing = event.getNewDamage() * pct * (life_tap.getAmplifier() + 1);
                    sourceLiving.heal(healing);
                }

                if (source instanceof Player sourcePlayer) {
                    ItemStack mhStack = sourcePlayer.getMainHandItem();
                    ItemStack ohStack = sourcePlayer.getOffhandItem();
                    if (!event.getSource().is(DamageTypeTags.IS_PROJECTILE)) {
                        Curios.findFirstCurio(sourcePlayer, ItemInit.EMBERGLOW_BRACELET.get()).ifPresent(t -> {
                            if (living.distanceToSqr(source) < 4.0) {
                                living.igniteForSeconds(4);
                            }

                            ItemHelper.hurtAndBreak(t.stack(), 1, living, damager -> Curios.onBrokenCurio(t.slotContext()));
                        });
                    }

                    if (sourcePlayer.isShiftKeyDown() && sourcePlayer.getMainHandItem().isEmpty()) {
                        Curios.findFirstCurio(sourcePlayer, ItemInit.TRICKERY_BRACELET.get()).ifPresent(t -> {
                            living.knockback(5.0, sourcePlayer.getX() - living.getX(), sourcePlayer.getZ() - living.getZ());
                            ItemHelper.hurtAndBreak(t.stack(), 1, living, damager -> Curios.onBrokenCurio(t.slotContext()));
                        });
                    }

                    Opt.of(PlayerProgressionProvider.get(sourcePlayer))
                        .ifPresent(
                            p -> {
                                if (p.getAlliedFaction() == Factions.UNDEAD) {
                                    if (sourcePlayer.getPersistentData().getBoolean("bone_armor_set_bonus")) {
                                        float souls = EntityUtil.getSoulsRestored(sourcePlayer, living);
                                        if (souls > 0.0F) {
                                            Opt.of(PlayerMagicProvider.get(sourcePlayer)).ifPresent(m -> {
                                                m.getCastingResource().restore(souls * 0.1F);
                                                m.getCastingResource().setNeedsSync();
                                            });
                                        }
                                    }

                                    if (Curios.findFirstCurio(sourcePlayer, ItemInit.COWL_OF_CONSUMPTION.get()) != null
                                        && event.getNewDamage() >= 10.0F) {
                                        sourcePlayer.getFoodData().eat(1, 0.1F);
                                    }
                                }

                                if (p.getAlliedFaction() == Factions.FEY) {
                                    int mhThorns = mhStack.getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.THORNS));
                                    int ohThorns = ohStack.getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.THORNS));
                                    int appliedThorns = Math.max(mhThorns, ohThorns);
                                    if (appliedThorns > 0) {
                                        living.addEffect(new MobEffectInstance(Effects.holder(EffectInit.WRITHING_BRAMBLES.get()), 100, appliedThorns));
                                    }
                                }
                            }
                        );
                    if (living instanceof Mob) {
                        int mhLure = mhStack.getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.LURE));
                        int ohLure = ohStack.getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.LURE));
                        int appliedLure = Math.max(mhLure, ohLure);
                        if (Math.random() < 0.15 * appliedLure) {
                            ((Mob)living).setTarget(sourcePlayer);
                        }
                    }
                }
            }

            if (event.getNewDamage() <= 0.0F) {
                event.setNewDamage(0.0F);
            } else if (event.getEntity().getPersistentData().getBoolean("bone_armor_set_bonus")
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && event.getEntity().getHealth() > 1.0F
                && event.getNewDamage() > event.getEntity().getHealth()) {
                event.getEntity().addEffect(new MobEffectInstance(Effects.holder(EffectInit.MIST_FORM.get()), 200, 0, true, true));
                event.getEntity().setHealth(1.0F);
                event.setNewDamage(0.0F);
            }

            if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0.0F) {
                if (player.getHealth() <= player.getMaxHealth() * 0.25F) {
                    ContingencyCharm.CheckAndConsumeCharmCharge(player, ContingencyCharm.ContingencyEvent.LOW_HEALTH);
                } else if (!event.getSource().is(DamageTypes.IN_WALL) && !event.getSource().is(DamageTypeTags.IS_DROWNING)) {
                    ContingencyCharm.CheckAndConsumeCharmCharge(player, ContingencyCharm.ContingencyEvent.DAMAGE);
                } else {
                    ContingencyCharm.CheckAndConsumeCharmCharge(player, ContingencyCharm.ContingencyEvent.SUFFOCATION);
                }

                LivingEntity shackledTo = ComponentShacklesOfPain.getShackleTarget(player);
                if (shackledTo != null && shackledTo != player) {
                    MobEffectInstance effect = shackledTo.getEffect(Effects.holder(EffectInit.SHACKLES_OF_PAIN.get()));
                    if (effect != null) {
                        int amplifier = effect.getAmplifier() + 1;
                        shackledTo.hurt(shackledTo.damageSources().magic(), event.getNewDamage() * amplifier);
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        Entity causeOfDeath = event.getSource().getEntity();
        if (event.getEntity() instanceof Player) {
            Player player = (Player)event.getEntity();
            com.mna.port.capabilities.Opt<SlotResult> curio = Curios.findFirstCurio(player, ItemInit.CRIT_IMMUNITY_AMULET.get());
            if (curio.isPresent()
                && !player.getCooldowns().isOnCooldown(ItemInit.CRIT_IMMUNITY_AMULET.get())
                && ItemInit.CRIT_IMMUNITY_AMULET.get().consumeMana(curio.get().stack(), 250.0F, player)) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SFX.Spell.Buff.ARCANE, SoundSource.PLAYERS, 1.0F, 1.0F);
                player.getCooldowns().addCooldown(ItemInit.CRIT_IMMUNITY_AMULET.get(), 12000);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
                if (player.getHealth() < 1.0F) {
                    player.setHealth(1.0F);
                }

                event.setCanceled(true);
                return;
            }

            if (player.getEffect(Effects.holder(EffectInit.CHRONO_ANCHOR.get())) != null) {
                Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
                    if (m.getChronoAnchorData().canRevert(player)) {
                        event.setCanceled(true);
                        player.removeEffect(Effects.holder(EffectInit.CHRONO_ANCHOR.get()));
                    }
                });
            } else {
                SummonUtils.getSummons(player).forEach(s -> s.discard());
            }

            if (player.hasEffect(Effects.holder(EffectInit.LIFT.get()))) {
                player.removeEffect(Effects.holder(EffectInit.LIFT.get()));
            }

            if (player.hasEffect(Effects.holder(EffectInit.MIND_VISION.get()))) {
                player.removeEffect(Effects.holder(EffectInit.MIND_VISION.get()));
            }

            if (player.hasEffect(Effects.holder(EffectInit.POSSESSION.get()))) {
                player.removeEffect(Effects.holder(EffectInit.POSSESSION.get()));
            }

            if (player instanceof ServerPlayer) {
                ContingencyCharm.CheckAndConsumeCharmCharge((ServerPlayer)player, ContingencyCharm.ContingencyEvent.DEATH);
            }

            CompoundTag deathData = new CompoundTag();
            deathData.putLong("position", player.blockPosition().above().asLong());
            deathData.putString("dimension", player.level().dimension().location().toString());
            player.getPersistentData().put("mna_last_death_data", deathData);
        } else if (event.getEntity() instanceof Mob mob) {
            boolean isSummon = SummonUtils.isSummon(mob);
            if (isSummon && !(mob instanceof BloodGolem)) {
                event.setCanceled(true);
                event.getEntity().setHealth(1.0F);
                event.getEntity().discard();
                return;
            }

            if (causeOfDeath != null && causeOfDeath instanceof Player playerCause) {
                if (!isSummon && !(event.getEntity() instanceof Construct)) {
                    ItemStack mainHand = playerCause.getMainHandItem();
                    ItemStack offHand = playerCause.getOffhandItem();
                    boolean added = false;
                    EntityType<? extends Mob> type = (EntityType<? extends Mob>) event.getEntity().getType();
                    int amount = playerCause.isCreative() ? 100 : 1;
                    Level level = causeOfDeath.level();
                    IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(playerCause)).orElse(null);
                    if (progression != null && progression.getAlliedFaction() == Factions.UNDEAD) {
                        amount *= 5;
                    }

                    if (mainHand.getItem() == ItemInit.STAFF_PHYLACTERY.get()) {
                        added = PhylacteryStaff.addToPhylactery(mainHand, type, amount, level);
                    }

                    if (!added && offHand.getItem() == ItemInit.STAFF_PHYLACTERY.get()) {
                        added = PhylacteryStaff.addToPhylactery(offHand, type, amount, level);
                    }

                    if (!added) {
                        ItemStack backPhylactery = ItemStack.EMPTY;

                        for (SlotResult sr : Curios.findCurios(
                                (Player)causeOfDeath,
                                is -> is.getItem() == ItemInit.STAFF_PHYLACTERY.get() || is.getItem() == ItemInit.CRYSTAL_PHYLACTERY.get()
                            )) {
                            if (!sr.stack().isEmpty()) {
                                backPhylactery = sr.stack();
                                break;
                            }
                        }

                        if (!backPhylactery.isEmpty()) {
                            added = PhylacteryStaff.addToPhylactery(backPhylactery, type, amount, level);
                        }

                        if (!added) {
                            CrystalPhylactery.addToPhylactery(playerCause.getInventory(), type, amount, level, true);
                        }
                    }
                }

                if (GeneralConfigValues.FactionMobKillIre && event.getEntity() instanceof IFactionEnemy) {
                    Opt.of(PlayerProgressionProvider.get(playerCause))
                        .ifPresent(p -> p.incrementFactionAggro(((IFactionEnemy)event.getEntity()).getFaction(), 0.025F, 0.05F));
                }

                SummonUtils.getSummons(event.getEntity()).forEach(s -> s.discard());
                if (SummonUtils.isSummon(event.getEntity())) {
                    LivingEntity summoner = SummonUtils.getSummoner(event.getEntity());
                    if (summoner != null && summoner instanceof WitherLich) {
                        ((WitherLich)summoner).decrementSummons();
                    }
                }
            }
        }

        Player soulRecipient = causeOfDeath instanceof Player playerCause ? playerCause : null;
        float soulsMultiplier = 1.0F;
        if (causeOfDeath instanceof LivingEntity livingCause) {
            if (SummonUtils.isSummon(livingCause)) {
                soulRecipient = SummonUtils.getSummonerAsPlayer(livingCause);
            } else if (livingCause instanceof Construct construct) {
                soulRecipient = construct.getOwner();
                soulsMultiplier = construct.getConstructData().getPartsForMaterial(ConstructMaterial.BONE).size() * 0.2F;
            }
        }

        if (soulRecipient != null && soulsMultiplier > 0.0F) {
            float soulsRestored = EntityUtil.getSoulsRestored(soulRecipient, event.getEntity()) * soulsMultiplier;
            Opt.of(PlayerMagicProvider.get(soulRecipient)).ifPresent(m -> {
                if (m.getCastingResource().getRegistryName().equals(CastingResourceIDs.SOULS)) {
                    m.getCastingResource().restore(soulsRestored);
                    m.getCastingResource().setNeedsSync();
                }
            });
            if (event.getEntity().hasEffect(Effects.holder(EffectInit.SOUL_TRAP.get()))) {
                int restored = Math.max((int)Math.ceil(soulsRestored / 500.0F), 50);
                soulRecipient.getInventory().armor.forEach(is -> RechargePylonTile.rechargeItem(is, restored));
                soulRecipient.getInventory().items.forEach(is -> RechargePylonTile.rechargeItem(is, restored));
                soulRecipient.getInventory().offhand.forEach(is -> RechargePylonTile.rechargeItem(is, restored));
                CuriosApi.getCuriosInventory(soulRecipient)
                    .ifPresent(
                        handler -> handler.findCurios(is -> is.getItem() instanceof ChargeableItem)
                            .forEach(slotResult -> RechargePylonTile.rechargeItem(slotResult.stack(), restored))
                    );
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerAttackTarget(AttackEntityEvent event) {
        if (event.getEntity().hasEffect(Effects.holder(EffectInit.MIST_FORM.get()))) {
            event.setCanceled(true);
        } else {
            EntityUtil.suppressInvisibilityEffects(event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage_Insight(LivingDamageEvent.Pre event) {
        float insightRange = 16.0F;
        if (!event.getEntity().level().isClientSide()) {
            boolean shouldSpawn = event.getEntity()
                    .level()
                    .getNearbyPlayers(
                        TargetingConditions.forNonCombat().ignoreLineOfSight().ignoreInvisibilityTesting().range(insightRange).selector(le -> le.hasEffect(Effects.holder(EffectInit.INSIGHT.get()))),
                        event.getEntity(),
                        event.getEntity().getBoundingBox().inflate(insightRange)
                    )
                    .stream()
                    .map(p -> (ServerPlayer)p)
                    .toList()
                    .size()
                > 0;
            if (shouldSpawn) {
                Vec3 pos = event.getEntity().getEyePosition().add(new Vec3(-0.5 + Math.random(), 0.0, -0.5 + Math.random()));
                float amount = Math.max(event.getNewDamage(), 0.0F);
                DisplayDamage edd = new DisplayDamage(event.getEntity().level(), event.getSource(), amount);
                edd.setPos(pos);
                event.getEntity().level().addFreshEntity(edd);
            }
        }
    }

    public static void onCriticalHit(CriticalHitEvent event) {
        if (event.getTarget() instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)event.getTarget();
            com.mna.port.capabilities.Opt<SlotResult> curio = Curios.findFirstCurio(living, ItemInit.CRIT_IMMUNITY_AMULET.get());
            if (curio.isPresent()) {
                event.setCriticalHit(false);
            }
        }
    }

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getEntity() instanceof Construct) {
            ((Construct)event.getEntity()).onShieldBlock();
        }
    }

    @SubscribeEvent
    public static void onLivingHealed(LivingHealEvent event) {
        if (event.getEntity().hasEffect(Effects.holder(EffectInit.CURSE_OF_AGONY.get())) && event.getAmount() > 1.0F) {
            event.getEntity().removeEffect(Effects.holder(EffectInit.CURSE_OF_AGONY.get()));
        }
    }

    private static boolean canEntityBlock(DamageSource damageSource, LivingEntity living) {
        Entity entity = damageSource.getDirectEntity();
        boolean flag = false;
        if (entity instanceof AbstractArrow abstractarrowentity && abstractarrowentity.getPierceLevel() > 0) {
            flag = true;
        }

        if (!damageSource.is(DamageTypeTags.BYPASSES_ARMOR) && living.isBlocking() && !flag) {
            Vec3 vector3d2 = damageSource.getSourcePosition();
            if (vector3d2 != null) {
                Vec3 vector3d = living.getViewVector(1.0F);
                Vec3 vector3d1 = vector3d2.vectorTo(living.position()).normalize();
                vector3d1 = new Vec3(vector3d1.x, 0.0, vector3d1.z);
                if (vector3d1.dot(vector3d) < 0.0) {
                    return true;
                }
            }
        }

        return false;
    }

    private static int calculateFallDamage(LivingEntity entity, float distance, float damageMult) {
        MobEffectInstance effectinstance = entity.getEffect(MobEffects.JUMP);
        float f = effectinstance == null ? 0.0F : effectinstance.getAmplifier() + 1;
        return Mth.ceil((distance - 3.0F - f) * damageMult);
    }

    private static void checkAndConsumeBonefeather(LivingFallEvent event, Player player) {
        if (!player.isCreative() && !player.isSpectator()) {
            int damage = calculateFallDamage(player, event.getDistance(), event.getDamageMultiplier());
            if (damage > player.getHealth()) {
                ItemStack charmStack = new ItemStack(ItemInit.FALL_CHARM.get());
                boolean consumed_fall_charm = false;
                if (CuriosInterop.IsItemInCurioSlot(ItemInit.FALL_CHARM.get(), player, SlotTypePreset.CHARM)) {
                    consumed_fall_charm = true;
                    CuriosInterop.DamageCurioInSlot(ItemInit.FALL_CHARM.get(), player, SlotTypePreset.CHARM, 999);
                } else if (InventoryUtilities.removeItemFromInventory(charmStack, true, true, new InvWrapper(player.getInventory()))) {
                    consumed_fall_charm = true;
                }

                if (consumed_fall_charm) {
                    player.level()
                        .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
                    event.setCanceled(true);
                    BonefeatherCharmUsedEvent bfe = new BonefeatherCharmUsedEvent(player);
                    NeoForge.EVENT_BUS.post(bfe);
                    if (player instanceof ServerPlayer) {
                        CustomAdvancementTriggers.USE_CHARM.trigger((ServerPlayer)player, charmStack);
                        player.awardStat(Stats.ITEM_USED.get(ItemInit.FALL_CHARM.get()));
                        CustomAdvancementTriggers.SHAMAN.trigger((ServerPlayer)player);
                    }
                }
            }
        }
    }

    private static boolean checkAndConsumeReedfeather(LivingIncomingDamageEvent event, Player player) {
        if (!player.isCreative() && !player.isSpectator()) {
            if (event.getSource().is(DamageTypeTags.IS_DROWNING)) {
                ItemStack charmStack = new ItemStack(ItemInit.DROWN_CHARM.get());
                boolean consumed_charm = false;
                if (CuriosInterop.IsItemInCurioSlot(ItemInit.DROWN_CHARM.get(), player, SlotTypePreset.CHARM)) {
                    consumed_charm = true;
                    CuriosInterop.DamageCurioInSlot(ItemInit.DROWN_CHARM.get(), player, SlotTypePreset.CHARM, 999);
                } else if (InventoryUtilities.removeItemFromInventory(charmStack, true, true, new InvWrapper(player.getInventory()))) {
                    consumed_charm = true;
                }

                if (consumed_charm) {
                    player.level()
                        .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
                    event.setCanceled(true);
                    ReedfeatherCharmUsedEvent bfe = new ReedfeatherCharmUsedEvent(player);
                    NeoForge.EVENT_BUS.post(bfe);
                    if (player instanceof ServerPlayer) {
                        CustomAdvancementTriggers.USE_CHARM.trigger((ServerPlayer)player, charmStack);
                        player.awardStat(Stats.ITEM_USED.get(ItemInit.DROWN_CHARM.get()));
                        CustomAdvancementTriggers.SHAMAN.trigger((ServerPlayer)player);
                    }

                    player.setAirSupply(player.getMaxAirSupply());
                    if (!player.level().isClientSide()) {
                        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1, 40));
                    }

                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private static boolean checkAndConsumeCoalfeather(LivingIncomingDamageEvent event, Player player) {
        if (!player.isCreative() && !player.isSpectator()) {
            if (event.getSource().is(DamageTypeTags.IS_FIRE) || event.getSource().is(DamageTypes.LAVA)) {
                boolean consumed_charm = false;
                ItemStack charmStack = new ItemStack(ItemInit.BURN_CHARM.get());
                if (CuriosInterop.IsItemInCurioSlot(ItemInit.BURN_CHARM.get(), player, SlotTypePreset.CHARM)) {
                    consumed_charm = true;
                    CuriosInterop.DamageCurioInSlot(ItemInit.BURN_CHARM.get(), player, SlotTypePreset.CHARM, 999);
                } else if (InventoryUtilities.removeItemFromInventory(charmStack, true, true, new InvWrapper(player.getInventory()))) {
                    consumed_charm = true;
                }

                if (consumed_charm) {
                    player.level()
                        .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
                    event.setCanceled(true);
                    CoalfeatherCharmUsedEvent bfe = new CoalfeatherCharmUsedEvent(player);
                    NeoForge.EVENT_BUS.post(bfe);
                    if (player instanceof ServerPlayer) {
                        CustomAdvancementTriggers.USE_CHARM.trigger((ServerPlayer)player, charmStack);
                        player.awardStat(Stats.ITEM_USED.get(ItemInit.BURN_CHARM.get()));
                        CustomAdvancementTriggers.SHAMAN.trigger((ServerPlayer)player);
                    }

                    player.clearFire();
                    int radius = 3;
                    BlockUtils.IterateBlocksInCube(radius, player.blockPosition(), pos -> {
                        BlockState state = player.level().getBlockState(pos);
                        if (state.getBlock() instanceof BaseFireBlock) {
                            player.level().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        } else if (state.getFluidState().is(Fluids.LAVA)) {
                            player.level().setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), 3);
                        } else if (state.getFluidState().is(Fluids.FLOWING_LAVA)) {
                            player.level().setBlock(pos, Blocks.COBBLESTONE.defaultBlockState(), 3);
                        }
                    });
                    player.level()
                        .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.0F);
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    @Nullable
    private static Player resolveManaShieldSource(Entity target) {
        int id = target.getPersistentData().getInt("mana_shield_source_id");
        Entity res = target.level().getEntity(id);
        if (res != null && res instanceof Player) {
            float maxDist = target.getPersistentData().getFloat("mana_shield_range");
            if (res.distanceTo(target) <= maxDist) {
                return (Player)res;
            }
        }

        return null;
    }
}
