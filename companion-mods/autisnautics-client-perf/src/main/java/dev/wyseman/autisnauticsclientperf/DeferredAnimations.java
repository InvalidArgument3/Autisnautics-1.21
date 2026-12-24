package dev.wyseman.autisnauticsclientperf;

import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimation;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationGroup;
import com.google.gson.Gson;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * A per-resource snapshot storing the animation JSON gzip-compressed until first access.
 * No open pack handles or global cache survive reload.
 */
public final class DeferredAnimations extends AbstractMap<String, BedrockAnimation> {
    private final Gson gson;
    private byte[] compressedSource;
    private Map<String, BedrockAnimation> parsed;

    public DeferredAnimations(Gson gson, String source) {
        this.gson = gson;
        this.compressedSource = compress(source);
    }

    private static byte[] compress(String text) {
        byte[] raw = text.getBytes(StandardCharsets.UTF_8);
        try (var baos = new ByteArrayOutputStream(Math.max(128, raw.length / 6));
             var gz = new GZIPOutputStream(baos)) {
            gz.write(raw);
            gz.finish();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to compress deferred animation source", e);
        }
    }

    private static String decompress(byte[] compressed) {
        try (var gz = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            return new String(gz.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to decompress deferred animation source", e);
        }
    }

    private synchronized Map<String, BedrockAnimation> animations() {
        if (parsed == null) {
            var json = decompress(compressedSource);
            var group = gson.fromJson(json, BedrockAnimationGroup.class);
            var entries = group.getAnimations();
            entries.forEach((name, animation) -> animation.setName(name));
            parsed = entries;
            compressedSource = null;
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
