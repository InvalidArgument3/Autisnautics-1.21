package com.mna.api.events;

import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.util.TriState;

public class AuraEvent extends Event {
    private final Object AuraObject;

    public AuraEvent(Object auraObject) {
        this.AuraObject = auraObject;
    }

    public Object getAura() {
        return this.AuraObject;
    }

    public static class Compatibility extends AuraEvent {
        private final ItemStack placedOn;
        private final LivingEntity enchanter;
        private final Object otherObject;
        private TriState result = TriState.DEFAULT;

        public Compatibility(Object auraObject, @Nullable Object otherObject, ItemStack placedOn, LivingEntity enchanter) {
            super(auraObject);
            this.placedOn = placedOn.copy();
            this.enchanter = enchanter;
            this.otherObject = otherObject;
        }

        public void setResult(TriState result) {
            this.result = result;
        }

        public TriState getResult() {
            return this.result;
        }

        public ItemStack getPlacedOn() {
            return this.placedOn;
        }

        public LivingEntity getEnchanter() {
            return this.enchanter;
        }

        @Nullable
        public Object getOtherObject() {
            return this.otherObject;
        }
    }

    public static class Numerics extends AuraEvent {
        private final boolean hasSelfishBelt;
        private final Player source;
        private final LivingEntity affecting;
        private final double radius;
        private float manaCost;
        private int magnitude;

        public Numerics(
            Object auraObject,
            Player source,
            LivingEntity affecting,
            double radius,
            int defaultMagnitude,
            float defaultManaCost,
            boolean hasSelfishBelt
        ) {
            super(auraObject);
            this.source = source;
            this.affecting = affecting;
            this.hasSelfishBelt = hasSelfishBelt;
            this.radius = radius;
            this.magnitude = defaultMagnitude;
            this.manaCost = defaultManaCost;
        }

        public Player getSource() {
            return this.source;
        }

        public LivingEntity getAffecting() {
            return this.affecting;
        }

        public boolean hasSelfishBelt() {
            return this.hasSelfishBelt;
        }

        public double getRadius() {
            return this.radius;
        }

        public int getMagnitude() {
            return this.magnitude;
        }

        public float getManaCost() {
            return this.manaCost;
        }

        public void setManaCost(float value) {
            this.manaCost = value;
        }

        public void setMagnitude(int value) {
            this.magnitude = value;
        }
    }

    public static class Radius extends AuraEvent {
        private final Player source;
        private double radius;

        public Radius(Object auraObject, Player source, double defaultRadius) {
            super(auraObject);
            this.source = source;
            this.radius = defaultRadius;
        }

        public Player getSource() {
            return this.source;
        }

        public double getRadius() {
            return this.radius;
        }

        public void setRadius(double value) {
            this.radius = value;
        }
    }

    public static class Tick extends AuraEvent implements ICancellableEvent {
        private final LivingEntity wearer;

        public Tick(Object aurObject, LivingEntity wearer) {
            super(aurObject);
            this.wearer = wearer;
        }

        public LivingEntity getWearer() {
            return this.wearer;
        }
    }
}
