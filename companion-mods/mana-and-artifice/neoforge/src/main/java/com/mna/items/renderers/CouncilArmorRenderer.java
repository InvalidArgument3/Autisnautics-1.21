package com.mna.items.renderers;

import com.mna.items.armor.CouncilArmorItem;
import com.mna.items.armor.models.CouncilArmorModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class CouncilArmorRenderer extends GeoArmorRenderer<CouncilArmorItem> {
    public CouncilArmorRenderer() {
        super(new CouncilArmorModel());
    }

    public RenderType getRenderType(CouncilArmorItem animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
