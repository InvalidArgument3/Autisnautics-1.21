package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.server.commands.data.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the private {@code entity} field on {@link EntityDataAccessor} so
 * {@link DataCommandsEntityPosFastPathMixin} can read Pos/Motion/Rotation
 * without full entity NBT serialization.
 */
@Mixin(EntityDataAccessor.class)
public interface EntityDataAccessorAccessor {
    @Accessor("entity")
    Entity autisnautics$getEntity();
}
