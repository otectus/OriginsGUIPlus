package com.otectus.originsguiplus.client.theme;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Immutable, resource-pack-driven GUI theme: named nine-slice sprites plus text colours.
 * <p>
 * Loaded from every {@code assets/originsguiplus/gui/theme.json} in the resource stack by
 * {@link GuiThemeLoader}; higher-priority packs override individual sprites and colours.
 */
public final class GuiTheme {
    /** Sprite names that may fall back to a more generic sprite when a pack omits them. */
    private static final Map<String, String> ALIASES = Map.of(
            "header", "panel",
            "details", "panel",
            "dock", "panel",
            "card", "slot",
            "tile", "slot",
            "tile_hover", "tile",
            "scroll_track", "slot",
            "scroll_thumb_hover", "scroll_thumb",
            "field_focused", "field"
    );

    public record Sprite(
            ResourceLocation texture,
            int textureWidth,
            int textureHeight,
            int u,
            int v,
            int width,
            int height,
            int borderLeft,
            int borderTop,
            int borderRight,
            int borderBottom,
            boolean tile
    ) {}

    private static volatile GuiTheme current = new GuiTheme(Map.of(), Map.of(), false, true);

    private final Map<String, Sprite> sprites;
    private final Map<String, Integer> colors;
    private final boolean textShadow;
    private final boolean stageTextShadow;

    GuiTheme(Map<String, Sprite> sprites, Map<String, Integer> colors, boolean textShadow, boolean stageTextShadow) {
        this.sprites = Map.copyOf(sprites);
        this.colors = Map.copyOf(colors);
        this.textShadow = textShadow;
        this.stageTextShadow = stageTextShadow;
    }

    public static GuiTheme get() {
        return current;
    }

    static void set(GuiTheme theme) {
        current = theme;
    }

    public boolean textShadow() {
        return textShadow;
    }

    public boolean stageTextShadow() {
        return stageTextShadow;
    }

    public int color(ThemeColor key) {
        Integer value = colors.get(key.key());
        return value != null ? value : key.fallback();
    }

    @Nullable
    public Sprite sprite(String name) {
        String key = name;
        for (int depth = 0; depth < 4 && key != null; depth++) {
            Sprite sprite = sprites.get(key);
            if (sprite != null) {
                return sprite;
            }
            key = ALIASES.get(key);
        }
        return null;
    }

    public boolean has(String name) {
        return sprite(name) != null;
    }

    /**
     * Draws a sprite into the rectangle. Corners keep their size (shrunk proportionally when the
     * target is smaller than both borders); edges and centre stretch, or repeat when {@code tile}.
     *
     * @return false when the theme has no such sprite (the caller may draw nothing)
     */
    public boolean draw(GuiGraphics g, String name, int x, int y, int w, int h) {
        Sprite s = sprite(name);
        if (s == null || w <= 0 || h <= 0) {
            return false;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int bl = s.borderLeft();
        int br = s.borderRight();
        int bt = s.borderTop();
        int bb = s.borderBottom();
        if (bl + br > w) {
            int total = Math.max(1, bl + br);
            bl = w * bl / total;
            br = w - bl;
        }
        if (bt + bb > h) {
            int total = Math.max(1, bt + bb);
            bt = h * bt / total;
            bb = h - bt;
        }
        int srcBl = Math.min(bl, s.borderLeft());
        int srcBr = Math.min(br, s.borderRight());
        int srcBt = Math.min(bt, s.borderTop());
        int srcBb = Math.min(bb, s.borderBottom());
        int midW = w - bl - br;
        int midH = h - bt - bb;
        int srcMidW = s.width() - s.borderLeft() - s.borderRight();
        int srcMidH = s.height() - s.borderTop() - s.borderBottom();

        int[] dx = {x, x + bl, x + w - br};
        int[] dw = {bl, midW, br};
        int[] su = {s.u(), s.u() + s.borderLeft(), s.u() + s.width() - srcBr};
        int[] sw = {srcBl, srcMidW, srcBr};
        int[] dy = {y, y + bt, y + h - bb};
        int[] dh = {bt, midH, bb};
        int[] sv = {s.v(), s.v() + s.borderTop(), s.v() + s.height() - srcBb};
        int[] sh = {srcBt, srcMidH, srcBb};

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (dw[col] <= 0 || dh[row] <= 0 || sw[col] <= 0 || sh[row] <= 0) {
                    continue;
                }
                boolean stretchX = col == 1;
                boolean stretchY = row == 1;
                if (s.tile() && (stretchX || stretchY)) {
                    g.blitRepeating(s.texture(), dx[col], dy[row], dw[col], dh[row],
                            su[col], sv[row], sw[col], sh[row], s.textureWidth(), s.textureHeight());
                } else {
                    g.blit(s.texture(), dx[col], dy[row], dw[col], dh[row],
                            su[col], sv[row], sw[col], sh[row], s.textureWidth(), s.textureHeight());
                }
            }
        }
        RenderSystem.disableBlend();
        return true;
    }

    /** Draws a sprite at its natural size, tinted (used for glyphs and impact pips). */
    public boolean drawNatural(GuiGraphics g, String name, int x, int y, float r, float gr, float b, float a) {
        Sprite s = sprite(name);
        if (s == null) {
            return false;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(r, gr, b, a);
        g.blit(s.texture(), x, y, s.width(), s.height(), s.u(), s.v(), s.width(), s.height(), s.textureWidth(), s.textureHeight());
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        return true;
    }

    public int spriteWidth(String name, int fallback) {
        Sprite s = sprite(name);
        return s != null ? s.width() : fallback;
    }

    public int spriteHeight(String name, int fallback) {
        Sprite s = sprite(name);
        return s != null ? s.height() : fallback;
    }
}
