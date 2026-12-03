package com.otectus.originsguiplus.client.screen;

import com.otectus.originsguiplus.client.theme.GuiTheme;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import com.otectus.originsguiplus.mixin.GuiGraphicsAccessor;
import io.github.apace100.origins.origin.Impact;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared theme-driven drawing helpers plus safe icon/tooltip utilities.
 * All surfaces come from {@link GuiTheme} sprites; nothing here paints hard-coded fills.
 */
public final class GuiRenderUtils {
    public static final int IMPACT_PIP_SIZE = 8;
    public static final int IMPACT_PIP_STEP = 10;
    public static final int IMPACT_METER_WIDTH = IMPACT_PIP_STEP * 2 + IMPACT_PIP_SIZE;

    private GuiRenderUtils() {}

    public static void sprite(GuiGraphics g, String name, LayoutMetrics.Rect r) {
        GuiTheme.get().draw(g, name, r.x, r.y, r.w, r.h);
    }

    public static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        GuiTheme.get().draw(g, name, x, y, w, h);
    }

    /** Panel-surface text in a theme colour, honouring the theme's text-shadow flag. */
    public static void text(GuiGraphics g, Font font, Component text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.textShadow());
    }

    public static void text(GuiGraphics g, Font font, FormattedCharSequence text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.textShadow());
    }

    public static void text(GuiGraphics g, Font font, String text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.textShadow());
    }

    public static void centeredText(GuiGraphics g, Font font, Component text, int centerX, int y, ThemeColor color) {
        text(g, font, text, centerX - font.width(text) / 2, y, color);
    }

    /** Text drawn over the dark preview stage (uses the stage shadow flag). */
    public static void stageText(GuiGraphics g, Font font, Component text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.stageTextShadow());
    }

    /** Small label plate drawn with the theme's {@code badge} sprite. Returns its width. */
    public static int drawBadge(GuiGraphics g, Font font, Component text, int x, int y, ThemeColor textColor) {
        int w = font.width(text) + 8;
        int h = font.lineHeight + 4;
        sprite(g, "badge", x, y, w, h);
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x + 4, y + 2, theme.color(textColor), theme.stageTextShadow());
        return w;
    }

    public static int badgeWidth(Font font, Component text) {
        return font.width(text) + 8;
    }

    public static void renderOriginIcon(GuiGraphics g, ItemStack stack, int x, int y) {
        ItemStack toRender = (stack == null || stack.isEmpty()) ? new ItemStack(Items.PAPER) : stack;
        try {
            g.renderItem(toRender, x, y);
        } catch (Throwable t) {
            g.renderItem(new ItemStack(Items.PAPER), x, y);
        }
    }

    /**
     * Origins-style three-pip impact meter. Filled pips use the sprite for the origin's impact level,
     * exactly as Origins' own screen does, so packs that restyle Origins restyle this too.
     */
    public static void drawImpactMeter(GuiGraphics g, Impact impact, int x, int y) {
        int level = impact != null ? impact.getImpactValue() : 0;
        String filled = switch (level) {
            case 1 -> "impact_pip_low";
            case 2 -> "impact_pip_medium";
            case 3 -> "impact_pip_high";
            default -> "impact_pip_empty";
        };
        GuiTheme theme = GuiTheme.get();
        for (int i = 0; i < 3; i++) {
            theme.drawNatural(g, i < level ? filled : "impact_pip_empty", x + i * IMPACT_PIP_STEP, y, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    public static void drawWrappedTooltip(GuiGraphics g, Font font, List<Component> lines, int mouseX, int mouseY, int screenW) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        int maxTextWidth = Math.max(100, Math.min(240, screenW - 24));
        List<ClientTooltipComponent> components = new ArrayList<>();
        for (Component line : lines) {
            if (line.getString().isEmpty()) {
                components.add(ClientTooltipComponent.create(FormattedCharSequence.EMPTY));
                continue;
            }
            for (FormattedCharSequence seq : font.split(line, maxTextWidth)) {
                components.add(ClientTooltipComponent.create(seq));
            }
        }
        drawTooltipComponents(g, font, components, mouseX, mouseY);
    }

    public static void drawTooltipComponents(
            GuiGraphics g,
            Font font,
            List<ClientTooltipComponent> components,
            int mouseX,
            int mouseY
    ) {
        if (components == null || components.isEmpty()) {
            return;
        }
        ((GuiGraphicsAccessor) g).originsguiplus$renderTooltipInternal(
                font,
                components,
                mouseX,
                mouseY,
                DefaultTooltipPositioner.INSTANCE
        );
    }

    /** Style-preserving truncation (keeps datapack colours/bold) with a trailing ellipsis. */
    public static FormattedCharSequence truncate(Font font, Component text, int maxWidth) {
        if (maxWidth <= 8) {
            return FormattedCharSequence.EMPTY;
        }
        if (font.width(text) <= maxWidth) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width("...")));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("...", text.getStyle())));
    }

    public static String truncateToWidth(Font font, String text, int maxWidth) {
        if (maxWidth <= 8) {
            return "";
        }
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int target = Math.max(0, maxWidth - font.width(ellipsis));
        String trimmed = font.plainSubstrByWidth(text, target);
        return trimmed + ellipsis;
    }
}
