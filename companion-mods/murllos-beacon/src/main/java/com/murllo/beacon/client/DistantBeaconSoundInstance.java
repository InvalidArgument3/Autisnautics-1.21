package com.murllo.beacon.client;

import com.murllo.beacon.api.BeaconHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class DistantBeaconSoundInstance extends SimpleSoundInstance {
    private static final double VOLUME_DECAY_K = 1.4;
    private static final double ACTIVATE_MAX_PITCH = 1.0;
    private static final double ACTIVATE_MIN_PITCH = 0.38;
    private static final double THUNDER_MAX_PITCH = 0.55;
    private static final double THUNDER_MIN_PITCH = 0.42;
    private static final double PITCH_EXPONENT = 0.75;
    private static final double NEAR_FIELD_BLOCKS = 4.0;
    private static final double FULL_DEPTH_DIST = 64.0;

    public DistantBeaconSoundInstance(SoundEvent event, float volume, float pitch, double x, double y, double z) {
        super(
            event.getLocation(), SoundSource.BLOCKS, volume, pitch,
            SoundInstance.createUnseededRandom(), false, 0,
            SoundInstance.Attenuation.NONE, x, y, z, false
        );
    }

    public static void play(
        BlockPos beaconPos, int radius, int soundType,
        double worldX, double worldY, double worldZ, String ownerGridId
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || radius <= 0) return;
        Vec3 fallback = new Vec3(worldX, worldY + 0.5, worldZ);
        Vec3 beaconWorld = minecraft.level != null
            ? BeaconHooks.resolveClientTransform(
                minecraft.level, beaconPos, ownerGridId, fallback, new Vec3(0.0, 1.0, 0.0), 1.0f
            ).worldBase()
            : fallback;
        Vec3 playerWorld = minecraft.level != null
            ? BeaconHooks.resolvePlayerWorldPos(minecraft.level, player)
            : player.position();
        double bx = beaconWorld.x;
        double by = beaconWorld.y;
        double bz = beaconWorld.z;
        double dx = bx - playerWorld.x;
        double dy = by - (playerWorld.y + player.getEyeHeight());
        double dz = bz - playerWorld.z;
        double horizDist = Math.hypot(dx, dz);
        if (horizDist > (double) radius) return;
        boolean thunder = soundType == 1;
        double u = (double) radius > NEAR_FIELD_BLOCKS
            ? Math.max(0.0, Math.min(1.0, (horizDist - NEAR_FIELD_BLOCKS) / ((double) radius - NEAR_FIELD_BLOCKS)))
            : 0.0;
        float volume = (float) Math.exp(-VOLUME_DECAY_K * u);
        double distFactor = Math.min(1.0, horizDist / FULL_DEPTH_DIST);
        double maxPitch = thunder ? THUNDER_MAX_PITCH : ACTIVATE_MAX_PITCH;
        double minPitch = thunder ? THUNDER_MIN_PITCH : ACTIVATE_MIN_PITCH;
        float pitch = (float) (maxPitch - (maxPitch - minPitch) * Math.pow(u, PITCH_EXPONENT) * distFactor);
        double soundX = bx;
        double soundY = by;
        double soundZ = bz;
        if (horizDist > FULL_DEPTH_DIST) {
            double scale = FULL_DEPTH_DIST / horizDist;
            soundX = player.getX() + dx * scale;
            soundY = player.getEyeY() + dy * scale;
            soundZ = player.getZ() + dz * scale;
        }
        int delayTicks = (int) Math.round(Math.min(horizDist / 17.0, 50.0 * u));
        SoundEvent event = switch (soundType) {
            case 1 -> SoundEvents.LIGHTNING_BOLT_THUNDER;
            case 2 -> SoundEvents.BEACON_DEACTIVATE;
            default -> SoundEvents.BEACON_ACTIVATE;
        };
        DistantBeaconSoundInstance instance = new DistantBeaconSoundInstance(event, volume, pitch, soundX, soundY, soundZ);
        if (delayTicks <= 0) {
            minecraft.getSoundManager().play(instance);
        } else {
            minecraft.getSoundManager().playDelayed(instance, delayTicks);
        }
    }
}
