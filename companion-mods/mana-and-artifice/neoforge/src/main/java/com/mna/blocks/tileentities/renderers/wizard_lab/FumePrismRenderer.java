package com.mna.blocks.tileentities.renderers.wizard_lab;

import com.mna.blocks.tileentities.renderers.models.FumePrismModel;
import com.mna.blocks.tileentities.wizard_lab.FumePrismTile;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class FumePrismRenderer extends GeoBlockRenderer<FumePrismTile> {
    public FumePrismRenderer(Context context) {
        super(new FumePrismModel());
    }
}
