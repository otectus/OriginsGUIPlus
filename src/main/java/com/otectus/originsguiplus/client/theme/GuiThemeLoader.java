package com.otectus.originsguiplus.client.theme;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.originsguiplus.OriginsGuiPlusMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.fml.ModList;

import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Builds the active {@link GuiTheme} from every {@code originsguiplus:gui/theme.json} in the resource stack.
 * <p>
 * Layers are applied lowest priority first, so a resource pack (or KubeJS {@code kubejs/assets}) only needs
 * to list the sprites and colours it changes. A layer may declare {@code "conditions"}; it is skipped unless
 * every listed resource pack id is enabled ({@code packs_enabled}) and every listed mod is loaded
 * ({@code mods_loaded}). Sprites inherit the layer's {@code texture}/{@code texture_size} unless they set
 * their own, so a pack's sprites never pick up another layer's atlas by accident.
 */
public final class GuiThemeLoader extends SimplePreparableReloadListener<GuiTheme> {
    public static final ResourceLocation THEME_LOCATION = new ResourceLocation(OriginsGuiPlusMod.MOD_ID, "gui/theme.json");

    @Override
    protected GuiTheme prepare(ResourceManager manager, ProfilerFiller profiler) {
        Set<String> enabledPacks = manager.listPacks().map(PackResources::packId).collect(Collectors.toSet());
        Map<String, GuiTheme.Sprite> sprites = new HashMap<>();
        Map<String, Integer> colors = new HashMap<>();
        boolean textShadow = false;
        boolean stageTextShadow = true;

        List<Resource> stack = manager.getResourceStack(THEME_LOCATION);
        for (Resource resource : stack) {
            try (Reader reader = resource.openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                if (!conditionsPass(root, enabledPacks)) {
                    continue;
                }
                ResourceLocation layerTexture = root.has("texture")
                        ? new ResourceLocation(root.get("texture").getAsString())
                        : null;
                int[] layerSize = readSize(root, 256, 256);
                if (root.has("sprites")) {
                    for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("sprites").entrySet()) {
                        GuiTheme.Sprite sprite = parseSprite(e.getValue().getAsJsonObject(), layerTexture, layerSize);
                        if (sprite != null) {
                            sprites.put(e.getKey(), sprite);
                        } else {
                            sprites.remove(e.getKey());
                        }
                    }
                }
                if (root.has("colors")) {
                    for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("colors").entrySet()) {
                        Integer color = parseColor(e.getValue().getAsString());
                        if (color != null) {
                            colors.put(e.getKey(), color);
                        }
                    }
                }
                if (root.has("text_shadow")) {
                    textShadow = root.get("text_shadow").getAsBoolean();
                }
                if (root.has("stage_text_shadow")) {
                    stageTextShadow = root.get("stage_text_shadow").getAsBoolean();
                }
            } catch (Exception ex) {
                OriginsGuiPlusMod.LOGGER.error("Skipping malformed Origins GUI+ theme layer from pack '{}': {}",
                        resource.sourcePackId(), ex.toString());
            }
        }
        return new GuiTheme(sprites, colors, textShadow, stageTextShadow);
    }

    @Override
    protected void apply(GuiTheme theme, ResourceManager manager, ProfilerFiller profiler) {
        GuiTheme.set(theme);
    }

    private static boolean conditionsPass(JsonObject root, Set<String> enabledPacks) {
        if (!root.has("conditions")) {
            return true;
        }
        JsonObject conditions = root.getAsJsonObject("conditions");
        if (conditions.has("packs_enabled")) {
            for (JsonElement pack : conditions.getAsJsonArray("packs_enabled")) {
                if (!enabledPacks.contains(pack.getAsString())) {
                    return false;
                }
            }
        }
        if (conditions.has("mods_loaded")) {
            for (JsonElement mod : conditions.getAsJsonArray("mods_loaded")) {
                if (!ModList.get().isLoaded(mod.getAsString())) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Returns null for {@code {"remove": true}} so a pack can drop an inherited sprite. */
    private static GuiTheme.Sprite parseSprite(JsonObject json, ResourceLocation layerTexture, int[] layerSize) {
        if (json.has("remove") && json.get("remove").getAsBoolean()) {
            return null;
        }
        ResourceLocation texture = json.has("texture") ? new ResourceLocation(json.get("texture").getAsString()) : layerTexture;
        if (texture == null) {
            throw new IllegalArgumentException("sprite has no texture and its layer sets none");
        }
        int[] size = json.has("texture_size") ? readSize(json, 256, 256)
                : (json.has("texture") ? new int[]{256, 256} : layerSize);
        JsonArray uv = json.getAsJsonArray("uv");
        int u = uv.get(0).getAsInt();
        int v = uv.get(1).getAsInt();
        int w = uv.get(2).getAsInt();
        int h = uv.get(3).getAsInt();
        int l = 0;
        int t = 0;
        int r = 0;
        int b = 0;
        if (json.has("border")) {
            JsonElement border = json.get("border");
            if (border.isJsonArray()) {
                JsonArray arr = border.getAsJsonArray();
                l = arr.get(0).getAsInt();
                t = arr.get(1).getAsInt();
                r = arr.get(2).getAsInt();
                b = arr.get(3).getAsInt();
            } else {
                l = t = r = b = border.getAsInt();
            }
        }
        if (w <= 0 || h <= 0 || l + r > w || t + b > h) {
            throw new IllegalArgumentException("invalid uv/border for sprite on " + texture);
        }
        boolean tile = json.has("tile") && json.get("tile").getAsBoolean();
        return new GuiTheme.Sprite(texture, size[0], size[1], u, v, w, h, l, t, r, b, tile);
    }

    private static int[] readSize(JsonObject json, int defW, int defH) {
        if (!json.has("texture_size")) {
            return new int[]{defW, defH};
        }
        JsonArray arr = json.getAsJsonArray("texture_size");
        return new int[]{arr.get(0).getAsInt(), arr.get(1).getAsInt()};
    }

    static Integer parseColor(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("#")) {
            s = s.substring(1);
        } else if (s.startsWith("0x")) {
            s = s.substring(2);
        }
        try {
            if (s.length() == 6) {
                return 0xFF000000 | Integer.parseInt(s, 16);
            }
            if (s.length() == 8) {
                return (int) Long.parseLong(s, 16);
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }
}
