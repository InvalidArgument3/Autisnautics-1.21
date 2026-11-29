package com.mna.enchantments.framework;

import com.mna.effects.EffectInit;
import com.mna.enchantments.Beheading;
import com.mna.enchantments.Bouncing;
import com.mna.enchantments.Cloudstep;
import com.mna.enchantments.ExperienceToSouls;
import com.mna.enchantments.Fireproof;
import com.mna.enchantments.Gilded;
import com.mna.enchantments.ManaRepair;
import com.mna.enchantments.Returning;
import com.mna.enchantments.Soulbound;
import com.mna.enchantments.TransitoryStep;
import com.mna.enchantments.auras.Aura;
import com.mna.enchantments.staves.Bludgeoning;
import com.mna.enchantments.staves.DurationModifier;
import com.mna.enchantments.staves.RangeModifier;
import com.mna.enchantments.staves.SpeedModifier;
import com.mna.network.ClientMessageDispatcher;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import com.mna.port.EnchantmentHolder;
import com.mna.port.Effects;
import com.mna.port.Enchants;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class EnchantmentInit {
    public static final java.util.List<EnchantmentHolder<Aura>> AURAS = new java.util.ArrayList<>();
    private static <T> EnchantmentHolder<T> register(String name, java.util.function.Supplier<T> sup) {
        T val = sup.get();
        EnchantmentHolder<T> h = new EnchantmentHolder<>(name, val);
        if (val instanceof Aura) {
            AURAS.add((EnchantmentHolder<Aura>) h);
        }
        return h;
    }
    public static final EnchantmentHolder<Aura> HEALING = register(
        "aura-healing",
        () -> new Aura(Rarity.EPIC)
            .withEffect(MobEffects.REGENERATION)
            .withManaCost(10.0F)
            .withPredicate(p -> p.getHealth() <= p.getMaxHealth() * 0.75F && p.getEffect(MobEffects.REGENERATION) == null)
    );
    public static final EnchantmentHolder<Aura> RUNNING = register(
        "aura-running", () -> new Aura(Rarity.COMMON).withEffect(MobEffects.MOVEMENT_SPEED).withMagnitude(3).withManaCost(0.075F)
    );
    public static final EnchantmentHolder<Aura> PILGRIM = register(
        "aura-pilgrim", () -> new Aura(Rarity.EPIC).withEffect(EffectInit.PILGRIM).withMagnitude(0).withManaCost(0.0F)
    );
    public static final EnchantmentHolder<Aura> JUMPING = register(
        "aura-jumping", () -> new Aura(Rarity.COMMON).withEffect(MobEffects.JUMP).withMagnitude(5).withManaCost(0.075F)
    );
    public static final EnchantmentHolder<Aura> WATER_BREATHING = register(
        "aura-depths", () -> new Aura(Rarity.COMMON).withEffect(MobEffects.CONDUIT_POWER).withManaCost(0.075F).withPredicate(p -> p.isInWaterOrBubble())
    );
    public static final EnchantmentHolder<Aura> MINING_BOOST = register(
        "aura-mining", () -> new Aura(Rarity.UNCOMMON).withEffect(MobEffects.DIG_SPEED).withMagnitude(3).withManaCost(0.05F)
    );
    public static final EnchantmentHolder<Aura> BULWARK = register(
        "aura-bulwark", () -> new Aura(Rarity.UNCOMMON).withEffect(EffectInit.BULWARK).withMaxLevel(3).withManaCost(0.05F)
    );
    public static final EnchantmentHolder<Aura> REPAIR = register(
        "aura-repair", () -> new Aura(Rarity.EPIC).withEffect(EffectInit.REPAIR).withManaCost(0.25F).withPredicate(p -> {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack stack = p.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.isRepairable() && stack.isDamaged()) {
                    return true;
                }
            }

            return false;
        })
    );
    public static final EnchantmentHolder<Bouncing> BOUNCING = register("bouncing", () -> new Bouncing(Rarity.COMMON));
    public static final EnchantmentHolder<Cloudstep> CLOUDSTEP = register("cloudstep", () -> new Cloudstep(Rarity.COMMON));
    public static final EnchantmentHolder<Beheading> BEHEADING = register("beheading", () -> new Beheading());
    public static final EnchantmentHolder<TransitoryStep> TRANSITORY_STEP = register("transitorystep", () -> new TransitoryStep(Rarity.RARE));
    public static final EnchantmentHolder<Gilded> GILDED = register("gilded", () -> new Gilded());
    public static final EnchantmentHolder<Fireproof> FIREPROOF = register("fireproof", () -> new Fireproof());
    public static final EnchantmentHolder<ManaRepair> MANA_REPAIR = register("mana-repair", () -> new ManaRepair());
    public static final EnchantmentHolder<Returning> RETURNING = register("returning", () -> new Returning());
    public static final EnchantmentHolder<Bludgeoning> BLUDGEONING = register("bludgeoning", () -> new Bludgeoning());
    public static final EnchantmentHolder<DurationModifier> DURATION_MOD = register("duration_modifier", () -> new DurationModifier());
    public static final EnchantmentHolder<RangeModifier> RANGE_MOD = register("range_modifier", () -> new RangeModifier());
    public static final EnchantmentHolder<SpeedModifier> SPEED_MOD = register("speed_modifier", () -> new SpeedModifier());
    public static final EnchantmentHolder<ExperienceToSouls> XP_TO_SOULS = register("xp_to_souls", () -> new ExperienceToSouls());
    public static final EnchantmentHolder<Soulbound> SOULBOUND = register("soulbound", () -> new Soulbound());

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level().getGameTime() % 5L == 0L) {
            tickAuras(event.getEntity(), event.getEntity().level().isClientSide() || event.getEntity().level().getGameTime() % 60L != 0L);
        }

        ItemStack boots = event.getEntity().getItemBySlot(EquipmentSlot.FEET);
        if (boots.getEnchantmentLevel(TRANSITORY_STEP.asHolder()) > 0) {
            TRANSITORY_STEP.get().apply(event.getEntity(), 1);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerFall(LivingFallEvent event) {
        if (!event.isCanceled()) {
            if (event.getEntity() instanceof Player && event.getDistance() > 2.0F) {
                Player player = (Player)event.getEntity();
                if (!player.isShiftKeyDown() && player.getEffect(Effects.holder(EffectInit.GRAVITY_WELL.get())) == null) {
                    ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
                    if (!boots.isEmpty() && boots.getEnchantmentLevel(BOUNCING.asHolder()) > 0) {
                        event.setCanceled(true);
                        if (player.level().isClientSide()) {
                            float maxVelocity = 4.0F;
                            float bounceVelocity = (float)(player.getDeltaMovement().y * -0.5);
                            Vec3 velocity = new Vec3(player.getDeltaMovement().x, Math.min(maxVelocity, bounceVelocity), player.getDeltaMovement().z);
                            player.setDeltaMovement(velocity.x, velocity.y, velocity.z);
                            ClientMessageDispatcher.sendPlayerBounce(velocity);
                        }
                    }
                }
            }
        }
    }

    private static void tickAuras(Player player, boolean manaOnly) {
        for (ItemStack armorStack : player.getArmorSlots()) {
            if (!armorStack.isEmpty()) {
                for (EnchantmentHolder<Aura> enchantment : AURAS) {
                    int level = armorStack.getEnchantmentLevel(enchantment.asHolder());
                    if (level > 0) {
                        enchantment.get().apply(player, level, manaOnly);
                    }
                }
            }
        }
    }
}
