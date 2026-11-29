package com.mna.entities.renderers.faction;

import com.mna.capabilities.entity.MAPFX;
import com.mna.capabilities.entity.MAPFXProvider;
import com.mna.entities.boss.WitherLich;
import com.mna.entities.models.boss.LichModel;
import com.mna.entities.renderers.MAGeckoRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import com.mna.port.capabilities.Opt;

public class LichRenderer extends MAGeckoRenderer<WitherLich> {
    public LichRenderer(Context context) {
        super(context, new LichModel());
    }

    public boolean shouldRender(WitherLich pLivingEntity, Frustum pCamera, double pCamX, double pCamY, double pCamZ) {
        Opt<MAPFX> pfxCap = Opt.of(MAPFXProvider.get(pLivingEntity));
        return pfxCap.isPresent() && pfxCap.resolve().get().getFlag(pLivingEntity, MAPFX.Flag.MIST_FORM)
            ? false
            : super.shouldRender(pLivingEntity, pCamera, pCamX, pCamY, pCamZ);
    }
}
