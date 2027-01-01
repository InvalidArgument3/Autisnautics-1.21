package dev.wyseman.packfixes.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Camera.class)
public interface CameraRotationAccessor {
    @Accessor("xRot")
    void packfixes$setXRot(float xRot);

    @Accessor("yRot")
    void packfixes$setYRot(float yRot);
}
