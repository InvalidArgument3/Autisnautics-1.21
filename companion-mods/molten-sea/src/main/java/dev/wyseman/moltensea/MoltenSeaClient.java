package dev.wyseman.moltensea;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

public final class MoltenSeaClient {
    private static final float MOLTEN_RED = 0.45F;
    private static final float MOLTEN_GREEN = 0.04F;
    private static final float MOLTEN_BLUE = 0.01F;

    private MoltenSeaClient() {}

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        Camera camera = event.getCamera();
        Entity entity = camera.getEntity();
        if (entity == null || !(entity.level() instanceof Level level)) {
            return;
        }
        boolean sealed = Config.deepSeas()
            && (DeepSeasBridge.sealed(level, entity.getEyePosition()) || DeepSeasBridge.sealed(level, entity.position()));
        if (!isCameraInMoltenSea(level, camera, entity, sealed)) {
            return;
        }
        if (sealed) {
            event.setNearPlaneDistance(4.0F);
            event.setFarPlaneDistance(20.0F);
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
            return;
        }
        if (entity.isSpectator()) {
            event.setNearPlaneDistance(-8.0F);
            event.setFarPlaneDistance(event.getFarPlaneDistance() * 0.5F);
        } else if (entity instanceof LivingEntity living && living.hasEffect(MobEffects.FIRE_RESISTANCE)) {
            event.setNearPlaneDistance(-4.0F);
            event.setFarPlaneDistance(10.0F);
        } else {
            event.setNearPlaneDistance(-8.0F);
            event.setFarPlaneDistance(6.0F);
        }
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Camera camera = event.getCamera();
        Entity entity = camera.getEntity();
        if (entity == null || !(entity.level() instanceof Level level)) {
            return;
        }
        boolean sealed = Config.deepSeas()
            && (DeepSeasBridge.sealed(level, entity.getEyePosition()) || DeepSeasBridge.sealed(level, entity.position()));
        if (!isCameraInMoltenSea(level, camera, entity, sealed)) {
            return;
        }
        event.setRed(MOLTEN_RED);
        event.setGreen(MOLTEN_GREEN);
        event.setBlue(MOLTEN_BLUE);
    }

    private static boolean isCameraInMoltenSea(Level level, Camera camera, Entity entity, boolean sealed) {
        Vec3 camPos = camera.getPosition();
        BlockPos at = BlockPos.containing(camPos);
        FluidState state = sealed ? DeepSeasBridge.realFluid(level, at) : level.getFluidState(at);
        if (MoltenFluids.isSea(state.getType())) {
            if (sealed || camPos.y <= at.getY() + state.getHeight(level, at)) {
                return true;
            }
        }
        return MoltenFluids.isSeaType(entity.getEyeInFluidType());
    }
}
