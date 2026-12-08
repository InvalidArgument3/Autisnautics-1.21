package dev.wyseman.autisnauticsrifts.mixin;

import java.lang.reflect.Field;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Short-circuits Undergarden's {@code UthericInfectionEvents.tickUthericInfection}
 * for uninfected living entities outside the Undergarden dimension.
 *
 * <p>Without this guard, Undergarden calls {@code level.getBiome(entity.blockPosition())}
 * and initializes the infection attachment every 20 ticks on every living mob in Overworld,
 * Deepsea, Cave, etc. (~0.72% Server thread + extra chunk/biome lookups). Entities that
 * already carry Utheric Infection data (e.g. after leaving Undergarden) still tick normally.
 */
@Mixin(targets = "quek.undergarden.event.UthericInfectionEvents", remap = false)
public abstract class UndergardenInfectionDimensionGuardMixin {

    @Unique
    private static volatile boolean autisnautics$resolved = false;

    @Unique
    private static AttachmentType<?> autisnautics$infectionAttachment = null;

    @Inject(
        method = "tickUthericInfection(Lnet/neoforged/neoforge/event/tick/EntityTickEvent$Pre;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static void autisnautics$skipUninfectedOutsideUndergarden(
        EntityTickEvent.Pre event,
        CallbackInfo ci
    ) {
        Entity entity = event.getEntity();
        if (!(entity instanceof LivingEntity living)) {
            ci.cancel();
            return;
        }
        if ((living.tickCount % 20) != 0 || living.level().isClientSide()) {
            ci.cancel();
            return;
        }
        if ("undergarden".equals(living.level().dimension().location().getNamespace())) {
            return;
        }
        AttachmentType<?> attachment = autisnautics$getInfectionAttachment();
        if (attachment != null && !living.hasData(attachment)) {
            ci.cancel();
        }
    }

    @Unique
    private static AttachmentType<?> autisnautics$getInfectionAttachment() {
        if (!autisnautics$resolved) {
            synchronized (UndergardenInfectionDimensionGuardMixin.class) {
                if (!autisnautics$resolved) {
                    try {
                        Class<?> cls = Class.forName("quek.undergarden.registry.UGAttachments");
                        Field f = cls.getField("UTHERIC_INFECTION");
                        Object holder = f.get(null);
                        if (holder instanceof Supplier<?> sup) {
                            Object val = sup.get();
                            if (val instanceof AttachmentType<?> at) {
                                autisnautics$infectionAttachment = at;
                            }
                        }
                    } catch (Throwable ignored) {
                        autisnautics$infectionAttachment = null;
                    } finally {
                        autisnautics$resolved = true;
                    }
                }
            }
        }
        return autisnautics$infectionAttachment;
    }
}
