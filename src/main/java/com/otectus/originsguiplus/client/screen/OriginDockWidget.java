package com.otectus.originsguiplus.client.screen;

import com.otectus.originsguiplus.client.data.OriginEntry;
import com.otectus.originsguiplus.client.theme.GuiTheme;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Bottom origin dock: themed tiles with overflow scrolling, auto-centring on the selection,
 * a position counter and rich hover tooltips. The scroll arrows are real buttons owned by the
 * screen; they query {@link #canScrollLeft()}/{@link #canScrollRight()} and call {@link #scrollByTiles}.
 */
public final class OriginDockWidget {
    private float scrollX;
    private float targetScrollX;
    private int maxScrollX;
    private int hoveredIndex = -1;
    private long lastFrameNanos = System.nanoTime();

    public void ensureSelectedVisible(int selectedIndex, int itemCount, LayoutMetrics metrics) {
        maxScrollX = computeMaxScroll(itemCount, metrics);
        if (itemCount <= 0 || selectedIndex < 0 || selectedIndex >= itemCount) {
            targetScrollX = clampScroll(targetScrollX, maxScrollX);
            return;
        }
        if (maxScrollX == 0) {
            targetScrollX = 0.0F;
            return;
        }
        int step = metrics.dockTileSize + metrics.dockTileGap;
        int tileCenter = selectedIndex * step + metrics.dockTileSize / 2;
        targetScrollX = clampScroll(tileCenter - metrics.dockViewport.w * 0.5F, maxScrollX);
    }

    private static int computeMaxScroll(int itemCount, LayoutMetrics metrics) {
        if (itemCount <= 0) {
            return 0;
        }
        int step = metrics.dockTileSize + metrics.dockTileGap;
        int totalW = itemCount * step - metrics.dockTileGap;
        return Math.max(0, totalW - metrics.dockViewport.w);
    }

    public static float clampScroll(float scroll, int maxScroll) {
        return Mth.clamp(scroll, 0.0F, Math.max(0, maxScroll));
    }

    public boolean canScrollLeft() {
        return maxScrollX > 0 && targetScrollX > 0.5F;
    }

    public boolean canScrollRight() {
        return maxScrollX > 0 && targetScrollX < maxScrollX - 0.5F;
    }

    public void scrollByTiles(int tiles, LayoutMetrics metrics) {
        int step = metrics.dockTileSize + metrics.dockTileGap;
        targetScrollX = clampScroll(targetScrollX + tiles * step, maxScrollX);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta, LayoutMetrics metrics) {
        if (metrics.dockBar.contains(mouseX, mouseY) && maxScrollX > 0) {
            int step = metrics.dockTileSize + metrics.dockTileGap;
            targetScrollX = clampScroll(targetScrollX - (float) (delta * step * 2.0), maxScrollX);
            return true;
        }
        return false;
    }

    public boolean mouseClicked(
            double mouseX,
            double mouseY,
            int button,
            LayoutMetrics metrics,
            List<OriginEntry> entries,
            IntConsumer onSelectIndex
    ) {
        if (button != 0 || !metrics.dockViewport.contains(mouseX, mouseY)) {
            return false;
        }
        int idx = findTileAt(mouseX, mouseY, metrics, entries.size());
        if (idx >= 0 && idx < entries.size()) {
            onSelectIndex.accept(idx);
            return true;
        }
        return false;
    }

    public void render(
            GuiGraphics g,
            Font font,
            LayoutMetrics metrics,
            List<OriginEntry> entries,
            int selectedIndex,
            int mouseX,
            int mouseY
    ) {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, Math.max(0.001F, (now - lastFrameNanos) / 1_000_000_000.0F));
        lastFrameNanos = now;

        GuiRenderUtils.sprite(g, "dock", metrics.dockBar);

        int count = entries.size();
        int step = metrics.dockTileSize + metrics.dockTileGap;
        int totalW = count > 0 ? (count * step - metrics.dockTileGap) : 0;
        LayoutMetrics.Rect vp = metrics.dockViewport;
        maxScrollX = computeMaxScroll(count, metrics);
        targetScrollX = clampScroll(targetScrollX, maxScrollX);
        scrollX += (targetScrollX - scrollX) * Math.min(1.0F, dt * 14.0F);
        if (Math.abs(targetScrollX - scrollX) < 0.35F) {
            scrollX = targetScrollX;
        }

        String counterText = count > 0 && selectedIndex >= 0 ? (selectedIndex + 1) + " / " + count : "0 / " + count;
        int counterY = metrics.dockCounter.y + (metrics.dockCounter.h - font.lineHeight) / 2 + 1;
        GuiRenderUtils.centeredText(g, font, Component.literal(counterText),
                metrics.dockCounter.x + metrics.dockCounter.w / 2, counterY, ThemeColor.COUNTER);

        hoveredIndex = vp.contains(mouseX, mouseY) ? findTileAt(mouseX, mouseY, metrics, count) : -1;
        if (count == 0) {
            return;
        }

        int startOffsetX = maxScrollX == 0 ? Math.max(0, (vp.w - totalW) / 2) : 0;
        int tileY = vp.y + (vp.h - metrics.dockTileSize) / 2;
        int size = metrics.dockTileSize;
        GuiTheme theme = GuiTheme.get();

        g.enableScissor(vp.x, vp.y, vp.right(), vp.bottom());
        try {
            for (int i = 0; i < count; i++) {
                int tx = vp.x + startOffsetX + i * step - Math.round(scrollX);
                if (tx + size + 1 < vp.x || tx - 1 > vp.right()) {
                    continue;
                }
                OriginEntry entry = entries.get(i);
                boolean selected = i == selectedIndex;
                boolean hovered = i == hoveredIndex;

                theme.draw(g, hovered ? "tile_hover" : "tile", tx, tileY, size, size);
                GuiRenderUtils.renderOriginIcon(g, entry.icon(), tx + (size - 16) / 2, tileY + (size - 16) / 2);
                if (entry.random()) {
                    g.pose().pushPose();
                    g.pose().translate(0.0F, 0.0F, 200.0F);
                    Component mark = Component.literal("?").withStyle(ChatFormatting.BOLD);
                    g.drawString(font, mark, tx + size - font.width(mark) - 2, tileY + size - font.lineHeight,
                            theme.color(ThemeColor.RANDOM_MARK), true);
                    g.pose().popPose();
                }
                if (selected) {
                    g.pose().pushPose();
                    g.pose().translate(0.0F, 0.0F, 210.0F);
                    theme.draw(g, "tile_selected", tx - 1, tileY - 1, size + 2, size + 2);
                    g.pose().popPose();
                }
            }
        } finally {
            g.disableScissor();
        }
    }

    private int findTileAt(double mouseX, double mouseY, LayoutMetrics metrics, int count) {
        if (count <= 0) {
            return -1;
        }
        LayoutMetrics.Rect vp = metrics.dockViewport;
        int step = metrics.dockTileSize + metrics.dockTileGap;
        int totalW = count * step - metrics.dockTileGap;
        int startOffsetX = maxScrollX == 0 ? Math.max(0, (vp.w - totalW) / 2) : 0;
        int tileY = vp.y + (vp.h - metrics.dockTileSize) / 2;
        if (mouseY < tileY || mouseY >= tileY + metrics.dockTileSize) {
            return -1;
        }
        double relX = mouseX - (vp.x + startOffsetX - Math.round(scrollX));
        if (relX < 0) {
            return -1;
        }
        int idx = (int) (relX / step);
        if (idx >= count) {
            return -1;
        }
        double withinTile = relX - idx * (double) step;
        return withinTile < metrics.dockTileSize ? idx : -1;
    }

    public boolean renderTooltip(
            GuiGraphics g,
            Font font,
            List<OriginEntry> entries,
            int mouseX,
            int mouseY,
            int screenW
    ) {
        if (hoveredIndex < 0 || hoveredIndex >= entries.size()) {
            return false;
        }
        OriginEntry entry = entries.get(hoveredIndex);
        List<Component> lines = new ArrayList<>();
        Component header = entry.random()
                ? entry.name().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                : entry.name().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)
                        .append(Component.literal(" "))
                        .append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
                        .append(entry.impact().getTextComponent())
                        .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(header);
        if (!entry.description().getString().isEmpty()) {
            lines.add(entry.description().copy().withStyle(ChatFormatting.GRAY));
        }
        GuiRenderUtils.drawWrappedTooltip(g, font, lines, mouseX, mouseY, screenW);
        return true;
    }
}
