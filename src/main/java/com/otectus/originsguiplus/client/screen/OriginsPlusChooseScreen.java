package com.otectus.originsguiplus.client.screen;

import com.otectus.originsguiplus.OriginsGuiPlusMod;
import com.otectus.originsguiplus.client.data.OriginEntry;
import com.otectus.originsguiplus.client.data.OriginMetadataCache;
import com.otectus.originsguiplus.client.preview.PlayerPreviewRenderer;
import com.otectus.originsguiplus.client.theme.GuiTheme;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import com.otectus.originsguiplus.config.OriginsGuiPlusConfig;
import com.otectus.originsguiplus.api.PreviewEquipment;
import io.github.apace100.origins.origin.Impact;
import io.github.apace100.origins.screen.ChooseOriginScreen;
import io.github.edwinmindcraft.origins.api.OriginsAPI;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.client.OriginsClient;
import io.github.edwinmindcraft.origins.common.OriginsCommon;
import io.github.edwinmindcraft.origins.common.network.C2SChooseOrigin;
import io.github.edwinmindcraft.origins.common.network.C2SChooseRandomOrigin;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Replacement origin selection screen extending {@link ChooseOriginScreen} so external hooks
 * (Runic Races Back button, RunecraftCore SelectionBridge, Orb of Origin, multi-layer flow)
 * continue to recognize and interoperate with it.
 */
public class OriginsPlusChooseScreen extends ChooseOriginScreen {
    private static final ResourceLocation RUNIC_RACE_LAYER_ID = new ResourceLocation("runic_races", "race");

    private final List<Holder<OriginLayer>> layerList;
    private final int currentLayerIndex;
    private final boolean showDirtBackground;
    private final long openedNanos = System.nanoTime();

    private final PlayerPreviewRenderer previewRenderer = new PlayerPreviewRenderer();
    private final PowersPanelWidget powersPanel = new PowersPanelWidget();
    private final OriginDockWidget dockWidget = new OriginDockWidget();

    @Nullable
    private OriginMetadataCache cache;
    private final List<OriginEntry> filteredEntries = new ArrayList<>();
    private int selectedFilteredIndex = 0;
    @Nullable
    private OriginEntry lastSelectedEntry;

    private String searchQuery = "";
    @Nullable
    private Impact impactFilter = null;
    private boolean submitted;
    /** The wait screen owns this screen's visual resources while showing it as the handoff backdrop. */
    private boolean retainedForHandoff;
    /** Widgets this screen created; anything else in {@code children()} was added by another mod. */
    private final java.util.Set<GuiEventListener> ownWidgets = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private int refreshTicks;

    @Nullable
    private LayoutMetrics metrics;
    @Nullable
    private ThemedEditBox searchBox;
    @Nullable
    private Button impactFilterBtn;
    @Nullable
    private Button randomBtn;
    @Nullable
    private Button leftArrowBtn;
    @Nullable
    private Button rightArrowBtn;
    @Nullable
    private Button dockLeftBtn;
    @Nullable
    private Button dockRightBtn;
    @Nullable
    private Button chooseBtn;
    @Nullable
    private Button clearFiltersBtn;

    public OriginsPlusChooseScreen(List<Holder<OriginLayer>> layerList, int currentLayerIndex, boolean showDirtBackground) {
        super(layerList, currentLayerIndex, showDirtBackground);
        this.layerList = layerList;
        this.currentLayerIndex = currentLayerIndex;
        this.showDirtBackground = showDirtBackground;
    }

    @Override
    protected void init() {
        // Origins' own init lays out its 176px window; this screen replaces that layout entirely.
        OriginsClient.OPEN_NEXT_LAYER.set(false);
        ownWidgets.clear();
        this.guiLeft = -10000;
        this.guiTop = -10000;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || currentLayerIndex < 0 || currentLayerIndex >= layerList.size()) {
            metrics = null;
            return;
        }

        Holder<OriginLayer> activeLayer = layerList.get(currentLayerIndex);
        // Keep the origins already chosen on other layers (the race, while picking a class) on the preview figure.
        previewRenderer.setCurrentLayer(activeLayer.unwrapKey().or(() -> {
            var reg = OriginsAPI.getLayersRegistry(null);
            return reg != null && activeLayer.isBound() ? reg.getResourceKey(activeLayer.value()) : java.util.Optional.empty();
        }).orElse(null));
        if (cache == null) {
            cache = OriginMetadataCache.buildForChooseLayer(activeLayer, mc.player);
            rebuildFilteredList(false);
            // A layer whose origins come with gear (a class's starter kit) opens with armour shown: the gear is
            // the point of that preview. hideArmorInPreviewByDefault still applies to every other layer.
            if (cache.entries().stream().anyMatch(e -> !PreviewEquipment.forOrigin(e.originId()).isEmpty())) {
                previewRenderer.setShowArmor(true);
            }
        }

        boolean showSearchAndFilters = OriginsGuiPlusConfig.ENABLE_SEARCH_AND_FILTERS.get();
        boolean hasRandom = cache.hasRandomOption();
        LayoutMetrics m = LayoutMetrics.compute(this.width, this.height, isRunicRaceLayer(activeLayer),
                showSearchAndFilters, hasRandom, false);
        metrics = m;

        if (showSearchAndFilters) {
            searchBox = new ThemedEditBox(this.font, m.searchBox, Component.translatable("gui.originsguiplus.search.placeholder"));
            searchBox.setMaxLength(64);
            searchBox.setThemedHint(Component.translatable("gui.originsguiplus.search.placeholder"));
            searchBox.setValue(searchQuery);
            searchBox.setResponder(newVal -> {
                if (!Objects.equals(searchQuery, newVal)) {
                    searchQuery = newVal;
                    rebuildFilteredList(true);
                }
            });
            addRenderableWidget(searchBox);

            impactFilterBtn = Button.builder(getImpactFilterLabel(), b -> cycleImpactFilter())
                    .bounds(m.impactFilterBtn.x, m.impactFilterBtn.y, m.impactFilterBtn.w, m.impactFilterBtn.h)
                    .tooltip(Tooltip.create(Component.translatable("gui.originsguiplus.filter.impact.tooltip")))
                    .build();
            addRenderableWidget(impactFilterBtn);
        } else {
            searchBox = null;
            impactFilterBtn = null;
        }

        if (hasRandom) {
            randomBtn = addRenderableWidget(Button.builder(Component.translatable("gui.originsguiplus.random.button"), b -> selectRandomTile())
                    .bounds(m.randomBtn.x, m.randomBtn.y, m.randomBtn.w, m.randomBtn.h)
                    .tooltip(Tooltip.create(Component.translatable("gui.originsguiplus.random.tooltip")))
                    .build());
        } else {
            randomBtn = null;
        }

        leftArrowBtn = addRenderableWidget(new GlyphButton(m.leftArrowBtn.x, m.leftArrowBtn.y, m.leftArrowBtn.w, m.leftArrowBtn.h,
                "glyph_left", Component.translatable("gui.originsguiplus.nav.previous"), b -> navigate(-1)));
        rightArrowBtn = addRenderableWidget(new GlyphButton(m.rightArrowBtn.x, m.rightArrowBtn.y, m.rightArrowBtn.w, m.rightArrowBtn.h,
                "glyph_right", Component.translatable("gui.originsguiplus.nav.next"), b -> navigate(1)));
        dockLeftBtn = addRenderableWidget(new GlyphButton(m.dockLeftArrow.x, m.dockLeftArrow.y, m.dockLeftArrow.w, m.dockLeftArrow.h,
                "glyph_left", Component.translatable("gui.originsguiplus.dock.scroll_left"), b -> dockWidget.scrollByTiles(-3, m)));
        dockRightBtn = addRenderableWidget(new GlyphButton(m.dockRightArrow.x, m.dockRightArrow.y, m.dockRightArrow.w, m.dockRightArrow.h,
                "glyph_right", Component.translatable("gui.originsguiplus.dock.scroll_right"), b -> dockWidget.scrollByTiles(3, m)));

        addPreviewControls(m);

        chooseBtn = addRenderableWidget(Button.builder(Component.translatable("gui.originsguiplus.choose"), b -> confirmSelection())
                .bounds(m.chooseBtn.x, m.chooseBtn.y, m.chooseBtn.w, m.chooseBtn.h)
                .build());

        int clearW = Math.min(110, m.detailsPanel.w - 16);
        clearFiltersBtn = addRenderableWidget(Button.builder(Component.translatable("gui.originsguiplus.empty.clear"), b -> clearFilters())
                .bounds(m.detailsPanel.x + (m.detailsPanel.w - clearW) / 2, m.detailsPanel.y + m.detailsPanel.h / 2 + 12, clearW, 20)
                .build());

        updateControlStates();
        dockWidget.ensureSelectedVisible(selectedFilteredIndex, filteredEntries.size(), m);
    }

    @Override
    protected <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget) {
        ownWidgets.add(widget);
        return super.addRenderableWidget(widget);
    }

    /**
     * Moves an add-on's top-left header button (Runic Races adds "&lt; Back" at a fixed 8,8 on the race layer,
     * sized for Origins' own window) into this layout's reserved header slot so it lines up with the other
     * header controls. Called after {@code ScreenEvent.Init.Post} and every frame (cheap) in case a mod adds
     * its widget later.
     */
    public void adoptHeaderWidgets() {
        LayoutMetrics m = metrics;
        if (m == null || m.backBtn.w <= 0) {
            return;
        }
        for (GuiEventListener child : this.children()) {
            if (!(child instanceof AbstractWidget widget) || ownWidgets.contains(child)) {
                continue;
            }
            boolean runicBack = widget.getMessage().getContents() instanceof TranslatableContents tc
                    && "gui.runic_races.back".equals(tc.getKey());
            boolean topLeft = widget.getX() < 80 && widget.getY() < 40 && widget.getWidth() <= 80;
            if ((runicBack || topLeft) && (widget.getX() != m.backBtn.x || widget.getY() != m.backBtn.y)) {
                widget.setX(m.backBtn.x);
                widget.setY(m.backBtn.y);
                widget.setWidth(Math.max(m.backBtn.w, this.font.width(widget.getMessage()) + 10));
                widget.setHeight(m.backBtn.h);
            }
        }
    }

    /** Rebuilds the origin cache if Origins' data changed after the screen opened, keeping the selection. */
    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        if (cache == null || mc.player == null || ++refreshTicks < 20) {
            return;
        }
        refreshTicks = 0;
        Holder<OriginLayer> layer = layerList.get(currentLayerIndex);
        if (OriginMetadataCache.fingerprint(layer, mc.player) == cache.fingerprint()) {
            return;
        }
        OriginEntry previous = getSelectedEntry();
        cache = OriginMetadataCache.buildForChooseLayer(layer, mc.player);
        lastSelectedEntry = null;
        filteredEntries.clear();
        selectedFilteredIndex = -1;
        rebuildFilteredList(false);
        if (previous != null) {
            for (int i = 0; i < filteredEntries.size(); i++) {
                OriginEntry e = filteredEntries.get(i);
                if (e.random() == previous.random() && Objects.equals(e.originId(), previous.originId())) {
                    selectedFilteredIndex = i;
                    onSelectionChanged(false);
                    break;
                }
            }
        }
        if (randomBtn != null) {
            randomBtn.active = cache.hasRandomOption();
        }
    }

    private void addPreviewControls(LayoutMetrics m) {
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
    }

    private void rebuildFilteredList(boolean resetToFirst) {
        if (cache == null) {
            return;
        }
        OriginEntry previous = getSelectedEntry();
        String queryLower = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);

        filteredEntries.clear();
        for (OriginEntry entry : cache.entries()) {
            if (entry.matchesFilter(queryLower, impactFilter)) {
                filteredEntries.add(entry);
            }
        }

        int preserved = previous != null ? filteredEntries.indexOf(previous) : -1;
        if (filteredEntries.isEmpty()) {
            selectedFilteredIndex = -1;
        } else if (preserved >= 0) {
            selectedFilteredIndex = preserved;
        } else {
            selectedFilteredIndex = 0;
        }
        onSelectionChanged(resetToFirst || preserved < 0);
    }

    private void onSelectionChanged(boolean resetScroll) {
        OriginEntry selected = getSelectedEntry();
        if (selected != lastSelectedEntry) {
            lastSelectedEntry = selected;
            if (resetScroll) {
                powersPanel.resetScroll();
            }
            previewRenderer.onOriginChanged();
            if (selected != null && currentLayerIndex >= 0 && currentLayerIndex < layerList.size()) {
                super.showOrigin(selected.originHolder(), layerList.get(currentLayerIndex), selected.random());
            }
        }
        if (metrics != null) {
            dockWidget.ensureSelectedVisible(selectedFilteredIndex, filteredEntries.size(), metrics);
        }
        updateControlStates();
    }

    private void updateControlStates() {
        int count = filteredEntries.size();
        boolean wrap = OriginsGuiPlusConfig.WRAP_AROUND_NAVIGATION.get();
        if (leftArrowBtn != null) {
            leftArrowBtn.active = count > 1 && (wrap || selectedFilteredIndex > 0);
        }
        if (rightArrowBtn != null) {
            rightArrowBtn.active = count > 1 && (wrap || selectedFilteredIndex < count - 1);
        }
        if (randomBtn != null) {
            randomBtn.active = cache != null && cache.hasRandomOption();
        }
        OriginEntry selected = getSelectedEntry();
        if (chooseBtn != null) {
            boolean canChoose = selected != null && selected.isSelectable() && !submitted;
            chooseBtn.active = canChoose;
            if (!canChoose && !submitted) {
                chooseBtn.setTooltip(Tooltip.create(selected == null
                        ? Component.translatable("gui.originsguiplus.choose.none_matching")
                        : Component.translatable("gui.originsguiplus.choose.unchoosable")));
            } else {
                chooseBtn.setTooltip(null);
            }
        }
        if (clearFiltersBtn != null) {
            clearFiltersBtn.visible = filteredEntries.isEmpty();
            clearFiltersBtn.active = filteredEntries.isEmpty();
        }
    }

    private void navigate(int delta) {
        int count = filteredEntries.size();
        if (count <= 1) {
            return;
        }
        int next = stepIndex(selectedFilteredIndex, delta, count, OriginsGuiPlusConfig.WRAP_AROUND_NAVIGATION.get());
        if (next != selectedFilteredIndex) {
            selectedFilteredIndex = next;
            playClickSound();
            onSelectionChanged(true);
        }
    }

    public static int stepIndex(int current, int delta, int count, boolean wrap) {
        if (count <= 0) {
            return -1;
        }
        if (current < 0 || current >= count) {
            return 0;
        }
        int next = current + delta;
        if (wrap) {
            return ((next % count) + count) % count;
        }
        return Math.max(0, Math.min(count - 1, next));
    }

    private void selectByIndex(int index) {
        if (index >= 0 && index < filteredEntries.size() && index != selectedFilteredIndex) {
            selectedFilteredIndex = index;
            playClickSound();
            onSelectionChanged(true);
        }
    }

    private void selectRandomTile() {
        if (cache == null || !cache.hasRandomOption()) {
            return;
        }
        if (!searchQuery.isEmpty() || impactFilter != null) {
            resetFilterState();
            rebuildFilteredList(false);
        }
        for (int i = 0; i < filteredEntries.size(); i++) {
            if (filteredEntries.get(i).random()) {
                selectByIndex(i);
                return;
            }
        }
    }

    private void cycleImpactFilter() {
        impactFilter = impactFilter == null ? Impact.NONE : switch (impactFilter) {
            case NONE -> Impact.LOW;
            case LOW -> Impact.MEDIUM;
            case MEDIUM -> Impact.HIGH;
            case HIGH -> null;
        };
        if (impactFilterBtn != null) {
            impactFilterBtn.setMessage(getImpactFilterLabel());
        }
        rebuildFilteredList(true);
    }

    /** Clears query and impact filter without triggering a rebuild per field. */
    private void resetFilterState() {
        searchQuery = "";
        impactFilter = null;
        if (searchBox != null) {
            searchBox.setValue("");
            searchBox.setFocused(false);
        }
        if (impactFilterBtn != null) {
            impactFilterBtn.setMessage(getImpactFilterLabel());
        }
    }

    private void clearFilters() {
        resetFilterState();
        if (getFocused() == searchBox) {
            setFocused(null);
        }
        rebuildFilteredList(true);
    }

    private void confirmSelection() {
        OriginEntry selected = getSelectedEntry();
        if (submitted || selected == null || !selected.isSelectable()) {
            return;
        }
        Holder<OriginLayer> layerHolder = layerList.get(currentLayerIndex);
        ResourceLocation layerId = layerHolder.unwrap()
                .map(ResourceKey::location, layer -> {
                    var reg = OriginsAPI.getLayersRegistry(null);
                    return reg != null ? reg.getResourceKey(layer).map(ResourceKey::location).orElse(null) : null;
                });
        if (layerId == null) {
            OriginsGuiPlusMod.LOGGER.error("Cannot submit origin selection: missing layer registry key");
            return;
        }

        if (selected.random()) {
            OriginsCommon.CHANNEL.send(PacketDistributor.SERVER.noArg(), new C2SChooseRandomOrigin(layerId));
        } else {
            Optional<ResourceKey<Origin>> originKey = selected.originHolder().unwrap()
                    .map(Optional::of, origin -> {
                        var reg = OriginsAPI.getOriginsRegistry(null);
                        return reg != null ? reg.getResourceKey(origin) : Optional.empty();
                    });
            if (originKey.isEmpty()) {
                OriginsGuiPlusMod.LOGGER.error("Unregistered origin found for layer {}: {}", layerId, selected.originHolder());
                return;
            }
            OriginsCommon.CHANNEL.send(PacketDistributor.SERVER.noArg(), new C2SChooseOrigin(layerId, originKey.get().location()));
        }
        // Guards against a double submit (Enter + click in the same frame) before the next screen opens.
        submitted = true;
        updateControlStates();
        openHandoffScreen();
    }

    /**
     * Keeps the completed chooser visible while Origins waits for the authoritative confirmation packet. The
     * wrapper remains a real {@link io.github.apace100.origins.screen.WaitForNextLayerScreen}, so Origins advances
     * it normally and integration code can safely recognize the protocol state.
     */
    private void openHandoffScreen() {
        Minecraft mc = Minecraft.getInstance();
        OriginsPlusWaitForNextLayerScreen wait = new OriginsPlusWaitForNextLayerScreen(
                layerList, currentLayerIndex, showDirtBackground, this);
        retainedForHandoff = true;
        mc.setScreen(wait);
        // A ScreenEvent listener may cancel or replace the transition. Do not strand preview resources if it does.
        if (mc.screen != wait) {
            releaseAfterHandoff();
        }
    }

    @Nullable
    private OriginEntry getSelectedEntry() {
        if (selectedFilteredIndex < 0 || selectedFilteredIndex >= filteredEntries.size()) {
            return null;
        }
        return filteredEntries.get(selectedFilteredIndex);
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
        // Origins' badge tooltips cycle on this ticks-based clock.
        this.time = seconds * 20.0F;
        this.renderBackground(g);

        GuiRenderUtils.sprite(g, "header", m.headerBar);
        int titleY = m.titleArea.y + (m.titleArea.h - this.font.lineHeight) / 2 + 1;
        GuiRenderUtils.text(g, this.font, GuiRenderUtils.truncate(this.font, buildHeaderTitle().copy().withStyle(ChatFormatting.BOLD), m.titleArea.w),
                m.titleArea.x, titleY, ThemeColor.TITLE);

        OriginEntry selected = getSelectedEntry();
        previewRenderer.render(g, this.font, m.previewStage.x, m.previewStage.y, m.previewStage.w, m.previewStage.h,
                mouseX, mouseY, seconds, selected);

        if (filteredEntries.isEmpty()) {
            GuiRenderUtils.sprite(g, "details", m.detailsPanel);
            int centerX = m.detailsPanel.x + m.detailsPanel.w / 2;
            int centerY = m.detailsPanel.y + m.detailsPanel.h / 2 - 20;
            GuiRenderUtils.centeredText(g, this.font, Component.translatable("gui.originsguiplus.empty.title").withStyle(ChatFormatting.BOLD),
                    centerX, centerY, ThemeColor.EMPTY_TITLE);
            GuiRenderUtils.centeredText(g, this.font, Component.translatable("gui.originsguiplus.empty.subtitle"),
                    centerX, centerY + 13, ThemeColor.EMPTY_TEXT);
        } else {
            boolean multiNs = cache != null && cache.hasMultipleNamespaces();
            Component randomList = cache != null ? cache.randomOriginsListText() : Component.empty();
            powersPanel.render(g, this.font, m, selected, randomList, multiNs, mouseX, mouseY);
        }

        dockWidget.render(g, this.font, m, filteredEntries, selectedFilteredIndex, mouseX, mouseY);
        if (dockLeftBtn != null && dockRightBtn != null) {
            dockLeftBtn.active = dockWidget.canScrollLeft();
            dockRightBtn.active = dockWidget.canScrollRight();
        }

        // Every registered widget, including ones injected by ScreenEvent.Init.Post (e.g. Runic Races' < Back).
        adoptHeaderWidgets();
        for (var renderable : this.renderables) {
            renderable.render(g, mouseX, mouseY, partialTick);
        }

        boolean shown = dockWidget.renderTooltip(g, this.font, filteredEntries, mouseX, mouseY, this.width);
        if (!shown) {
            powersPanel.renderTooltips(g, this.font, selected, mouseX, mouseY, this.width, this.time);
        }
    }

    private Component buildHeaderTitle() {
        Component base = this.getTitleText();
        if (layerList.size() > 1) {
            return Component.translatable("gui.originsguiplus.layer_progress", base, currentLayerIndex + 1, layerList.size());
        }
        return base;
    }

    @Override
    public void removed() {
        if (!retainedForHandoff) {
            previewRenderer.close();
        }
        super.removed();
    }

    /** Called exactly once when the wait wrapper stops presenting this chooser. */
    void releaseAfterHandoff() {
        if (retainedForHandoff) {
            retainedForHandoff = false;
            previewRenderer.close();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (searchBox != null && searchBox.isFocused() && !searchBox.isMouseOver(mouseX, mouseY)) {
            searchBox.setFocused(false);
            if (getFocused() == searchBox) {
                setFocused(null);
            }
        }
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
        return dockWidget.mouseClicked(mouseX, mouseY, button, m, filteredEntries, this::selectByIndex);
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
        boolean searchFocused = searchBox != null && searchBox.isFocused();

        if (searchBox != null && keyCode == GLFW.GLFW_KEY_F && hasControlDown()) {
            setFocused(searchBox);
            searchBox.setFocused(true);
            return true;
        }
        if (searchBox != null && !searchFocused && keyCode == GLFW.GLFW_KEY_SLASH) {
            setFocused(searchBox);
            searchBox.setFocused(true);
            return true;
        }
        // Esc clears/unfocuses the search first; this screen never closes on Esc (Origins requires a choice).
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && searchBox != null && (searchFocused || !searchQuery.isEmpty())) {
            searchBox.setValue("");
            searchBox.setFocused(false);
            setFocused(null);
            return true;
        }
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                searchBox.setFocused(false);
                setFocused(null);
                return true;
            }
            if (super.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }

        if (keyCode == GLFW.GLFW_KEY_LEFT || (!searchFocused && keyCode == GLFW.GLFW_KEY_A)) {
            navigate(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || (!searchFocused && keyCode == GLFW.GLFW_KEY_D)) {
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
        if (!searchFocused && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)
                && !(getFocused() instanceof Button)) {
            OriginEntry selected = getSelectedEntry();
            if (selected != null && selected.isSelectable() && !submitted) {
                playClickSound();
                confirmSelection();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private Component getImpactFilterLabel() {
        if (impactFilter == null) {
            return Component.translatable("gui.originsguiplus.filter.impact.all");
        }
        return Component.translatable("gui.originsguiplus.filter.impact.value", impactFilter.getTextComponent());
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

    private static boolean isRunicRaceLayer(Holder<OriginLayer> layer) {
        return layer != null && layer.unwrapKey()
                .map(k -> RUNIC_RACE_LAYER_ID.equals(k.location()))
                .orElse(false);
    }

    private static void playClickSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
