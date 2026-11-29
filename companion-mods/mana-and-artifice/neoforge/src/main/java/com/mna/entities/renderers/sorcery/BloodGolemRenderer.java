package com.mna.entities.renderers.sorcery;

import com.mna.entities.models.BloodGolemModel;
import com.mna.entities.renderers.MAGeckoRenderer;
import com.mna.entities.summon.BloodGolem;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class BloodGolemRenderer extends MAGeckoRenderer<BloodGolem> {
    public BloodGolemRenderer(Context context) {
        super(context, new BloodGolemModel());
    }
}
