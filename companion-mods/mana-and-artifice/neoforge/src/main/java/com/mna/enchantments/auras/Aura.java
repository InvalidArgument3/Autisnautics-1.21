package com.mna.enchantments.auras;

import com.mna.api.events.AuraEvent;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.enchantments.base.MAEnchantmentBase;
import com.mna.items.ItemInit;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.NeoForge;
import com.mna.port.RegistryObject;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class Aura extends MAEnchantmentBase {
    private int _minLevel = 1;
    private int _maxLevel = 1;
    private int _duration = 100;
    private int _magnitude;
    private int _radius = 25;
    private float _manaCost;
    private MobEffect _effect;
    private RegistryObject<MobEffect> _deferredEffect;
    private Predicate<Player> _applicationPredicate;

    public Aura(Rarity rarityIn) {
        super(rarityIn, null, new EquipmentSlot[]{EquipmentSlot.CHEST});
        this._magnitude = 0;
    }

    public boolean canEnchant(ItemStack stack) {
        boolean result = false;
        if (stack.getItem() instanceof ArmorItem armor) {
            EquipmentSlot slot = armor.getEquipmentSlot();
            result = slot == EquipmentSlot.CHEST;
        }

        return result;
    }

    public boolean canEnchant(ItemStack stack, Player enchanter) {
        boolean canEnchant = this.canEnchant(stack);
        AuraEvent.Compatibility event = new AuraEvent.Compatibility(this, null, stack, enchanter);
        event.setResult(canEnchant ? net.neoforged.neoforge.common.util.TriState.TRUE : net.neoforged.neoforge.common.util.TriState.FALSE);
        NeoForge.EVENT_BUS.post(event);
        return event.getResult() == net.neoforged.neoforge.common.util.TriState.TRUE;
    }

    protected boolean checkCompatibility(Object ench) {
        return !(ench instanceof Aura);
    }

    public boolean isCompatibleWith(Object other, Player enchanter) {
        boolean isCompatible = this.checkCompatibility(other);
        AuraEvent.Compatibility event = new AuraEvent.Compatibility(this, other, ItemStack.EMPTY, enchanter);
        event.setResult(isCompatible ? net.neoforged.neoforge.common.util.TriState.TRUE : net.neoforged.neoforge.common.util.TriState.FALSE);
        NeoForge.EVENT_BUS.post(event);
        return event.getResult() == net.neoforged.neoforge.common.util.TriState.TRUE;
    }

    public int getMinLevel() {
        return this._minLevel;
    }

    public int getMaxLevel() {
        return this._maxLevel;
    }

    public Aura withDuration(int duration) {
        this._duration = duration;
        return this;
    }

    public Aura withMagnitude(int magnitude) {
        this._magnitude = magnitude;
        return this;
    }

    public Aura withRadius(int radius) {
        this._radius = radius;
        return this;
    }

    public Aura withManaCost(float manaCost) {
        this._manaCost = manaCost;
        return this;
    }

    public Aura withEffect(net.minecraft.core.Holder<MobEffect> effect) {
        return this.withEffect(effect.value());
    }

    public Aura withEffect(MobEffect effect) {
        this._effect = effect;
        return this;
    }

    public Aura withEffect(RegistryObject<MobEffect> effect) {
        this._deferredEffect = effect;
        return this;
    }

    public Aura withPredicate(Predicate<Player> predicate) {
        this._applicationPredicate = predicate;
        return this;
    }

    public Aura withMinLevel(int minLevel) {
        this._minLevel = minLevel;
        return this;
    }

    public Aura withMaxLevel(int maxLevel) {
        this._maxLevel = maxLevel;
        return this;
    }

    private MobEffect getEffect() {
        if (this._effect == null && this._deferredEffect != null && this._deferredEffect.isPresent()) {
            this._effect = this._deferredEffect.get();
        }

        return this._effect;
    }

    public void apply(Player source, int enchantmentLevel, boolean manaOnly) {
        if (this._applicationPredicate == null || this._applicationPredicate.test(source)) {
            if (!NeoForge.EVENT_BUS.post(new AuraEvent.Tick(this, source)).isCanceled()) {
                Opt.of(PlayerMagicProvider.get(source)).ifPresent(m -> {
                    boolean hasBelt = Curios.findFirstCurio(source, ItemInit.BELT_SELFISHNESS.get()).isPresent();
                    List<Player> players = null;
                    double radius = this._radius;
                    if (hasBelt) {
                        players = Arrays.asList(source);
                    } else {
                        AuraEvent.Radius radiusEvent = new AuraEvent.Radius(this, source, this._radius);
                        NeoForge.EVENT_BUS.post(radiusEvent);
                        radius = radiusEvent.getRadius();
                        players = source.level().getEntitiesOfClass(Player.class, source.getBoundingBox().inflate(radius));
                    }

                    int magnitude = enchantmentLevel - 1 + this._magnitude;

                    for (Player player : players) {
                        float adjustedManaCost = this._manaCost * (hasBelt ? 2 : 5);
                        AuraEvent.Numerics numericsEvent = new AuraEvent.Numerics(this, source, player, radius, magnitude, adjustedManaCost, hasBelt);
                        NeoForge.EVENT_BUS.post(numericsEvent);
                        if (!m.getCastingResource().hasEnoughAbsolute(player, numericsEvent.getManaCost())) {
                            break;
                        }

                        if (source.getTeam() == null || player.isAlliedTo(source)) {
                            if (!manaOnly) {
                                MobEffectInstance newInst = new MobEffectInstance(Effects.holder(this.getEffect()), this._duration, numericsEvent.getMagnitude(), true, false);
                                player.addEffect(newInst);
                            }

                            m.getCastingResource().consume(source, numericsEvent.getManaCost());
                        }
                    }
                });
            }
        }
    }
}
