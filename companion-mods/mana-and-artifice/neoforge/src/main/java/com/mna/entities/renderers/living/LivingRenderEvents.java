package com.mna.entities.renderers.living;

import com.mna.capabilities.entity.MAPFX;
import com.mna.capabilities.entity.MAPFXProvider;
import com.mna.spells.components.ComponentTrueInvisibility;
import com.mna.tools.EntityUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Post;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Pre;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME, value = Dist.CLIENT)
public class LivingRenderEvents {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    @OnlyIn(Dist.CLIENT)
    public static void onLivingRenderPre(Pre<?, ?> event) {
        if (event.getEntity() != null) {
            if (EntityUtil.shouldBeInvisible(event.getEntity())) {
                event.setCanceled(true);
            } else {
                Opt.of(MAPFXProvider.get(event.getEntity())).ifPresent(pfx -> {
                    if (pfx.getFlag(event.getEntity(), MAPFX.Flag.TRUE_INVISIBILITY) && !ComponentTrueInvisibility.IsDisabledFor(event.getEntity())) {
                        event.setCanceled(true);
                    } else if (pfx.getFlag(event.getEntity(), MAPFX.Flag.CANCEL_RENDER)) {
                        event.setCanceled(true);
                    }
                });

                try {
                    float curScale = event.getEntity().getPersistentData().getFloat("mna_entity_scale");
                    float prevScale = event.getEntity().getPersistentData().getFloat("mna_entity_scale_prev");
                    if (curScale == 0.0F || prevScale == 0.0F) {
                        curScale = 1.0F;
                        prevScale = 1.0F;
                    }

                    float partial = event.getPartialTick();
                    float scale = curScale + (curScale - prevScale) * partial;
                    event.getPoseStack().scale(scale, scale, scale);
                    if (event.getEntity().isDiscrete()) {
                        event.getPoseStack().translate(0.0, 0.125, 0.0);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    @OnlyIn(Dist.CLIENT)
    public static void onLivingRenderPost(Post<?, ?> event) {
    }
}
