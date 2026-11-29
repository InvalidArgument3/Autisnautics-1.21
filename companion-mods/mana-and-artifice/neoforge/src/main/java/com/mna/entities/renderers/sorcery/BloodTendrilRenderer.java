package com.mna.entities.renderers.sorcery;

import com.mna.entities.models.BloodTendrilModel;
import com.mna.entities.renderers.MAGeckoRenderer;
import com.mna.entities.summon.BloodTendril;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class BloodTendrilRenderer extends MAGeckoRenderer<BloodTendril> {
    public BloodTendrilRenderer(Context context) {
        super(context, new BloodTendrilModel());
    }
}
