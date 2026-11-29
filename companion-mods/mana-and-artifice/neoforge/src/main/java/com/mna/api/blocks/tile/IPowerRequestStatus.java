package com.mna.api.blocks.tile;

import com.mna.api.affinity.Affinity;
import java.util.HashMap;
import net.minecraft.nbt.CompoundTag;

public interface IPowerRequestStatus {
    default void writePowerConsumeStatus(PowerStatus value, CompoundTag tag) {
        this.writePowerConsumeStatus(value, tag, "powerStatus");
    }

    default void writePowerConsumeStatus(PowerStatus value, CompoundTag tag, String key) {
        tag.putInt(key, value.ordinal());
    }

    default void writePowerConsumeStatus(CompoundTag tag, HashMap<Affinity, PowerStatus> values) {
        int[] affinities = new int[values.size()];
        int[] statuses = new int[values.size()];
        int count = 0;

        for (Affinity aff : values.keySet()) {
            affinities[count] = aff.ordinal();
            statuses[count] = values.get(aff).ordinal();
            count++;
        }

        tag.putIntArray("powerStatusKeys", affinities);
        tag.putIntArray("powerStatusValues", statuses);
    }

    default PowerStatus readPowerConsumeStatus(CompoundTag tag) {
        return this.readPowerConsumeStatus(tag, "powerStatus");
    }

    default PowerStatus readPowerConsumeStatus(CompoundTag tag, String key) {
        return tag.contains(key, 3) ? PowerStatus.values()[tag.getInt(key)] : PowerStatus.NOT_REQUESTING;
    }

    default void readPowerConsumeStatusList(CompoundTag tag, HashMap<Affinity, PowerStatus> output) {
        output.clear();
        if (tag.contains("powerStatusKeys", 11) && tag.contains("powerStatusValues", 11)) {
            int[] affinities = tag.getIntArray("powerStatusKeys");
            int[] statuses = tag.getIntArray("powerStatusValues");
            if (affinities.length == statuses.length) {
                for (int i = 0; i < affinities.length; i++) {
                    Affinity aff = Affinity.values()[affinities[i]];
                    PowerStatus stat = PowerStatus.values()[statuses[i]];
                    output.put(aff, stat);
                }
            }
        }
    }

    default PowerStatus calculatePowerStatus(float requested, float obtained) {
        if (obtained < 0.0F) {
            return PowerStatus.NO_CONDUIT;
        } else if (obtained == 0.0F) {
            return PowerStatus.NO_POWER;
        } else {
            return obtained < requested ? PowerStatus.PARTIAL : PowerStatus.SUPPLIED;
        }
    }
}
