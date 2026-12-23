package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BiFunction;

/**
 * Unsorted beacon-beam render types matching vanilla's {@code RenderType.beaconBeam}
 * shader, texture, blend, and write-mask state (preserving Iris/Complementary
 * {@code gbuffers_beaconbeam} dispatch), while disabling {@code sortOnUpload}
 * to eliminate per-frame CPU quad sorting, centroid allocations, and custom index uploads.
 */
public final class BeaconRenderTypes extends RenderType {
    private static final int OPAQUE_BUFFER_BYTES = 65536;
    private static final int TRANSLUCENT_BUFFER_BYTES = 131072;

    private static final BiFunction<ResourceLocation, Boolean, RenderType> CUSTOM = Util.memoize(
        (texture, translucent) -> createType(texture, translucent)
    );

    public static final RenderType OPAQUE = createType(BeaconRenderer.BEAM_LOCATION, false);
    public static final RenderType TRANSLUCENT = createType(BeaconRenderer.BEAM_LOCATION, true);

    private BeaconRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                              boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }

    private static RenderType createType(ResourceLocation texture, boolean translucent) {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
            .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
            .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
            .setTransparencyState(translucent ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
            .setWriteMaskState(translucent ? COLOR_WRITE : COLOR_DEPTH_WRITE)
            .createCompositeState(false);
        return RenderType.create(
            translucent ? "murllo_beacon_beam_translucent" : "murllo_beacon_beam_opaque",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            translucent ? TRANSLUCENT_BUFFER_BYTES : OPAQUE_BUFFER_BYTES,
            false,
            false,
            state
        );
    }

    public static RenderType get(ResourceLocation texture, boolean translucent) {
        if (BeaconRenderer.BEAM_LOCATION.equals(texture)) {
            return translucent ? TRANSLUCENT : OPAQUE;
        }
        return CUSTOM.apply(texture, translucent);
    }
}
