package com.otectus.originsguiplus.client.screen;

import com.otectus.originsguiplus.client.data.OriginEntry;
import com.otectus.originsguiplus.client.data.OriginMetadataCache;
import com.otectus.originsguiplus.client.preview.PlayerPreviewRenderer;
import com.otectus.originsguiplus.client.theme.GuiTheme;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import com.otectus.originsguiplus.config.OriginsGuiPlusConfig;
import com.otectus.originsguiplus.mixin.ViewOriginScreenAccessor;
import io.github.apace100.origins.screen.ChooseOriginScreen;
import io.github.apace100.origins.screen.ViewOriginScreen;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Tuple;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Optional enhanced View Origin (O) screen: one dock tile per layer, the 3D preview and power cards.
 */
public class OriginsPlusViewScreen extends ViewOriginScreen {
    private final PlayerPreviewRenderer previewRenderer = new PlayerPreviewRenderer();
    private final PowersPanelWidget powersPanel = new PowersPanelWidget();
    private final OriginDockWidget dockWidget = new OriginDockWidget();
    private final long openedNanos = System.nanoTime();

    private final List<OriginEntry> layerOriginEntries = new ArrayList<>();
    private final List<Holder<OriginLayer>> layerHolders = new ArrayList<>();
    private int selectedIndex = 0;

    @Nullable
    private LayoutMetrics metrics;
    @Nullable
    private Button leftArrowBtn;
    @Nullable
    private Button rightArrowBtn;
    @Nullable
    private Button dockLeftBtn;
    @Nullable
    private Button dockRightBtn;
    @Nullable
    private Button chooseOriginBtn;

    @Override
    protected void init() {
        this.guiLeft = -10000;
        this.guiTop = -10000;
        Minecraft mc = Minecraft.getInstance();
        layerOriginEntries.clear();
        layerHolders.clear();

        ArrayList<Tuple<Holder<OriginLayer>, Holder<Origin>>> pairs = ((ViewOriginScreenAccessor) this).originsguiplus$getOriginLayers();
        if (pairs != null) {
            for (Tuple<Holder<OriginLayer>, Holder<Origin>> pair : pairs) {
                layerHolders.add(pair.getA());
                layerOriginEntries.add(OriginMetadataCache.buildSingleEntry(pair.getB(), mc.player));
            }
        }
        if (selectedIndex >= layerOriginEntries.size()) {
            selectedIndex = Math.max(0, layerOriginEntries.size() - 1);
        }

        LayoutMetrics m = LayoutMetrics.compute(this.width, this.height, false, false, false, true);
        metrics = m;

        addRenderableWidget(Button.builder(Component.translatable("gui.originsguiplus.close"), b -> onClose())
                .bounds(m.closeBtn.x, m.closeBtn.y, m.closeBtn.w, m.closeBtn.h)
                .tooltip(Tooltip.create(Component.translatable("gui.originsguiplus.close.tooltip")))
                .build());

        leftArrowBtn = addRenderableWidget(new GlyphButton(m.leftArrowBtn.x, m.leftArrowBtn.y, m.leftArrowBtn.w, m.leftArrowBtn.h,
                "glyph_left", Component.translatable("gui.originsguiplus.nav.previous"), b -> navigate(-1)));
        rightArrowBtn = addRenderableWidget(new GlyphButton(m.rightArrowBtn.x, m.rightArrowBtn.y, m.rightArrowBtn.w, m.rightArrowBtn.h,
                "glyph_right", Component.translatable("gui.originsguiplus.nav.next"), b -> navigate(1)));
        dockLeftBtn = addRenderableWidget(new GlyphButton(m.dockLeftArrow.x, m.dockLeftArrow.y, m.dockLeftArrow.w, m.dockLeftArrow.h,
                "glyph_left", Component.translatable("gui.originsguiplus.dock.scroll_left"), b -> dockWidget.scrollByTiles(-3, m)));
        dockRightBtn = addRenderableWidget(new GlyphButton(m.dockRightArrow.x, m.dockRightArrow.y, m.dockRightArrow.w, m.dockRightArrow.h,
                "glyph_right", Component.translatable("gui.originsguiplus.dock.scroll_right"), b -> dockWidget.scrollByTiles(3, m)));

        addRenderableWidget(Button.builder(getAutoRotateLabel(), b -> {
                    previewRenderer.toggleAutoRotate();
                    b.setMessage(getAutoRotateLabel());
                })
                .bounds(m.autoRotateBtn.x, m.autoRotateBtn.y, m.autoRotateBtn.w, m.autoRotateBtn.h)
                .tooltip(Tooltip.create(Component.translatable("gui.originsguiplus.preview.auto_rotate.tooltip")))
                .build());
        addRenderableWidget(Button.builder(getArmorLabel(), b -> {
                    previewRenderer.toggleShowArmor();
                    b.setMessage(getArmorLabel());
                })
                .bounds(m.armorBtn.x, m.armorBtn.y, m.armorBtn.w, m.armorBtn.h)
                .tooltip(Tooltip.create(Component.translatable("gui.originsguiplus.preview.armor.tooltip")))
                .build());
        addRenderableWidget(Button.builder(Component.translatable("gui.originsguiplus.preview.reset"), b -> previewRenderer.resetCamera())
                .bounds(m.resetCameraBtn.x, m.resetCameraBtn.y, m.resetCameraBtn.w, m.resetCameraBtn.h)
                .tooltip(Tooltip.create(Component.translatable("gui.originsguiplus.preview.reset.tooltip")))
                .build());

        chooseOriginBtn = addRenderableWidget(Button.builder(Component.translatable("gui.originsguiplus.view.choose_button"), b -> openChooseForSelectedLayer())
                .bounds(m.chooseBtn.x, m.chooseBtn.y, m.chooseBtn.w, m.chooseBtn.h)
                .build());

        updateState();
    }

    private void selectIndex(int index) {
        if (index >= 0 && index < layerOriginEntries.size() && index != selectedIndex) {
            selectedIndex = index;
            powersPanel.resetScroll();
            previewRenderer.onOriginChanged();
            updateState();
        }
    }

    private void navigate(int delta) {
        if (layerOriginEntries.size() <= 1) {
            return;
        }
        selectIndex(OriginsPlusChooseScreen.stepIndex(selectedIndex, delta, layerOriginEntries.size(),
                OriginsGuiPlusConfig.WRAP_AROUND_NAVIGATION.get()));
    }

    private void updateState() {
        int count = layerOriginEntries.size();
        boolean wrap = OriginsGuiPlusConfig.WRAP_AROUND_NAVIGATION.get();
        if (leftArrowBtn != null) {
            leftArrowBtn.active = count > 1 && (wrap || selectedIndex > 0);
        }
        if (rightArrowBtn != null) {
            rightArrowBtn.active = count > 1 && (wrap || selectedIndex < count - 1);
        }
        if (selectedIndex >= 0 && selectedIndex < layerHolders.size()) {
            super.showOrigin(layerOriginEntries.get(selectedIndex).originHolder(), layerHolders.get(selectedIndex), false);
        }
        if (chooseOriginBtn != null) {
            boolean showChoose = selectedLayerAwaitsChoice();
            chooseOriginBtn.visible = showChoose;
            chooseOriginBtn.active = showChoose;
        }
        if (metrics != null) {
            dockWidget.ensureSelectedVisible(selectedIndex, count, metrics);
        }
    }

    /** Same rule as Origins' own view screen: the selected layer has no origin yet but offers options. */
    private boolean selectedLayerAwaitsChoice() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || selectedIndex < 0 || selectedIndex >= layerHolders.size()) {
            return false;
        }
        Holder<Origin> origin = layerOriginEntries.get(selectedIndex).originHolder();
        boolean empty = !origin.isBound() || origin.value() == Origin.EMPTY;
        Holder<OriginLayer> layer = layerHolders.get(selectedIndex);
        return empty && layer.isBound() && layer.value().getOriginOptionCount(mc.player) > 0;
    }

    private void openChooseForSelectedLayer() {
        if (selectedLayerAwaitsChoice()) {
            Minecraft.getInstance().setScreen(new ChooseOriginScreen(List.of(layerHolders.get(selectedIndex)), 0, false));
        }
    }

    @Override
    public void renderBackground(GuiGraphics g) {
        if (!GuiTheme.get().draw(g, "background", 0, 0, this.width, this.height)) {
            super.renderBackground(g);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        LayoutMetrics m = metrics;
        if (m == null) {
            this.renderBackground(g);
            return;
        }
        float seconds = (System.nanoTime() - openedNanos) / 1_000_000_000.0F;
        this.time = seconds * 20.0F;
        this.renderBackground(g);

        GuiRenderUtils.sprite(g, "header", m.headerBar);
        Component title = layerOriginEntries.isEmpty()
                ? Component.translatable("gui.originsguiplus.view.title")
                : this.getTitleText();
        if (layerOriginEntries.size() > 1) {
            title = Component.translatable("gui.originsguiplus.layer_progress", title, selectedIndex + 1, layerOriginEntries.size());
        }
        int titleY = m.titleArea.y + (m.titleArea.h - this.font.lineHeight) / 2 + 1;
        GuiRenderUtils.text(g, this.font, GuiRenderUtils.truncate(this.font, title.copy().withStyle(ChatFormatting.BOLD), m.titleArea.w),
                m.titleArea.x, titleY, ThemeColor.TITLE);

        OriginEntry current = (selectedIndex >= 0 && selectedIndex < layerOriginEntries.size())
                ? layerOriginEntries.get(selectedIndex)
                : null;

        previewRenderer.render(g, this.font, m.previewStage.x, m.previewStage.y, m.previewStage.w, m.previewStage.h,
                mouseX, mouseY, seconds, current);
        powersPanel.render(g, this.font, m, current, Component.empty(), false, mouseX, mouseY);
        dockWidget.render(g, this.font, m, layerOriginEntries, selectedIndex, mouseX, mouseY);
        if (dockLeftBtn != null && dockRightBtn != null) {
            dockLeftBtn.active = dockWidget.canScrollLeft();
            dockRightBtn.active = dockWidget.canScrollRight();
        }

        for (var renderable : this.renderables) {
            renderable.render(g, mouseX, mouseY, partialTick);
        }

        boolean shown = dockWidget.renderTooltip(g, this.font, layerOriginEntries, mouseX, mouseY, this.width);
        if (!shown) {
            powersPanel.renderTooltips(g, this.font, current, mouseX, mouseY, this.width, this.time);
        }
    }

    @Override
    public void removed() {
        previewRenderer.close();
        super.removed();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        LayoutMetrics m = metrics;
        if (m == null) {
            return false;
        }
        if (previewRenderer.mouseClicked(mouseX, mouseY, button, m.previewStage.x, m.previewStage.y, m.previewStage.w, m.previewStage.h)) {
            return true;
        }
        if (powersPanel.mouseClicked(mouseX, mouseY, button, m)) {
            return true;
        }
        return dockWidget.mouseClicked(mouseX, mouseY, button, m, layerOriginEntries, this::selectIndex);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (previewRenderer.mouseDragged(mouseX, mouseY, button)) {
            return true;
        }
        if (metrics != null && powersPanel.mouseDragged(mouseX, mouseY, button, metrics)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        previewRenderer.mouseReleased(button);
        powersPanel.mouseReleased(button);
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (metrics != null) {
            if (dockWidget.mouseScrolled(mouseX, mouseY, delta, metrics)) {
                return true;
            }
            if (powersPanel.mouseScrolled(mouseX, mouseY, delta, metrics)) {
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A) {
            navigate(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D) {
            navigate(1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP) {
            powersPanel.scrollBy(-18);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            powersPanel.scrollBy(18);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private Component getAutoRotateLabel() {
        return Component.translatable(previewRenderer.isAutoRotate()
                ? "gui.originsguiplus.preview.auto_rotate.on"
                : "gui.originsguiplus.preview.auto_rotate.off");
    }

    private Component getArmorLabel() {
        return Component.translatable(previewRenderer.isShowArmor()
                ? "gui.originsguiplus.preview.armor.show"
                : "gui.originsguiplus.preview.armor.hide");
    }
}
