package com.mna.entities.renderers.player;

import com.mna.items.ItemInit;
import com.mna.tools.EntityUtil;
import com.mna.tools.math.MathUtils;
import com.mna.tools.render.WorldRenderUtils;
import com.mojang.math.Axis;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderPlayerEvent.Post;
import net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME, value = Dist.CLIENT)
public class PlayerRenderEvents {
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerRenderPre(Pre event) {
        if (event.getEntity().getPersistentData().getBoolean("eldrin_flight") || EntityUtil.shouldBeInvisible(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerRenderPost(Post event) {
        if (!event.getEntity().getPersistentData().getBoolean("eldrin_flight") && !EntityUtil.shouldBeInvisible(event.getEntity())) {
            Curios.findFirstCurio(event.getEntity(), ItemInit.ELDRITCH_ORB.get())
                .ifPresent(
                    t -> {
                        Vector3f translation = new Vector3f(1.0F, 2.0F, 0.0F);
                        Quaternionf rotation = Axis.YN
                            .rotation(
                                (float)(MathUtils.lerpf(event.getEntity().yHeadRotO, event.getEntity().yHeadRot, event.getPartialTick()) / 180.0F * Math.PI)
                            );
                        translation.rotate(rotation);
                        event.getPoseStack().pushPose();
                        event.getPoseStack().translate(translation.x(), translation.y(), translation.z());
                        WorldRenderUtils.renderRadiant(
                            event.getEntity(), event.getPoseStack(), event.getMultiBufferSource(), new int[]{0, 51, 102}, new int[]{179, 217, 255}, 255, 0.01F
                        );
                        event.getPoseStack().popPose();
                    }
                );
        }
    }
}
