package dev.wyseman.autisnauticsclientperf.mixin;

import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationGroup;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationRepository;
import com.google.gson.Gson;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.wyseman.autisnauticsclientperf.DeferredAnimations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Map;

@Mixin(value = BedrockAnimationRepository.class, remap = false)
public abstract class AnimationRepositoryMixin {
    // Let Cobblemon validate every animation and count entries on the original group.
    // Only the private repository's stored value changes.
    @WrapOperation(method = "loadAnimations", at = @At(value = "INVOKE",
            target = "Lcom/google/gson/Gson;fromJson(Ljava/io/Reader;Ljava/lang/Class;)Ljava/lang/Object;"))
    private Object autis$capture(Gson gson, Reader reader, Class<?> type, Operation<Object> original,
                                 @Share("snapshot") LocalRef<DeferredAnimations> snapshot) throws IOException {
        snapshot.set(null);
        if (type != BedrockAnimationGroup.class) return original.call(gson, reader, type);
        var writer = new StringWriter();
        reader.transferTo(writer);
        String json = writer.toString();
        Object group = original.call(gson, new StringReader(json), type);
        snapshot.set(new DeferredAnimations(gson, json));
        return group;
    }

    @WrapOperation(method = "loadAnimations", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object autis$store(Map<?, ?> groups, Object key, Object value, Operation<Object> original,
                               @Share("snapshot") LocalRef<DeferredAnimations> snapshot) {
        var deferred = snapshot.get();
        snapshot.set(null);
        if (deferred != null && value instanceof BedrockAnimationGroup group) {
            value = new BedrockAnimationGroup(group.getFormatVersion(), deferred);
        }
        return original.call(groups, key, value);
    }
}
