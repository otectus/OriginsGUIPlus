package com.otectus.originsguiplus;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The built-in theme must define every sprite the screens draw, keep every UV inside its atlas,
 * and set every colour slot, so a fresh install never falls back to missing-texture art.
 */
class ThemeResourcesTest {
    private static final List<String> REQUIRED_SPRITES = List.of(
            "panel", "slot", "stage", "pedestal", "field", "field_focused", "card", "divider",
            "scroll_track", "scroll_thumb", "scroll_thumb_hover", "tile", "tile_hover", "tile_selected",
            "badge", "glyph_left", "glyph_right",
            "impact_pip_empty", "impact_pip_low", "impact_pip_medium", "impact_pip_high"
    );

    private static JsonObject loadTheme() throws Exception {
        try (InputStream in = ThemeResourcesTest.class.getResourceAsStream("/assets/originsguiplus/gui/theme.json")) {
            assertNotNull(in, "default theme.json missing");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void defaultThemeDefinesEveryDrawnSpriteWithinItsAtlas() throws Exception {
        JsonObject theme = loadTheme();
        String texture = theme.get("texture").getAsString();
        JsonArray size = theme.getAsJsonArray("texture_size");
        int texW = size.get(0).getAsInt();
        int texH = size.get(1).getAsInt();

        String path = "/assets/" + texture.replace(":", "/");
        try (InputStream png = ThemeResourcesTest.class.getResourceAsStream(path)) {
            assertNotNull(png, "atlas missing: " + path);
            BufferedImage img = ImageIO.read(png);
            assertEquals(texW, img.getWidth());
            assertEquals(texH, img.getHeight());
        }

        JsonObject sprites = theme.getAsJsonObject("sprites");
        for (String name : REQUIRED_SPRITES) {
            assertTrue(sprites.has(name), "missing sprite " + name);
        }
        for (var e : sprites.entrySet()) {
            JsonObject sprite = e.getValue().getAsJsonObject();
            JsonArray uv = sprite.getAsJsonArray("uv");
            int u = uv.get(0).getAsInt();
            int v = uv.get(1).getAsInt();
            int w = uv.get(2).getAsInt();
            int h = uv.get(3).getAsInt();
            int border = sprite.get("border").getAsInt();
            assertTrue(w > 0 && h > 0 && u >= 0 && v >= 0 && u + w <= 256 && v + h <= 256, "uv out of range: " + e.getKey());
            assertTrue(border * 2 <= w && border * 2 <= h, "border larger than sprite: " + e.getKey());
        }
    }

    @Test
    void defaultThemeSetsEveryColourSlot() throws Exception {
        JsonObject colors = loadTheme().getAsJsonObject("colors");
        for (ThemeColor color : ThemeColor.values()) {
            assertTrue(colors.has(color.key()), "missing colour " + color.key());
            assertTrue(colors.get(color.key()).getAsString().matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?"), color.key());
        }
    }
}
