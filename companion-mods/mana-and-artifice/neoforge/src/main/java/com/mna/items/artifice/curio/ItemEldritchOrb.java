package com.mna.items.artifice.curio;


import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import com.mna.api.items.ChargeableItem;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.network.ServerMessageDispatcher;
import com.mna.tools.SummonUtils;
import com.mna.tools.math.MathUtils;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class ItemEldritchOrb extends ChargeableItem {
    private final ArrayList<ResourceKey<Enchantment>> allowedEnchantments = new ArrayList<>();

    public ItemEldritchOrb() {
        super(new Properties(), 1000.0F);
        this.allowedEnchantments.clear();
        this.allowedEnchantments.add(Enchantments.BANE_OF_ARTHROPODS);
        this.allowedEnchantments.add(Enchantments.FLAME);
        this.allowedEnchantments.add(Enchantments.KNOCKBACK);
        this.allowedEnchantments.add(Enchantments.MULTISHOT);
        this.allowedEnchantments.add(Enchantments.SMITE);
        this.allowedEnchantments.add(Enchantments.QUICK_CHARGE);
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        for (Holder<Enchantment> holder : book.getEnchantments().keySet()) {
            if (holder.unwrapKey().map(this.allowedEnchantments::contains).orElse(false) == false) {
                return false;
            }
        }

        return true;
    }

        public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    public boolean shoot(Player caster, ItemStack orb) {
        if (caster.level().isClientSide()) {
            return false;
        }

        List<Entity> targets = caster.level()
            .getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(5.0))
            .stream()
            .filter(e -> e.isAlive() && e.getSensing().hasLineOfSight(caster) && !SummonUtils.isTargetFriendly(e, caster))
            .collect(Collectors.toList());
        if (targets.size() <= 0) {
            return false;
        }

        var enchants = orb.getTagEnchantments();
        int multishot = enchants.getLevel(com.mna.port.Enchants.holder(Enchantments.MULTISHOT));
        int numTargets = multishot > 0 ? multishot + 1 : 1;

        for (int i = 0; i < numTargets; i++) {
            Mob target = (Mob)targets.get((int)Math.floor(Math.random() * targets.size()));
            Vector3f translation = new Vector3f(1.0F, 2.0F, 0.0F);
            translation.rotate(Axis.YN.rotationDegrees((float)(MathUtils.lerpf(caster.yHeadRotO, caster.yHeadRot, 0.0F) / 180.0F * Math.PI)));
            ServerMessageDispatcher.sendParticleSpawn(
                caster.getX() + translation.x(),
                caster.getY() + translation.y(),
                caster.getZ() + translation.z(),
                target.blockPosition().getX(),
                target.blockPosition().getY() + target.getBbHeight() / 2.0F,
                target.blockPosition().getZ(),
                0,
                64.0F,
                caster.level().dimension(),
                ParticleInit.LIGHTNING_BOLT.get()
            );
            caster.level().playSound(null, caster.blockPosition(), SFX.Spell.Cast.ARCANE, SoundSource.PLAYERS, 1.0F, 1.0F);
            this.applyOrbEnchantmentEffects(caster, target, enchants);
            target.hurt(target.damageSources().playerAttack(caster), 1.0F);
        }

        return true;
    }

    private void applyOrbEnchantmentEffects(Player caster, Mob target, net.minecraft.world.item.enchantment.ItemEnchantments enchants) {
        for (var e : enchants.entrySet()) {
            int lvl = e.getIntValue();
            if ((target instanceof Spider || target instanceof Silverfish || target instanceof Endermite) && e.getKey().is(Enchantments.BANE_OF_ARTHROPODS)) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, lvl));
            } else if (target.isInvertedHealAndHarm() && e.getKey().is(Enchantments.SMITE)) {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, lvl));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, lvl));
            } else if (e.getKey().is(Enchantments.FLAME)) {
                target.igniteForSeconds(lvl + 1);
            } else if (e.getKey().is(Enchantments.KNOCKBACK)) {
                Vec3 dir = caster.position().subtract(target.position()).normalize();
                target.knockback(lvl / 3.0F, dir.x, dir.z);
            }
        }
    }

    @Override
    protected float manaPerRechargeTick() {
        return 10.0F;
    }

    @Override
    protected boolean tickEffect(ItemStack stack, Player player, Level world, int slot, float mana, boolean selected) {
        var enchants = stack.getTagEnchantments();
        int qc = enchants.getLevel(world.registryAccess().holderOrThrow(Enchantments.QUICK_CHARGE));
        long delay = qc > 0 ? 20 - qc : 20L;
        return world.getGameTime() % delay == 0L && this.shoot(player, stack);
    }
}
