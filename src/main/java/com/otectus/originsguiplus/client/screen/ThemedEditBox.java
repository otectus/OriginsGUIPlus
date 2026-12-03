package com.otectus.originsguiplus.client.screen;

import com.otectus.originsguiplus.client.theme.GuiTheme;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Unbordered {@link EditBox} whose frame is the theme's {@code field}/{@code field_focused} sprite.
 * The widget's own bounds are the text area inside the frame; clicks anywhere on the frame still
 * focus it and place the cursor.
 */
public class ThemedEditBox extends EditBox {
    private static final int PAD_X = 4;

    private final Font font;
    private final int frameX;
    private final int frameY;
    private final int frameW;
    private final int frameH;

    public ThemedEditBox(Font font, LayoutMetrics.Rect frame, Component narration) {
        super(font, frame.x + PAD_X, frame.y + (frame.h - 8) / 2, Math.max(8, frame.w - PAD_X * 2), 9, narration);
        this.font = font;
        this.frameX = frame.x;
        this.frameY = frame.y;
        this.frameW = frame.w;
        this.frameH = frame.h;
        setBordered(false);
        setTextColor(GuiTheme.get().color(ThemeColor.FIELD_TEXT));
    }

    /**
     * Placeholder text in the theme's hint colour, cut to the field: vanilla draws the hint unclipped,
     * which spills over neighbouring widgets on narrow (high GUI scale) headers.
     */
    public void setThemedHint(Component hint) {
        Component styled = hint.copy().withStyle(s -> s.withColor(GuiTheme.get().color(ThemeColor.FIELD_HINT) & 0xFFFFFF));
        int max = getInnerWidth();
        if (font.width(styled) > max) {
            String cut = font.plainSubstrByWidth(styled.getString(), Math.max(0, max - font.width("..."))) + "...";
            styled = Component.literal(cut).withStyle(styled.getStyle());
        }
        setHint(styled);
    }

    private boolean overFrame(double mx, double my) {
        return mx >= frameX && mx < frameX + frameW && my >= frameY && my < frameY + frameH;
    }

    @Override
    public boolean isMouseOver(double mx, double my) {
        return isVisible() && overFrame(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (isVisible() && overFrame(mx, my)) {
            double cx = Mth.clamp(mx, getX(), getX() + getWidth() - 1);
            double cy = Mth.clamp(my, getY(), getY() + getHeight() - 1);
            return super.mouseClicked(cx, cy, button);
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) {
            return;
        }
        GuiTheme.get().draw(g, isFocused() ? "field_focused" : "field", frameX, frameY, frameW, frameH);
        super.renderWidget(g, mouseX, mouseY, partialTick);
    }
}
