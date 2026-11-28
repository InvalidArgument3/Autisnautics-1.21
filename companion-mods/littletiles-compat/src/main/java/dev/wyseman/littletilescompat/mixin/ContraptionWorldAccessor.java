package dev.wyseman.littletilescompat.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.ContraptionWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ContraptionWorld.class)
public interface ContraptionWorldAccessor {
    @Accessor("contraption")
    Contraption littletilescompat$getContraption();
}
