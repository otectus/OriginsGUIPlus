package com.otectus.originsguiplus.client.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.originsguiplus.OriginsGuiPlusMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Explicit origin → Townstead Root preview mappings from {@code assets/<namespace>/originsguiplus/preview_roots.json}:
 * <pre>{"roots": {"mypack:family_elven": "mypack:high_elf", "mypack:some_class": null}}</pre>
 * A {@code null} value keeps the player's own look for that origin. Higher-priority packs win per origin.
 */
public final class PreviewRootMappings extends SimplePreparableReloadListener<Map<ResourceLocation, PreviewRootMappings.Mapping>> {
    public record Mapping(@Nullable String rootId) {}

    private static final String PATH = "originsguiplus/preview_roots.json";
    private static volatile Map<ResourceLocation, Mapping> mappings = Map.of();

    @Nullable
    public static Mapping lookup(ResourceLocation originId) {
        return mappings.get(originId);
    }

    @Override
    protected Map<ResourceLocation, Mapping> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Mapping> out = new HashMap<>();
        for (String namespace : manager.getNamespaces()) {
            ResourceLocation location = ResourceLocation.tryBuild(namespace, PATH);
            if (location == null) {
                continue;
            }
            for (Resource resource : manager.getResourceStack(location)) {
                try (Reader reader = resource.openAsReader()) {
                    JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                    if (!root.has("roots")) {
                        continue;
                    }
                    for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("roots").entrySet()) {
                        ResourceLocation origin = ResourceLocation.tryParse(e.getKey());
                        if (origin == null) {
                            continue;
                        }
                        JsonElement value = e.getValue();
                        String rootId = value == null || value.isJsonNull() ? null : value.getAsString();
                        out.put(origin, new Mapping(rootId == null || rootId.isEmpty() ? null : rootId));
                    }
                } catch (Exception ex) {
                    OriginsGuiPlusMod.LOGGER.error("Skipping malformed {} in pack '{}': {}", location, resource.sourcePackId(), ex.toString());
                }
            }
        }
        return out;
    }

    @Override
    protected void apply(Map<ResourceLocation, Mapping> loaded, ResourceManager manager, ProfilerFiller profiler) {
        mappings = Map.copyOf(loaded);
    }
}
