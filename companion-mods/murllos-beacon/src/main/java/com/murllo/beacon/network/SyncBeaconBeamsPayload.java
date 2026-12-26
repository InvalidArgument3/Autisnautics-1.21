package com.murllo.beacon.network;

import com.murllo.beacon.BeaconOptics;
import com.murllo.beacon.BeaconVisualStyle;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public record SyncBeaconBeamsPayload(String dimensionId, List<BeamEntry> beams) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncBeaconBeamsPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("murllos-beacon", "sync_beacon_beams"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncBeaconBeamsPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeUtf(payload.dimensionId(), 256);
            buf.writeVarInt(payload.beams().size());
            for (BeamEntry entry : payload.beams()) {
                buf.writeVarInt(entry.pos().getX());
                buf.writeVarInt(entry.pos().getY());
                buf.writeVarInt(entry.pos().getZ());
                buf.writeInt(entry.color());
                List<ColorBand> bands = entry.colorBands() != null ? entry.colorBands() : List.of();
                buf.writeVarInt(bands.size());
                for (ColorBand band : bands) {
                    buf.writeVarInt(band.startRelY());
                    buf.writeInt(band.color());
                }
                buf.writeVarInt(entry.optics().effectsLimit());
                buf.writeVarInt(entry.optics().beamLimit());
                buf.writeInt(entry.optics().baseColor());
                buf.writeVarInt(entry.optics().riftHeight());
                buf.writeLong(entry.ageTicks());
                buf.writeVarInt(entry.pyramidLevels());
                buf.writeVarInt(entry.radius());
                buf.writeBoolean(entry.paused());
                buf.writeBoolean(entry.dimensionalUnlocked());
                buf.writeByte(entry.effectIndex());
                buf.writeUtf(entry.ownerGridId() != null ? entry.ownerGridId() : "", 128);
                buf.writeDouble(entry.worldX());
                buf.writeDouble(entry.worldY());
                buf.writeDouble(entry.worldZ());
                buf.writeDouble(entry.upX());
                buf.writeDouble(entry.upY());
                buf.writeDouble(entry.upZ());
                BeaconVisualStyle.encode(buf, entry.visualStyle());
                List<InheritedFunnel> inherited = entry.inheritedFunnels() != null ? entry.inheritedFunnels() : List.of();
                buf.writeVarInt(inherited.size());
                for (InheritedFunnel ring : inherited) {
                    buf.writeByte(ring.shape());
                    buf.writeInt(ring.rgb());
                    buf.writeByte(ring.effectIndex());
                }
            }
        },
        buf -> {
            String dimId = buf.readUtf(256);
            int count = buf.readVarInt();
            List<BeamEntry> list = new ArrayList<>(Math.min(count, 4096));
            for (int i = 0; i < count; i++) {
                int x = buf.readVarInt();
                int y = buf.readVarInt();
                int z = buf.readVarInt();
                int color = buf.readInt();
                int bandCount = buf.readVarInt();
                List<ColorBand> bands = new ArrayList<>(Math.min(bandCount, 512));
                for (int b = 0; b < bandCount; b++) {
                    bands.add(new ColorBand(buf.readVarInt(), buf.readInt()));
                }
                BeaconOptics optics = new BeaconOptics(buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readVarInt());
                long ageTicks = buf.readLong();
                int pyramidLevels = buf.readVarInt();
                int radius = buf.readVarInt();
                boolean paused = buf.readBoolean();
                boolean dimensionalUnlocked = buf.readBoolean();
                int effectIndex = buf.readByte();
                String ownerGridId = buf.readUtf(128);
                double wx = buf.readDouble();
                double wy = buf.readDouble();
                double wz = buf.readDouble();
                double ux = buf.readDouble();
                double uy = buf.readDouble();
                double uz = buf.readDouble();
                BeaconVisualStyle style = BeaconVisualStyle.decode(buf);
                int inhCount = buf.readVarInt();
                List<InheritedFunnel> inherited = new ArrayList<>(Math.min(inhCount, 64));
                for (int f = 0; f < inhCount; f++) {
                    inherited.add(new InheritedFunnel(buf.readByte(), buf.readInt(), buf.readByte()));
                }
                list.add(new BeamEntry(
                    new BlockPos(x, y, z),
                    color,
                    List.copyOf(bands), optics,
                    ageTicks,
                    pyramidLevels,
                    radius,
                    paused,
                    ownerGridId,
                    wx, wy, wz,
                    ux, uy, uz,
                    style,
                    dimensionalUnlocked,
                    effectIndex,
                    List.copyOf(inherited)
                ));
            }
            return new SyncBeaconBeamsPayload(dimId, List.copyOf(list));
        }
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record ColorBand(int startRelY, int color) {
        public static final Codec<ColorBand> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("y").forGetter(ColorBand::startRelY),
            Codec.INT.fieldOf("c").forGetter(ColorBand::color)
        ).apply(instance, ColorBand::new));
    }

    /**
     * Visual descriptor for an extra funnel spell circle inherited from a sky-bridge-connected beacon.
     * {@code shape} is {@code 0..5} ({@link BeaconVisualStyle#SHAPE_CIRCLE}..{@code SHAPE_OCTAGON})
     * when the source beacon has a custom shape, or {@code -1} to inherit the viewer's default shape.
     * {@code effectIndex} is {@code 0..9} matching {@code BeaconRules.EFFECTS}, or {@code -1} for generic.
     */
    public record InheritedFunnel(int shape, int rgb, int effectIndex) {
        public InheritedFunnel {
            shape = (shape >= 0 && shape < BeaconVisualStyle.SHAPE_COUNT) ? shape : -1;
            rgb &= 0xFFFFFF;
            effectIndex = (effectIndex >= 0 && effectIndex < 10) ? effectIndex : -1;
        }

        public InheritedFunnel(int shape, int rgb) {
            this(shape, rgb, -1);
        }
    }

    public record BeamEntry(
        BlockPos pos,
        int color,
        List<ColorBand> colorBands,
        BeaconOptics optics,
        long ageTicks,
        int pyramidLevels,
        int radius,
        boolean paused,
        String ownerGridId,
        double worldX,
        double worldY,
        double worldZ,
        double upX,
        double upY,
        double upZ,
        BeaconVisualStyle visualStyle,
        boolean dimensionalUnlocked,
        int effectIndex,
        List<InheritedFunnel> inheritedFunnels
    ) {
        public BeamEntry {
            if (visualStyle == null) visualStyle = BeaconVisualStyle.DEFAULT;
            effectIndex = (effectIndex >= 0 && effectIndex < 10) ? effectIndex : -1;
            if (inheritedFunnels == null) inheritedFunnels = List.of();
        }

        public BeamEntry(
            BlockPos pos, int color, List<ColorBand> colorBands, BeaconOptics optics,
            long ageTicks, int pyramidLevels, int radius, boolean paused, String ownerGridId,
            double worldX, double worldY, double worldZ, double upX, double upY, double upZ,
            BeaconVisualStyle visualStyle, boolean dimensionalUnlocked, List<InheritedFunnel> inheritedFunnels
        ) {
            this(pos, color, colorBands, optics, ageTicks, pyramidLevels, radius, paused, ownerGridId,
                worldX, worldY, worldZ, upX, upY, upZ, visualStyle, dimensionalUnlocked, -1, inheritedFunnels);
        }

        public BeamEntry(
            BlockPos pos, int color, List<ColorBand> colorBands, BeaconOptics optics,
            long ageTicks, int pyramidLevels, int radius, boolean paused, String ownerGridId,
            double worldX, double worldY, double worldZ, double upX, double upY, double upZ,
            BeaconVisualStyle visualStyle, boolean dimensionalUnlocked
        ) {
            this(pos, color, colorBands, optics, ageTicks, pyramidLevels, radius, paused, ownerGridId,
                worldX, worldY, worldZ, upX, upY, upZ, visualStyle, dimensionalUnlocked, -1, List.of());
        }

        public BeamEntry(
            BlockPos pos, int color, List<ColorBand> colorBands, BeaconOptics optics,
            long ageTicks, int pyramidLevels, int radius, boolean paused, String ownerGridId,
            double worldX, double worldY, double worldZ, double upX, double upY, double upZ,
            BeaconVisualStyle visualStyle
        ) {
            this(pos, color, colorBands, optics, ageTicks, pyramidLevels, radius, paused, ownerGridId,
                worldX, worldY, worldZ, upX, upY, upZ, visualStyle, optics != null && optics.hasDimensionalRift(), -1, List.of());
        }

        public BeamEntry(
            BlockPos pos, int color, List<ColorBand> colorBands, BeaconOptics optics,
            long ageTicks, int pyramidLevels, int radius, boolean paused, String ownerGridId,
            double worldX, double worldY, double worldZ, double upX, double upY, double upZ
        ) {
            this(pos, color, colorBands, optics, ageTicks, pyramidLevels, radius, paused, ownerGridId,
                worldX, worldY, worldZ, upX, upY, upZ, BeaconVisualStyle.DEFAULT, optics != null && optics.hasDimensionalRift(), -1, List.of());
        }
        public Vec3 fallbackWorldBase() {
            return new Vec3(this.worldX, this.worldY, this.worldZ);
        }

        public Vec3 fallbackUpVector() {
            Vec3 v = new Vec3(this.upX, this.upY, this.upZ);
            return v.lengthSqr() > 1.0E-6 ? v.normalize() : new Vec3(0.0, 1.0, 0.0);
        }

        public int colorAtHeight(double relHeight) {
            List<ColorBand> bands = this.colorBands;
            if (bands == null || bands.isEmpty()) {
                return this.color;
            }
            int size = bands.size();
            if (size == 1) {
                ColorBand only = bands.get(0);
                return (double) only.startRelY() <= relHeight ? only.color() : -1;
            }
            int result = -1;
            for (int i = 0; i < size; i++) {
                ColorBand band = bands.get(i);
                if ((double) band.startRelY() <= relHeight) {
                    result = band.color();
                } else {
                    break;
                }
            }
            return result;
        }
    }
}
