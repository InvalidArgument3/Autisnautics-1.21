package dev.wyseman.harnessportals.ranged;

import com.kompot.adventurersharness.ranged.ArmShooters;
import com.kompot.adventurersharness.ranged.RangedWeapon;
import com.kompot.adventurersharness.ranged.Shot;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.BulletContainerItem;
import io.redspace.irons_artifice.item.FireDelayState;
import io.redspace.irons_artifice.item.FireOutcome;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.item.MagazineContents;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

public final class IronsArtificeGuns implements RangedWeapon {
    private static final TagKey<Item> AMMO_TAG =
        ItemTags.create(ResourceLocation.fromNamespaceAndPath("irons_artifice", "ammo"));

    public IronsArtificeGuns() {}

    @Override
    public boolean handles(ItemStack stack) {
        return stack.getItem() instanceof GunItem;
    }

    @Override
    public boolean isAmmo(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(AMMO_TAG) || stack.getItem() instanceof BulletContainerItem);
    }

    @Override
    public boolean usesAmmo(ItemStack weapon, ItemStack ammo) {
        return handles(weapon) && isAmmo(ammo);
    }

    @Override
    public int rounds(ItemStack ammo) {
        if (ammo.isEmpty()) return 0;
        if (ammo.getItem() instanceof BulletContainerItem) {
            return BulletContainerItem.count(ammo);
        }
        return ammo.is(AMMO_TAG) ? ammo.getCount() : 0;
    }

    @Override
    public int loaded(ItemStack weapon) {
        return handles(weapon) ? GunItem.getMagazine(weapon).count() : 0;
    }

    @Override
    public double range(ItemStack weapon) {
        return 64.0;
    }

    @Override
    public int reserve(ItemStack weapon, List<ItemStack> slots) {
        if (!handles(weapon)) return 0;
        int total = 0;
        for (ItemStack s : slots) {
            if (s.isEmpty()) continue;
            if (s.is(AMMO_TAG)) {
                total += s.getCount();
            } else if (s.getItem() instanceof BulletContainerItem) {
                total += BulletContainerItem.count(s);
            }
        }
        return total;
    }

    @Override
    public int fire(Shot shot) {
        if (!(shot.weapon.getItem() instanceof GunItem gun)) {
            return 20;
        }
        int cap = gun.magazineCapacity();
        int cur = GunItem.getMagazine(shot.weapon).count();
        if (cur <= 0) {
            if (shot.ammo.creative()) {
                GunItem.setMagazine(shot.weapon, new MagazineContents(cap));
                shot.ammoChanged = true;
            } else {
                return reload(shot, gun, cap);
            }
        }

        FakePlayer fake = ArmShooters.pose(shot);
        ArmShooters.hold(fake, shot.weapon);
        // FakePlayer does not tick, so Iron's Artifice's FIRE_DELAY attachment would otherwise stay active forever after shot 1.
        FireDelayState.clear(fake);
        FireOutcome outcome = GunplayManager.tryFire(fake, shot.direction());
        shot.weapon = fake.getMainHandItem();

        if (outcome == FireOutcome.FIRED) {
            shot.fired = true;
            shot.ammoChanged = true;
            ShotProfile profile = GunplayManager.compose(fake, gun.getGun(), shot.weapon);
            return Math.max(1, profile.fireDelayTicks());
        }
        if (outcome == FireOutcome.EMPTY_MAGAZINE) {
            return reload(shot, gun, cap);
        }
        return 4;
    }

    @Override
    public int topUp(Shot shot) {
        if (!(shot.weapon.getItem() instanceof GunItem gun) || shot.ammo.creative()) {
            return 0;
        }
        int cap = gun.magazineCapacity();
        int cur = GunItem.getMagazine(shot.weapon).count();
        if (cur >= cap) {
            return 0;
        }
        int cd = reload(shot, gun, cap);
        return cd == RangedWeapon.NO_AMMO ? 0 : cd;
    }

    private int reload(Shot shot, GunItem gun, int cap) {
        int cur = GunItem.getMagazine(shot.weapon).count();
        int need = cap - cur;
        if (need <= 0) {
            return 0;
        }

        int taken = 0;
        for (ItemStack slot : shot.ammo.slots()) {
            if (taken >= need) break;
            if (!slot.isEmpty() && slot.getItem() instanceof BulletContainerItem) {
                int drained = BulletContainerItem.drain(slot, need - taken);
                if (drained > 0) {
                    taken += drained;
                    shot.ammo.changed();
                }
            }
        }
        while (taken < need) {
            ItemStack one = shot.ammo.takeOne(s -> s.is(AMMO_TAG));
            if (one.isEmpty()) break;
            taken++;
        }

        if (taken <= 0) {
            return RangedWeapon.NO_AMMO;
        }

        GunItem.setMagazine(shot.weapon, new MagazineContents(cur + taken));
        shot.ammoChanged = true;
        shot.later(0, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.IRON_DOOR_CLOSE), 0.6F, 1.35F);
        return Math.max(10, gun.getGun().reloadTimeTicks());
    }
}
