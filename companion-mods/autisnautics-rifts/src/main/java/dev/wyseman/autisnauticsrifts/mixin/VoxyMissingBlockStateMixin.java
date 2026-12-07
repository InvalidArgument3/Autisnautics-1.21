package dev.wyseman.autisnauticsrifts.mixin;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes Voxy crashing on world load when its LMDB/SQLite cache contains block states
 * from a removed mod (e.g. cobgyms:ancient_relic).
 *
 * Voxy's Mapper$StateEntry.deserialize tries to run DataFixer.update(BLOCK_STATE, tag, 0, currentVersion)
 * before falling back to Blocks.AIR, but DataVersion 0 has no block_state schema in MC 1.21.1,
 * throwing IllegalArgumentException("Unknown type: block_state"). Catching that exception lets
 * Voxy's own removed-block recovery in Mapper.loadFromStorage run cleanly.
 */
@Mixin(targets = "me.cortex.voxy.common.world.other.Mapper$StateEntry", remap = false)
public abstract class VoxyMissingBlockStateMixin {
    @Redirect(
        method = "deserialize",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/datafixers/DataFixer;update(Lcom/mojang/datafixers/DSL$TypeReference;Lcom/mojang/serialization/Dynamic;II)Lcom/mojang/serialization/Dynamic;"
        ),
        remap = false,
        require = 0
    )
    private static <T> Dynamic<T> autisnautics$safeVoxyDataFixerUpdate(
        DataFixer fixer,
        DSL.TypeReference type,
        Dynamic<T> input,
        int version,
        int newVersion
    ) {
        try {
            return fixer.update(type, input, version, newVersion);
        } catch (Throwable ignored) {
            return input;
        }
    }
}
