package com.otectus.originsguiplus.client.screen;

import com.otectus.originsguiplus.client.data.OriginEntry;
import com.otectus.originsguiplus.client.theme.GuiTheme;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import io.github.apace100.origins.badge.Badge;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Right-column origin details: header (icon, name, namespace, impact), then a scissor-clipped
 * scrollable body with the description and themed power cards, Origins badges and a draggable scrollbar.
 */
public final class PowersPanelWidget {
    private static final int CARD_PADDING_X = 6;
    private static final int CARD_PADDING_Y = 5;
    private static final int CARD_GAP = 4;
    private static final int BADGE_SIZE = 9;
    private static final int BADGE_STEP = 11;
    private static final int ICON_BOX = 22;

    private record RenderedBadgeRect(ConfiguredPower<?, ?> power, Badge badge, int x, int y, int size) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + size && my >= y && my < y + size;
        }
    }

    private final List<RenderedBadgeRect> renderedBadges = new ArrayList<>();
    private LayoutMetrics.Rect impactHoverRect = new LayoutMetrics.Rect(0, 0, 0, 0);
    private LayoutMetrics.Rect viewportRect = new LayoutMetrics.Rect(0, 0, 0, 0);

    private int scrollPos;
    private int maxScroll;
    private boolean draggingScrollbar;
    private int dragStartY;
    private int dragStartScroll;

    public void resetScroll() {
        scrollPos = 0;
        draggingScrollbar = false;
    }

    public void scrollBy(int deltaPixels) {
        scrollPos = Mth.clamp(scrollPos + deltaPixels, 0, maxScroll);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta, LayoutMetrics metrics) {
        if (metrics.detailsPanel.contains(mouseX, mouseY) && maxScroll > 0) {
            scrollBy((int) Math.round(-delta * 16.0));
            return true;
        }
        return false;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, LayoutMetrics metrics) {
        if (button != 0 || maxScroll <= 0) {
            return false;
        }
        if (metrics.scrollbarTrack.contains(mouseX, mouseY)) {
            LayoutMetrics.Rect track = metrics.scrollbarTrack;
            int thumbH = computeThumbHeight(track.h);
            int thumbY = computeThumbY(track.y, track.h, thumbH);
            if (mouseY >= thumbY && mouseY < thumbY + thumbH) {
                draggingScrollbar = true;
                dragStartY = (int) mouseY;
                dragStartScroll = scrollPos;
            } else {
                double frac = Mth.clamp((mouseY - track.y - thumbH * 0.5) / Math.max(1.0, track.h - thumbH), 0.0, 1.0);
                scrollPos = (int) Math.round(frac * maxScroll);
            }
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, LayoutMetrics metrics) {
        if (!draggingScrollbar || button != 0 || maxScroll <= 0) {
            return false;
        }
        LayoutMetrics.Rect track = metrics.scrollbarTrack;
        int thumbH = computeThumbHeight(track.h);
        int travel = Math.max(1, track.h - thumbH);
        int dy = (int) mouseY - dragStartY;
        scrollPos = Mth.clamp(dragStartScroll + Math.round((dy / (float) travel) * maxScroll), 0, maxScroll);
        return true;
    }

    public void mouseReleased(int button) {
        if (button == 0) {
            draggingScrollbar = false;
        }
    }

    public void render(
            GuiGraphics g,
            Font font,
            LayoutMetrics metrics,
            @Nullable OriginEntry entry,
            Component randomListText,
            boolean hasMultipleNamespaces,
            int mouseX,
            int mouseY
    ) {
        renderedBadges.clear();
        GuiRenderUtils.sprite(g, "details", metrics.detailsPanel);

        if (entry == null) {
            maxScroll = 0;
            scrollPos = 0;
            impactHoverRect = new LayoutMetrics.Rect(0, 0, 0, 0);
            return;
        }

        renderHeader(g, font, metrics.detailsHeader, entry, hasMultipleNamespaces);

        LayoutMetrics.Rect vp = metrics.powersViewport;
        viewportRect = vp;
        int contentWidth = Math.max(40, vp.w);
        int contentHeight = measureContentHeight(font, entry, randomListText, contentWidth);
        maxScroll = Math.max(0, contentHeight - vp.h);
        scrollPos = Mth.clamp(scrollPos, 0, maxScroll);

        g.enableScissor(vp.x, vp.y, vp.right(), vp.bottom());
        try {
            int y = vp.y - scrollPos;

            for (FormattedCharSequence line : font.split(entry.description(), contentWidth - 4)) {
                if (y + font.lineHeight >= vp.y && y <= vp.bottom()) {
                    GuiRenderUtils.text(g, font, line, vp.x + 2, y, ThemeColor.TEXT);
                }
                y += font.lineHeight + 2;
            }

            if (entry.random()) {
                y += 4;
                for (FormattedCharSequence line : font.split(randomListText, contentWidth - 8)) {
                    if (y + font.lineHeight >= vp.y && y <= vp.bottom()) {
                        GuiRenderUtils.text(g, font, line, vp.x + 6, y, ThemeColor.RANDOM_POOL);
                    }
                    y += font.lineHeight + 2;
                }
            } else {
                y += 4;
                if (y + 2 >= vp.y && y <= vp.bottom()) {
                    GuiRenderUtils.sprite(g, "divider", vp.x + 2, y, vp.w - 4, GuiTheme.get().spriteHeight("divider", 2));
                }
                y += 7;

                Component powersHeader = Component.translatable("gui.originsguiplus.details.powers_header")
                        .withStyle(ChatFormatting.BOLD);
                if (y + font.lineHeight >= vp.y && y <= vp.bottom()) {
                    GuiRenderUtils.text(g, font, powersHeader, vp.x + 2, y, ThemeColor.HEADING);
                }
                y += font.lineHeight + 5;

                if (entry.visiblePowers().isEmpty()) {
                    if (y + font.lineHeight >= vp.y && y <= vp.bottom()) {
                        GuiRenderUtils.text(g, font, Component.translatable("gui.originsguiplus.details.no_powers"),
                                vp.x + 4, y, ThemeColor.TEXT_MUTED);
                    }
                } else {
                    for (OriginEntry.PowerEntry powerEntry : entry.visiblePowers()) {
                        int cardH = measurePowerCardHeight(font, powerEntry, contentWidth);
                        if (y + cardH >= vp.y && y <= vp.bottom()) {
                            renderPowerCard(g, font, vp, vp.x, y, contentWidth, cardH, powerEntry);
                        }
                        y += cardH + CARD_GAP;
                    }
                }
            }
        } finally {
            g.disableScissor();
        }

        renderScrollbar(g, metrics.scrollbarTrack, mouseX, mouseY);
    }

    private void renderHeader(
            GuiGraphics g,
            Font font,
            LayoutMetrics.Rect header,
            OriginEntry entry,
            boolean hasMultipleNamespaces
    ) {
        int iconY = header.y + (header.h - ICON_BOX) / 2;
        GuiRenderUtils.sprite(g, "slot", header.x, iconY, ICON_BOX, ICON_BOX);
        GuiRenderUtils.renderOriginIcon(g, entry.icon(), header.x + (ICON_BOX - 16) / 2, iconY + (ICON_BOX - 16) / 2);

        int impactX = header.right() - GuiRenderUtils.IMPACT_METER_WIDTH;
        int impactY = header.y + (header.h - GuiRenderUtils.IMPACT_PIP_SIZE) / 2;
        if (!entry.random()) {
            GuiRenderUtils.drawImpactMeter(g, entry.impact(), impactX, impactY);
            impactHoverRect = new LayoutMetrics.Rect(impactX - 1, impactY - 1, GuiRenderUtils.IMPACT_METER_WIDTH + 2, GuiRenderUtils.IMPACT_PIP_SIZE + 2);
        } else {
            impactHoverRect = new LayoutMetrics.Rect(0, 0, 0, 0);
        }

        int textLeft = header.x + ICON_BOX + 6;
        int maxTitleW = Math.max(30, impactX - 6 - textLeft);
        boolean showNamespace = hasMultipleNamespaces && !entry.random() && !entry.displayNamespace().isEmpty();
        int blockH = showNamespace ? font.lineHeight * 2 + 1 : font.lineHeight;
        int titleY = header.y + (header.h - blockH) / 2;
        Component name = entry.name().copy().withStyle(ChatFormatting.BOLD);
        GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, name, maxTitleW), textLeft, titleY, ThemeColor.TITLE);
        if (showNamespace) {
            String ns = GuiRenderUtils.truncateToWidth(font, entry.displayNamespace(), maxTitleW);
            GuiRenderUtils.text(g, font, ns, textLeft, titleY + font.lineHeight + 1, ThemeColor.NAMESPACE);
        }

        GuiRenderUtils.sprite(g, "divider", header.x, header.bottom() + 1, header.w, GuiTheme.get().spriteHeight("divider", 2));
    }

    private void renderPowerCard(
            GuiGraphics g,
            Font font,
            LayoutMetrics.Rect vp,
            int cardX,
            int cardY,
            int cardW,
            int cardH,
            OriginEntry.PowerEntry powerEntry
    ) {
        GuiRenderUtils.sprite(g, "card", cardX, cardY, cardW, cardH);

        int innerX = cardX + CARD_PADDING_X;
        int innerW = Math.max(20, cardW - CARD_PADDING_X * 2);
        List<Badge> badges = powerEntry.badges();
        int badgeAreaW = badges.isEmpty() ? 0 : (badges.size() * BADGE_STEP + 2);
        int titleMaxW = Math.max(24, innerW - badgeAreaW);

        int titleY = cardY + CARD_PADDING_Y;
        Component title = powerEntry.name().copy().withStyle(ChatFormatting.BOLD);
        GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, title, titleMaxW), innerX, titleY, ThemeColor.POWER_TITLE);

        if (!badges.isEmpty()) {
            int bx = cardX + cardW - CARD_PADDING_X - (badges.size() * BADGE_STEP - 2);
            int by = titleY - 1;
            for (Badge badge : badges) {
                try {
                    g.blit(badge.spriteId(), bx, by, 0, 0, BADGE_SIZE, BADGE_SIZE, BADGE_SIZE, BADGE_SIZE);
                    if (by + BADGE_SIZE > vp.y && by < vp.bottom()) {
                        renderedBadges.add(new RenderedBadgeRect(powerEntry.power(), badge, bx, by, BADGE_SIZE));
                    }
                } catch (Throwable ignored) {
                }
                bx += BADGE_STEP;
            }
        }

        int lineY = titleY + font.lineHeight + 3;
        for (FormattedCharSequence line : font.split(powerEntry.description(), innerW)) {
            GuiRenderUtils.text(g, font, line, innerX, lineY, ThemeColor.POWER_TEXT);
            lineY += font.lineHeight + 1;
        }
    }

    private int measureContentHeight(Font font, OriginEntry entry, Component randomListText, int contentWidth) {
        int h = font.split(entry.description(), contentWidth - 4).size() * (font.lineHeight + 2);
        if (entry.random()) {
            h += 4;
            h += font.split(randomListText, contentWidth - 8).size() * (font.lineHeight + 2);
        } else {
            h += 11; // divider + spacing
            h += font.lineHeight + 5; // "Powers" header
            if (entry.visiblePowers().isEmpty()) {
                h += font.lineHeight + 4;
            } else {
                for (OriginEntry.PowerEntry power : entry.visiblePowers()) {
                    h += measurePowerCardHeight(font, power, contentWidth) + CARD_GAP;
                }
            }
        }
        return h + 4;
    }

    private int measurePowerCardHeight(Font font, OriginEntry.PowerEntry powerEntry, int cardW) {
        int innerW = Math.max(20, cardW - CARD_PADDING_X * 2);
        int lines = font.split(powerEntry.description(), innerW).size();
        int descH = lines == 0 ? 0 : lines * (font.lineHeight + 1) + 2;
        return CARD_PADDING_Y * 2 + font.lineHeight + descH;
    }

    private void renderScrollbar(GuiGraphics g, LayoutMetrics.Rect track, int mouseX, int mouseY) {
        GuiRenderUtils.sprite(g, "scroll_track", track);
        if (maxScroll <= 0) {
            return;
        }
        int thumbH = computeThumbHeight(track.h);
        int thumbY = computeThumbY(track.y, track.h, thumbH);
        boolean hovered = draggingScrollbar
                || (mouseX >= track.x && mouseX < track.right() && mouseY >= thumbY && mouseY < thumbY + thumbH);
        GuiRenderUtils.sprite(g, hovered ? "scroll_thumb_hover" : "scroll_thumb", track.x + 1, thumbY, track.w - 2, thumbH);
    }

    private int computeThumbHeight(int trackH) {
        return Math.max(16, Math.min(trackH - 2, Math.round((trackH / (float) (trackH + maxScroll)) * trackH)));
    }

    private int computeThumbY(int trackY, int trackH, int thumbH) {
        if (maxScroll <= 0) {
            return trackY + 1;
        }
        float ratio = scrollPos / (float) maxScroll;
        return trackY + 1 + Math.round(ratio * Math.max(0, trackH - 2 - thumbH));
    }

    public boolean renderTooltips(
            GuiGraphics g,
            Font font,
            @Nullable OriginEntry entry,
            int mouseX,
            int mouseY,
            int screenW,
            float time
    ) {
        if (entry == null) {
            return false;
        }
        if (impactHoverRect.contains(mouseX, mouseY)) {
            Component impactLabel = entry.impact().getTextComponent();
            GuiRenderUtils.drawWrappedTooltip(
                    g, font,
                    List.of(Component.translatable("gui.originsguiplus.details.impact_tooltip", impactLabel)),
                    mouseX, mouseY, screenW
            );
            return true;
        }
        if (!viewportRect.contains(mouseX, mouseY)) {
            return false;
        }
        for (RenderedBadgeRect r : renderedBadges) {
            if (r.contains(mouseX, mouseY) && r.badge().hasTooltip()) {
                try {
                    int widthLimit = Math.max(80, screenW - mouseX - 24);
                    List<ClientTooltipComponent> comps = r.badge().getTooltipComponents(r.power(), widthLimit, time, font);
                    GuiRenderUtils.drawTooltipComponents(g, font, comps, mouseX, mouseY);
                    return true;
                } catch (Throwable ignored) {
                }
            }
        }
        return false;
    }
}
