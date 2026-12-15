package dev.wyseman.harnessportals.ranged;

import com.kompot.adventurersharness.ranged.ArmShooters;
import com.kompot.adventurersharness.ranged.RangedWeapon;
import com.kompot.adventurersharness.ranged.Shot;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.api.equipment.potatoCannon.PotatoCannonProjectileType;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import com.simibubi.create.content.equipment.potatoCannon.PotatoCannonItem;
import com.simibubi.create.content.equipment.zapper.ShootableGadgetItemMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.function.Predicate;

/**
 * Create's Potato Cannon as an Adventurer's Harness arm gun, plugged into the base mod's {@link RangedWeapon}
 * adapters (the same hook Iron's Artifice guns use) so the Blaze Burner Harness reuses the warrior ranged system:
 * weapon slots, ammo slots, auto/manual targeting, fuel cost, damage multiplier and owner attribution.
 * <p>
 * A shot runs Create's own {@link PotatoCannonItem#use} on the arm's FakePlayer, so ammo types, damage, knockback,
 * splitting, reload time, Potato Recovery and the projectile entity are exactly Create's. This class only supplies what
 * the FakePlayer cannot: ammo from the harness (then the wearer's inventory), the wearer's backtank air, the launch
 * sound and particles (Create sends those as a packet to the shooter's trackers), and a ballistic aim correction.
 */
public final class PotatoCannonGuns implements RangedWeapon {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation CANNON_ID = ResourceLocation.fromNamespaceAndPath("create", "potato_cannon");
    /** Create's barrel offset (right-hand, forward) in {@link PotatoCannonItem#use}. */
    private static final Vec3 BARREL = new Vec3(0.75D, -0.15F, 1.5D);
    private static Method maxUsesMethod;
    private static boolean maxUsesLooked;

    public PotatoCannonGuns() {
    }

    // ---- static helpers shared with the menu rules and the harness tick ----

    /** True for Create's potato cannon (the only weapon the Blaze Burner Harness slots accept). */
    public static boolean isCannon(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof PotatoCannonItem;
    }

    /** True for anything Create lists as potato cannon ammo (read from Create's own projectile types). */
    public static boolean isPotatoAmmo(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item cannon = BuiltInRegistries.ITEM.get(CANNON_ID);
        return cannon instanceof PotatoCannonItem c && c.getAllSupportedProjectiles().test(stack);
    }

    // ---- RangedWeapon ----

    @Override
    public boolean handles(ItemStack stack) {
        return isCannon(stack);
    }

    @Override
    public boolean isAmmo(ItemStack stack) {
        return isPotatoAmmo(stack);
    }

    @Override
    public boolean usesAmmo(ItemStack weapon, ItemStack ammo) {
        return isCannon(weapon) && isPotatoAmmo(ammo);
    }

    @Override
    public double range(ItemStack weapon) {
        return 32.0D;
    }

    @Override
    public int fire(Shot shot) {
        if (!isCannon(shot.weapon)) {
            return 20;
        }
        ServerPlayer owner = shot.owner;
        ServerLevel level = shot.level;
        PotatoCannonItem cannon = (PotatoCannonItem) shot.weapon.getItem();

        // 1. ammo: harness ammo slots first, then the wearer's inventory (creative: anything, else a free potato)
        Predicate<ItemStack> isAmmo = PotatoCannonGuns::isPotatoAmmo;
        ItemStack harnessAmmo = shot.ammo.find(isAmmo);
        ItemStack inventoryAmmo = harnessAmmo.isEmpty() ? findInInventory(owner, isAmmo) : ItemStack.EMPTY;
        ItemStack ammoSample = !harnessAmmo.isEmpty() ? harnessAmmo : inventoryAmmo;
        if (ammoSample.isEmpty()) {
            if (!shot.ammo.creative()) {
                return RangedWeapon.NO_AMMO;
            }
            ammoSample = new ItemStack(Items.POTATO);
        }
        ItemStack ammoOne = ammoSample.copyWithCount(1);
        // Create shrinks the round it fires in place, so keep a separate copy for the muzzle particles
        ItemStack particleItem = ammoSample.copyWithCount(1);
        PotatoCannonProjectileType type = PotatoCannonProjectileType.getTypeForItem(level.registryAccess(), ammoOne.getItem())
                .map(h -> h.value()).orElse(null);
        if (type == null) {
            return RangedWeapon.NO_AMMO;
        }

        // 2. the arm's FakePlayer holds the cannon with exactly one round, aimed with the ballistic correction
        FakePlayer fake = ArmShooters.pose(shot);
        fake.setGameMode(GameType.SURVIVAL);
        fake.getInventory().clearContent();
        ArmShooters.hold(fake, shot.weapon);
        fake.getInventory().setItem(1, ammoOne);
        Vec3 aimDir = ballistic(shot.muzzle, shot.aim, type);
        fake.setYRot((float) Math.toDegrees(Math.atan2(-aimDir.x, aimDir.z)));
        fake.setXRot((float) -Math.toDegrees(Math.asin(Math.max(-1.0D, Math.min(1.0D, aimDir.y)))));
        fake.yRotO = fake.getYRot();
        fake.xRotO = fake.getXRot();
        fake.yHeadRot = fake.getYRot();
        fake.yHeadRotO = fake.getYRot();
        fake.yBodyRot = fake.getYRot();
        // Create spawns the potato at a fixed barrel offset from the shooter: move the shooter so that is the muzzle
        Vec3 barrel = ShootableGadgetItemMethods.getGunBarrelVec(fake, true, BARREL);
        Vec3 shift = shot.muzzle.subtract(barrel);
        fake.setPos(fake.getX() + shift.x, fake.getY() + shift.y, fake.getZ() + shift.z);

        // 3. backtank air of the wearer pays for the durability, as it does for the held cannon
        ItemStack before = shot.weapon.copy();
        int uses = maxUses();
        boolean wearerHasAir = uses == 0 || owner.isCreative() || !BacktankUtil.getAllWithAir(owner).isEmpty();

        // 4. Create's own shot
        cannon.use(level, fake, InteractionHand.MAIN_HAND);
        fake.stopUsingItem();
        boolean fired = fake.getInventory().getItem(1).isEmpty();
        if (!fired) {
            // Create refused (e.g. nothing to shoot): nothing was consumed
            return RangedWeapon.NO_AMMO;
        }

        // 5. spend the round where it came from
        if (!shot.ammo.creative()) {
            if (!harnessAmmo.isEmpty()) {
                shot.ammo.takeOne(isAmmo);
            } else if (!inventoryAmmo.isEmpty()) {
                inventoryAmmo.shrink(1);
                owner.getInventory().setChanged();
            }
        }

        // 6. durability: wearer's backtank absorbs (and pays air) when it has air, otherwise the cannon wears down
        if (wearerHasAir) {
            if (uses != 0 && !owner.isCreative()) {
                BacktankUtil.canAbsorbDamage(owner, uses);
            }
            shot.weapon = before;
        } else {
            ItemStack after = fake.getMainHandItem();
            shot.weapon = after.isEmpty() ? ItemStack.EMPTY : after.copy();
        }
        fake.getInventory().clearContent();

        // 7. launch effects that Create would have sent as a packet
        float pitch = type.soundPitch() + (level.getRandom().nextFloat() - 0.5F) / 4.0F;
        AllSoundEvents.FWOOMP.playOnServer(level, BlockPos.containing(shot.muzzle), 1.0F, pitch);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, particleItem), shot.muzzle.x, shot.muzzle.y, shot.muzzle.z,
                4, 0.06D, 0.06D, 0.06D, 0.04D);
        level.sendParticles(ParticleTypes.POOF, shot.muzzle.x, shot.muzzle.y, shot.muzzle.z, 2, 0.05D, 0.05D, 0.05D, 0.01D);

        shot.fired = true;
        shot.ammoChanged = true;
        return Math.max(1, type.reloadTicks());
    }

    // ---- internals ----

    private static ItemStack findInInventory(ServerPlayer owner, Predicate<ItemStack> test) {
        Inventory inv = owner.getInventory();
        for (ItemStack s : inv.items) {
            if (!s.isEmpty() && test.test(s)) {
                return s;
            }
        }
        for (ItemStack s : inv.offhand) {
            if (!s.isEmpty() && test.test(s)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Create's {@code maxPotatoCannonShots} (private in the item, read once by reflection). */
    private static int maxUses() {
        if (!maxUsesLooked) {
            maxUsesLooked = true;
            try {
                maxUsesMethod = PotatoCannonItem.class.getDeclaredMethod("maxUses");
                maxUsesMethod.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOGGER.warn("Create's potato cannon shot limit could not be read; assuming 0", e);
            }
        }
        try {
            return maxUsesMethod == null ? 0 : (Integer) maxUsesMethod.invoke(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    /**
     * Launch direction from {@code from} that makes a potato of this type land on {@code target}: Create's potatoes
     * fly at 2 * velocityMultiplier blocks per tick and fall (gravity 0.05 * gravityMultiplier, drag) like arrows,
     * so an unaimed shot at a distant foe would drop well below it.
     */
    static Vec3 ballistic(Vec3 from, Vec3 target, PotatoCannonProjectileType type) {
        double speed = 2.0D * type.velocityMultiplier();
        double gravity = 0.05D * type.gravityMultiplier();
        double drag = type.drag();
        Vec3 flat = new Vec3(target.x - from.x, 0.0D, target.z - from.z);
        double horizontal = flat.length();
        if (horizontal < 1.5D || speed <= 0.0D) {
            return target.subtract(from).normalize();
        }
        Vec3 aim = target;
        for (int iteration = 0; iteration < 5; iteration++) {
            Vec3 dir = aim.subtract(from).normalize();
            Vec3 motion = dir.scale(speed);
            double x = 0.0D;
            double y = 0.0D;
            double hitY = Double.NaN;
            Vec3 flatDir = flat.scale(1.0D / horizontal);
            for (int tick = 0; tick < 120; tick++) {
                motion = new Vec3(motion.x, motion.y - gravity, motion.z).scale(drag);
                double step = motion.x * flatDir.x + motion.z * flatDir.z;
                if (x + step >= horizontal) {
                    double part = step <= 1.0E-6D ? 0.0D : (horizontal - x) / step;
                    hitY = y + motion.y * part;
                    break;
                }
                x += step;
                y += motion.y;
            }
            if (Double.isNaN(hitY)) {
                break;
            }
            double error = (target.y - from.y) - hitY;
            if (Math.abs(error) < 0.05D) {
                break;
            }
            aim = aim.add(0.0D, error, 0.0D);
        }
        return aim.subtract(from).normalize();
    }
}
