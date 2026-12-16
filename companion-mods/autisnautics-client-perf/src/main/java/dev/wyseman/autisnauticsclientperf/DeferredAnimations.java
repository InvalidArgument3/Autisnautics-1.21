package dev.wyseman.autisnauticsclientperf;

import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimation;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationGroup;
import com.google.gson.Gson;

import java.util.AbstractMap;
import java.util.Map;
import java.util.Set;

/** A per-resource snapshot. No open pack handles or global cache survive reload. */
public final class DeferredAnimations extends AbstractMap<String, BedrockAnimation> {
    private final Gson gson;
    private String source;
    private Map<String, BedrockAnimation> parsed;

    public DeferredAnimations(Gson gson, String source) {
        this.gson = gson;
        this.source = source;
    }

    private synchronized Map<String, BedrockAnimation> animations() {
        if (parsed == null) {
            var group = gson.fromJson(source, BedrockAnimationGroup.class);
            var entries = group.getAnimations();
            entries.forEach((name, animation) -> animation.setName(name));
            parsed = entries;
            source = null;
        }
        return parsed;
    }

    @Override
    public BedrockAnimation get(Object key) {
        return animations().get(key);
    }

    @Override
    public Set<Entry<String, BedrockAnimation>> entrySet() {
        return animations().entrySet();
    }
}
