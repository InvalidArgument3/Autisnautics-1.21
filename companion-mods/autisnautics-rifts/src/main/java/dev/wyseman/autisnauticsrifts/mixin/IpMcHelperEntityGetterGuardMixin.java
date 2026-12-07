package dev.wyseman.autisnauticsrifts.mixin;

import java.util.function.Function;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.LevelEntityGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.compat.sable_integration.McHelperPatchHelper;
import qouteall.imm_ptl.core.ducks.IESectionedEntityCache;
import qouteall.imm_ptl.core.mixin.common.mc_util.IELevelEntityGetterAdapter;

/**
 * Guards ip_aeronautics's McHelper.traverseEntities against synthetic Level implementations
 * whose getEntities() does not back onto LevelEntityGetterAdapter (e.g. Create Ponder's
 * PonderLevel using Catnip's DummyLevelEntityGetter).
 *
 * When a Ponder scene ticks a belt to its end, MixinBeltInventory_PortalBelts queries
 * IPPortalLookup.touching -> McHelper.findEntitiesByBox -> McHelper.traverseEntities, which
 * unwraps Sable wrappers via McHelperPatchHelper.unwrapGetter and then blindly casts the
 * result to IELevelEntityGetterAdapter, crashing the client with ClassCastException.
 */
@Mixin(value = McHelper.class, remap = false)
public abstract class IpMcHelperEntityGetterGuardMixin {
    @Inject(
        method = "traverseEntities",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static <T extends Entity, R> void autisnautics$guardUnsupportedEntityGetter(
        Class<T> entityClass,
        LevelEntityGetter<Entity> entityGetter,
        int chunkXStart,
        int chunkXEnd,
        int chunkYStart,
        int chunkYEnd,
        int chunkZStart,
        int chunkZEnd,
        Function<T, R> function,
        CallbackInfoReturnable<R> cir
    ) {
        LevelEntityGetter<?> resolved = entityGetter instanceof IELevelEntityGetterAdapter
            ? entityGetter
            : McHelperPatchHelper.unwrapGetter(entityGetter);
        if (!(resolved instanceof IELevelEntityGetterAdapter adapter)
            || !(adapter.getCache() instanceof IESectionedEntityCache<?>)) {
            cir.setReturnValue(null);
        }
    }
}
