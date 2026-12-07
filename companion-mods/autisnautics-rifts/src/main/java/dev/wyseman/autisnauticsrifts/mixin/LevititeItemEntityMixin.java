package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the client-side KubeJS EntityTickEvent.Pre listener in autisnautics_levitite.js.
 * Strips aeronautics:levitating from dropped levitite ItemEntities before ItemEntity.tick()
 * runs, using cached identity checks in pure Java instead of invoking Rhino on every entity.
 */
@Mixin(ItemEntity.class)
public abstract class LevititeItemEntityMixin {
    @Unique
    private static boolean autis$resolved = false;
    @Unique
    private static DataComponentType<?> autis$levitatingType = null;
    @Unique
    private static Item autis$levitite = null;
    @Unique
    private static Item autis$pearlescentLevitite = null;

    @Inject(method = "tick", at = @At("HEAD"))
    private void autisnautics$stripLevititeClient(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!self.level().isClientSide()) {
            return;
        }
        if (!autis$resolved) {
            autis$levitatingType = BuiltInRegistries.DATA_COMPONENT_TYPE.get(
                ResourceLocation.fromNamespaceAndPath("aeronautics", "levitating")
            );
            autis$levitite = BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("aeronautics", "levitite")
            );
            autis$pearlescentLevitite = BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("aeronautics", "pearlescent_levitite")
            );
            autis$resolved = true;
        }
        if (autis$levitatingType == null) {
            return;
        }
        ItemStack stack = self.getItem();
        if (stack.isEmpty()) {
            return;
        }
        Item item = stack.getItem();
        if ((item == autis$levitite || item == autis$pearlescentLevitite) && stack.has(autis$levitatingType)) {
            stack.remove(autis$levitatingType);
        }
    }
}
