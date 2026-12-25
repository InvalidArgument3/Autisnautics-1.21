package dev.wyseman.portalmountfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.wyseman.portalmountfix.SeatOffset;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import qouteall.imm_ptl.core.teleportation.ClientTeleportationManager;
import qouteall.imm_ptl.core.teleportation.TeleportationUtil;

@Mixin(value = ClientTeleportationManager.class, remap = false)
public abstract class ClientTeleportationManagerMixin {
    @WrapMethod(method = "teleportPlayer")
    private static void portalmountfix$transfer(TeleportationUtil.Teleportation teleportation, float partialTicks,
                                                Operation<Void> original) {
        SeatOffset.during(Minecraft.getInstance().player, () -> original.call(teleportation, partialTicks));
    }

    @WrapMethod(method = "forceTeleportPlayer")
    private static void portalmountfix$rescue(ResourceKey<Level> dimension, Vec3 pos, Operation<Void> original) {
        SeatOffset.during(Minecraft.getInstance().player, () -> original.call(dimension, pos));
    }
}
