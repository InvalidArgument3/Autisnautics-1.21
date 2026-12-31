package dev.wyseman.packfixes.mixin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.li64.tide.data.informational.FishingInfoManager", remap = false)
abstract class FishFinderMixin {
    @Unique
    private static boolean packfixes$tideLookupDone;
    @Unique
    private static Class<?> packfixes$containerClass;
    @Unique
    private static Method packfixes$getContained;

    @Unique
    private static void packfixes$initTideLookup() {
        if (packfixes$tideLookupDone) return;
        packfixes$tideLookupDone = true;
        try {
            packfixes$containerClass = Class.forName("com.li64.tide.registries.items.InfoItemContainer");
            packfixes$getContained = packfixes$containerClass.getMethod("getContainedInfoItems");
        } catch (ReflectiveOperationException ignored) {
            packfixes$containerClass = null;
            packfixes$getContained = null;
        }
    }

    // Tide 2.1.1's CuriosCompat adds InfoItemContainer items (e.g. fish_finder) directly
    // instead of expanding them via FishingInfoManager#addInfoItem, so expand any left over.
    @Inject(method = "getActiveInformationalItems", at = @At("RETURN"), cancellable = true)
    private static void packfixes$expandContainers(CallbackInfoReturnable<List<Item>> cir) {
        List<Item> items = cir.getReturnValue();
        if (items == null || items.isEmpty()) return;
        packfixes$initTideLookup();
        if (packfixes$containerClass == null || packfixes$getContained == null) return;

        boolean found = false;
        for (Item item : items) {
            if (packfixes$containerClass.isInstance(item)) {
                found = true;
                break;
            }
        }
        if (!found) return;

        ArrayList<Item> expanded = new ArrayList<>(items.size());
        for (Item item : items) {
            packfixes$addExpanded(expanded, item, 0);
        }
        cir.setReturnValue(expanded);
    }

    @Unique
    private static void packfixes$addExpanded(ArrayList<Item> out, Item item, int depth) {
        if (depth < 4 && packfixes$containerClass.isInstance(item)) {
            try {
                Object contained = packfixes$getContained.invoke(item);
                if (contained instanceof List<?> list) {
                    for (Object entry : list) {
                        if (entry instanceof Item child) {
                            packfixes$addExpanded(out, child, depth + 1);
                        }
                    }
                    return;
                }
            } catch (ReflectiveOperationException ignored) {
                return;
            }
        }
        if (!out.contains(item)) {
            out.add(item);
        }
    }
}
