package com.mna.api.spells.collections;

import com.mna.api.spells.parts.Modifier;
import com.mna.port.LegacyRegistry;

public class Modifiers {
    public static final Modifier DAMAGE = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/damage");
    public static final Modifier RANGE = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/range");
    public static final Modifier DURATION = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/duration");
    public static final Modifier SPEED = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/speed");
    public static final Modifier RADIUS = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/radius");
    public static final Modifier MAGNITUDE = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/magnitude");
    public static final Modifier DELAY = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/delay");
    public static final Modifier PRECISION = LegacyRegistry.mod("mna:modifiers", "mna:modifiers/precision");
}
