package dev.wyseman.portallinker.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.wyseman.portallinker.Links;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;

@Mixin(value = ServerTeleportationManager.class, remap = false)
public abstract class ShipPortalExitMixin {
    // IP offsets regular entities by 0.05 along their incoming direction. A rotated exit
    // can put that point behind its opposite face and immediately send the entity back.
    @ModifyReturnValue(method = "getRegularEntityTeleportedEyePos", at = @At("RETURN"))
    private static Vec3 portalLinker$clearExit(Vec3 position, Entity entity, Portal portal) {
        if (!(portal instanceof GeneralBreakablePortal face && portal.level() instanceof ServerLevel level)) return position;
        var link = Links.get(level.getServer()).linkFor(face);
        if (link == null || !link.mounted() || !link.owns(face)) return position;
        Vec3 outward = portal.getContentDirection();
        double clearance = position.subtract(portal.getDestPos()).dot(outward);
        return clearance < 0.05 ? position.add(outward.scale(0.05 - clearance)) : position;
    }
}
