package com.otectus.originsguiplus.client.screen;

import com.otectus.originsguiplus.client.theme.GuiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Vanilla {@link Button} (so resource packs restyle its frame through widgets.png) that shows a themed
 * glyph sprite instead of a text label. The narration message stays a readable label.
 */
public class GlyphButton extends Button {
    private final String glyphSprite;

    public GlyphButton(int x, int y, int w, int h, String glyphSprite, Component narration, OnPress onPress) {
        super(x, y, w, h, narration, onPress, DEFAULT_NARRATION);
        this.glyphSprite = glyphSprite;
    }

    @Override
    public void renderString(GuiGraphics g, Font font, int color) {
        GuiTheme theme = GuiTheme.get();
        int gw = theme.spriteWidth(glyphSprite, 0);
        int gh = theme.spriteHeight(glyphSprite, 0);
        if (gw <= 0 || gh <= 0) {
            super.renderString(g, font, color);
            return;
        }
        float a = ((color >>> 24) & 255) / 255.0F;
        float r = ((color >> 16) & 255) / 255.0F;
        float gr = ((color >> 8) & 255) / 255.0F;
        float b = (color & 255) / 255.0F;
        int gx = getX() + (getWidth() - gw) / 2;
        int gy = getY() + (getHeight() - gh) / 2;
        theme.drawNatural(g, glyphSprite, gx, gy, r, gr, b, a <= 0.0F ? 1.0F : a);
    }
}
