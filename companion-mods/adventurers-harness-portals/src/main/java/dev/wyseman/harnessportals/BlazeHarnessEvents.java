package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.HarnessData;
import com.kompot.adventurersharness.harness.HarnessFuel;
import com.kompot.adventurersharness.harness.WornHarness;
import dev.wyseman.harnessportals.ranged.PotatoCannonGuns;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-side bonuses of the Blaze Burner Adventurer's Harness.
 *
 * Kindled (fuel loaded):  Fire Resistance (fire and lava immunity).
 * Superheated (cake/roll): + armor, Haste I, a scorching aura that ignites nearby hostiles,
 *                          and melee attackers are set alight. Upkeep: {@link #UPKEEP_PER_SECOND} fuel ticks/s.
 */
@EventBusSubscriber(modid = AdventurersHarnessPortals.MOD_ID)
public final class BlazeHarnessEvents {
    public static final double SUPERHEAT_ARMOR = 4.0D;
    public static final int AURA_RADIUS = 3;
    public static final int UPKEEP_PER_SECOND = 4;
    private static final int AURA_IGNITE_SECONDS = 4;
    private static final int ATTACKER_IGNITE_SECONDS = 6;

    private static final ResourceLocation ARMOR_MOD =
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "blaze_harness_armor");

    private BlazeHarnessEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack worn = WornHarness.find(player);
        if (player.tickCount % 20 == 7 && worn.getItem() instanceof BlazeHarnessItem) {
            returnStrayRangedItems(player, worn);
        }
        BlazeHeat.Level level = BlazeHeat.levelOf(worn);

        PsiHarnessEvents.syncTransientModifier(
                player.getAttribute(Attributes.ARMOR),
                ARMOR_MOD,
                level == BlazeHeat.Level.SUPERHEATED ? SUPERHEAT_ARMOR : 0.0D,
                AttributeModifier.Operation.ADD_VALUE
        );

        if (level == BlazeHeat.Level.COLD || player.tickCount % 20 != 0) {
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, true));
        if (level != BlazeHeat.Level.SUPERHEATED) {
            return;
        }

        // Superheated upkeep draws real fuel; if it cannot be paid the blaze cools next tick.
        if (!player.getAbilities().instabuild) {
            HarnessFuel.pay(worn, UPKEEP_PER_SECOND, player);
        }
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 0, true, false, true));
        AABB box = player.getBoundingBox().inflate(AURA_RADIUS);
        for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e instanceof Enemy && e.isAlive() && !e.fireImmune() && !e.isOnFire())) {
            if (mob.distanceToSqr(player) <= (double) AURA_RADIUS * AURA_RADIUS) {
                mob.igniteForSeconds(AURA_IGNITE_SECONDS);
            }
        }
    }

    /**
     * Only potato cannons (in the first {@link BlazeHarnessItem#CANNON_SLOTS} weapon slots) and potato ammo may sit in
     * the blaze harness' ranged slots. Anything else that got in by other routes (a recipe copying an older
     * harness' contents, a config change, another mod) is handed back to the wearer instead of being stranded.
     */
    static void returnStrayRangedItems(ServerPlayer player, ItemStack harness) {
        ItemStack[] weapons = HarnessData.rangedWeapons(harness);
        boolean changed = false;
        for (int s = 0; s < weapons.length; s++) {
            ItemStack w = weapons[s];
            if (!w.isEmpty() && !(s < BlazeHarnessItem.CANNON_SLOTS && PotatoCannonGuns.isCannon(w))) {
                weapons[s] = ItemStack.EMPTY;
                give(player, w);
                changed = true;
            }
        }
        if (changed) {
            HarnessData.setRangedWeapons(harness, weapons);
        }
        ItemStack[] ammo = HarnessData.ammo(harness);
        changed = false;
        for (int s = 0; s < ammo.length; s++) {
            ItemStack a = ammo[s];
            if (!a.isEmpty() && !PotatoCannonGuns.isPotatoAmmo(a)) {
                ammo[s] = ItemStack.EMPTY;
                give(player, a);
                changed = true;
            }
        }
        if (changed) {
            HarnessData.setAmmo(harness, ammo);
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Entity attacker = event.getSource().getDirectEntity();
        if (!(attacker instanceof LivingEntity living) || living == player || living.fireImmune()) {
            return;
        }
        if (BlazeHeat.levelOf(WornHarness.find(player)) == BlazeHeat.Level.SUPERHEATED) {
            living.igniteForSeconds(ATTACKER_IGNITE_SECONDS);
        }
    }
}
