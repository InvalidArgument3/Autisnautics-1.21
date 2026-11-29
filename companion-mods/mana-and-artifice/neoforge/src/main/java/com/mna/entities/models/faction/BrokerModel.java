package com.mna.entities.models.faction;

import com.mna.api.tools.RLoc;
import com.mna.entities.faction.Broker;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class BrokerModel extends GeoModel<Broker> {
    private static final ResourceLocation modelFile = RLoc.create("geo/the_broker.geo.json");
    private static final ResourceLocation animFile = RLoc.create("animations/the_broker.anim.json");
    private static final ResourceLocation texFile = RLoc.create("textures/entity/the_broker.png");

    public ResourceLocation getAnimationResource(Broker arg0) {
        return animFile;
    }

    public ResourceLocation getModelResource(Broker arg0) {
        return modelFile;
    }

    public ResourceLocation getTextureResource(Broker arg0) {
        return texFile;
    }

    public void setCustomAnimations(Broker animatable, long instanceId, AnimationState<Broker> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        GeoBone head = this.getAnimationProcessor().getBone("head");
        float f = Mth.rotLerp(animationState.getPartialTick(), animatable.yBodyRotO, animatable.yBodyRot);
        float f1 = Mth.rotLerp(animationState.getPartialTick(), animatable.yHeadRotO, animatable.yHeadRot);
        float f2 = f1 - f;
        float f6 = Mth.lerp(animationState.getPartialTick(), animatable.xRotO, animatable.getXRot());
        head.setRotY((float)((360.0F - f2) * Math.PI / 180.0));
        head.setRotX((float)(f6 * Math.PI / 180.0));
    }
}
