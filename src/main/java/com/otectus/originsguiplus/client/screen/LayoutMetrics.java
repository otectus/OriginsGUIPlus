package com.otectus.originsguiplus.client.screen;

/**
 * Pure, resolution-independent geometry calculator for the 3-zone Origins GUI+ layout.
 */
public final class LayoutMetrics {

    public static final class Rect {
        public final int x;
        public final int y;
        public final int w;
        public final int h;

        public Rect(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public int x() { return x; }
        public int y() { return y; }
        public int w() { return w; }
        public int h() { return h; }
        public int right() { return x + w; }
        public int bottom() { return y + h; }

        public boolean contains(double px, double py) {
            return px >= x && px < right() && py >= y && py < bottom();
        }

        public boolean intersects(Rect other) {
            return this.x < other.right() && this.right() > other.x
                    && this.y < other.bottom() && this.bottom() > other.y;
        }

        @Override
        public String toString() {
            return "Rect[x=" + x + ", y=" + y + ", w=" + w + ", h=" + h + "]";
        }
    }

    public final int screenW;
    public final int screenH;

    // Zone 1: Header
    public final Rect headerBar;
    public final Rect titleArea;
    public final Rect searchBox;
    public final Rect impactFilterBtn;
    public final Rect randomBtn;
    public final Rect closeBtn;
    /** Slot for an add-on's header button (Runic Races' "< Back"); zero-width when not reserved. */
    public final Rect backBtn;

    // Zone 2: Center stage
    public final Rect leftArrowBtn;
    public final Rect rightArrowBtn;
    public final Rect previewPanel;
    public final Rect previewStage;
    public final Rect autoRotateBtn;
    public final Rect armorBtn;
    public final Rect resetCameraBtn;

    public final Rect detailsPanel;
    public final Rect detailsHeader;
    public final Rect powersViewport;
    public final Rect scrollbarTrack;
    public final Rect chooseBtn;

    // Zone 3: Bottom dock
    public final Rect dockBar;
    public final Rect dockLeftArrow;
    public final Rect dockRightArrow;
    public final Rect dockViewport;
    public final Rect dockCounter;
    public final int dockTileSize;
    public final int dockTileGap;

    private LayoutMetrics(
            int screenW, int screenH,
            Rect headerBar, Rect titleArea, Rect searchBox, Rect impactFilterBtn, Rect randomBtn, Rect closeBtn, Rect backBtn,
            Rect leftArrowBtn, Rect rightArrowBtn,
            Rect previewPanel, Rect previewStage, Rect autoRotateBtn, Rect armorBtn, Rect resetCameraBtn,
            Rect detailsPanel, Rect detailsHeader, Rect powersViewport, Rect scrollbarTrack, Rect chooseBtn,
            Rect dockBar, Rect dockLeftArrow, Rect dockRightArrow, Rect dockViewport, Rect dockCounter,
            int dockTileSize, int dockTileGap
    ) {
        this.screenW = screenW;
        this.screenH = screenH;
        this.headerBar = headerBar;
        this.titleArea = titleArea;
        this.searchBox = searchBox;
        this.impactFilterBtn = impactFilterBtn;
        this.randomBtn = randomBtn;
        this.closeBtn = closeBtn;
        this.backBtn = backBtn;
        this.leftArrowBtn = leftArrowBtn;
        this.rightArrowBtn = rightArrowBtn;
        this.previewPanel = previewPanel;
        this.previewStage = previewStage;
        this.autoRotateBtn = autoRotateBtn;
        this.armorBtn = armorBtn;
        this.resetCameraBtn = resetCameraBtn;
        this.detailsPanel = detailsPanel;
        this.detailsHeader = detailsHeader;
        this.powersViewport = powersViewport;
        this.scrollbarTrack = scrollbarTrack;
        this.chooseBtn = chooseBtn;
        this.dockBar = dockBar;
        this.dockLeftArrow = dockLeftArrow;
        this.dockRightArrow = dockRightArrow;
        this.dockViewport = dockViewport;
        this.dockCounter = dockCounter;
        this.dockTileSize = dockTileSize;
        this.dockTileGap = dockTileGap;
    }

    public static LayoutMetrics compute(
            int screenW,
            int screenH,
            boolean reserveTopLeftBack,
            boolean hasSearchAndFilters,
            boolean hasRandomButton,
            boolean hasCloseButton
    ) {
        int safeW = Math.max(360, screenW);
        int safeH = Math.max(220, screenH);

        int outerPad = safeH < 280 ? 6 : 10;
        int sectionGap = safeH < 280 ? 5 : 8;
        int headerH = safeH < 280 ? 24 : 28;
        int dockH = safeH < 280 ? 34 : 42;

        // Zone 1: Header Bar
        Rect headerBar = new Rect(outerPad, outerPad, safeW - outerPad * 2, headerH);
        int controlY = headerBar.y + (headerH - 20) / 2;
        int cursorRight = headerBar.right() - 4;

        // Left-hand header slot, vertically aligned with the right-hand controls and inside the frame.
        Rect backBtn = new Rect(headerBar.x + 4, controlY, 0, 0);
        int leftAnchor = headerBar.x + 8;
        if (reserveTopLeftBack) {
            backBtn = new Rect(headerBar.x + 5, controlY, safeW < 500 ? 44 : 50, 20);
            leftAnchor = backBtn.right() + 6;
        }

        Rect closeBtn = new Rect(cursorRight, controlY, 0, 0);
        if (hasCloseButton) {
            closeBtn = new Rect(cursorRight - 20, controlY, 20, 20);
            cursorRight = closeBtn.x - 4;
        }

        Rect randomBtn = new Rect(cursorRight, controlY, 0, 0);
        if (hasRandomButton) {
            int rw = safeW < 500 ? 44 : 52;
            randomBtn = new Rect(cursorRight - rw, controlY, rw, 20);
            cursorRight = randomBtn.x - 4;
        }

        Rect impactFilterBtn = new Rect(cursorRight, controlY, 0, 0);
        Rect searchBox = new Rect(cursorRight, controlY + 1, 0, 0);
        if (hasSearchAndFilters) {
            int iw = safeW < 500 ? 62 : 82;
            impactFilterBtn = new Rect(cursorRight - iw, controlY, iw, 20);
            cursorRight = impactFilterBtn.x - 4;

            int minTitleW = safeW < 500 ? 96 : 130;
            int maxSearchW = Math.max(64, cursorRight - leftAnchor - minTitleW - 6);
            int sw = Math.min(safeW < 500 ? 104 : 156, maxSearchW);
            searchBox = new Rect(cursorRight - sw, controlY + 1, sw, 18);
            cursorRight = searchBox.x - 6;
        }

        int titleLeft = leftAnchor;
        int titleW = Math.max(40, cursorRight - titleLeft);
        Rect titleArea = new Rect(titleLeft, headerBar.y, titleW, headerBar.h);

        // Zone 3: Bottom Dock
        Rect dockBar = new Rect(outerPad, safeH - outerPad - dockH, safeW - outerPad * 2, dockH);
        int dockTileSize = safeH < 280 ? 24 : 28;
        int dockTileGap = 4;
        int dockArrowW = 16;
        int dockTileY = dockBar.y + (dockH - dockTileSize) / 2;
        int counterW = safeW < 500 ? 38 : 48;

        Rect dockLeftArrow = new Rect(dockBar.x + 6, dockTileY, dockArrowW, dockTileSize);
        Rect dockCounter = new Rect(dockBar.right() - 6 - counterW, dockTileY, counterW, dockTileSize);
        Rect dockRightArrow = new Rect(dockCounter.x - 4 - dockArrowW, dockTileY, dockArrowW, dockTileSize);
        Rect dockViewport = new Rect(
                dockLeftArrow.right() + 4,
                dockBar.y + 3,
                Math.max(40, dockRightArrow.x - 4 - (dockLeftArrow.right() + 4)),
                dockBar.h - 6
        );

        // Zone 2: Center Stage
        int centerTop = headerBar.bottom() + sectionGap;
        int centerBottom = dockBar.y - sectionGap;
        int centerH = Math.max(100, centerBottom - centerTop);

        int maxStageSpan = Math.min(safeW - outerPad * 2, 920);
        int stageLeftBound = (safeW - maxStageSpan) / 2;
        int stageRightBound = stageLeftBound + maxStageSpan;

        int sideArrowW = safeW < 500 ? 18 : 22;
        int sideArrowH = safeH < 280 ? 28 : 34;
        int sideArrowY = centerTop + (centerH - sideArrowH) / 2;
        int sideGap = safeW < 500 ? 5 : 8;

        Rect leftArrowBtn = new Rect(stageLeftBound, sideArrowY, sideArrowW, sideArrowH);
        Rect rightArrowBtn = new Rect(stageRightBound - sideArrowW, sideArrowY, sideArrowW, sideArrowH);

        int innerLeft = leftArrowBtn.right() + sideGap;
        int innerRight = rightArrowBtn.x - sideGap;
        int innerW = Math.max(240, innerRight - innerLeft);
        int colGap = safeW < 500 ? 6 : 10;

        int previewW = clamp(Math.round(innerW * 0.37F), 120, 300);
        int detailsW = Math.max(120, innerW - previewW - colGap);

        Rect previewPanel = new Rect(innerLeft, centerTop, previewW, centerH);
        int controlsH = 20;
        int controlsGap = 4;
        Rect previewStage = new Rect(previewPanel.x, previewPanel.y, previewPanel.w, Math.max(60, centerH - controlsH - controlsGap));

        int ctrlY = previewStage.bottom() + controlsGap;
        int btnGap = 3;
        int availCtrlW = previewW - btnGap * 2;
        int btn1W = availCtrlW / 3;
        int btn2W = availCtrlW / 3;
        int btn3W = availCtrlW - btn1W - btn2W;
        Rect autoRotateBtn = new Rect(previewPanel.x, ctrlY, btn1W, controlsH);
        Rect armorBtn = new Rect(autoRotateBtn.right() + btnGap, ctrlY, btn2W, controlsH);
        Rect resetCameraBtn = new Rect(armorBtn.right() + btnGap, ctrlY, btn3W, controlsH);

        int detailsX = previewPanel.right() + colGap;
        int chooseH = 20;
        int chooseGap = 4;
        int detailsBoxH = Math.max(70, centerH - chooseH - chooseGap);
        Rect detailsPanel = new Rect(detailsX, centerTop, detailsW, detailsBoxH);
        int detailsHeaderH = safeH < 280 ? 30 : 34;
        int detailsPad = 8; // clears theme frames up to 8px (Stoneborn corner flourishes)
        Rect detailsHeader = new Rect(detailsPanel.x + detailsPad, detailsPanel.y + 6, detailsPanel.w - detailsPad * 2, detailsHeaderH);

        int vpTop = detailsHeader.bottom() + 4;
        int vpH = Math.max(30, detailsPanel.bottom() - detailsPad - vpTop);
        int scrollW = 8;
        Rect powersViewport = new Rect(detailsPanel.x + detailsPad, vpTop,
                Math.max(60, detailsPanel.w - detailsPad * 2 - scrollW - 3), vpH);
        Rect scrollbarTrack = new Rect(powersViewport.right() + 3, vpTop, scrollW, vpH);
        Rect chooseBtn = new Rect(detailsX, detailsPanel.bottom() + chooseGap, detailsW, chooseH);

        return new LayoutMetrics(
                safeW, safeH,
                headerBar, titleArea, searchBox, impactFilterBtn, randomBtn, closeBtn, backBtn,
                leftArrowBtn, rightArrowBtn,
                previewPanel, previewStage, autoRotateBtn, armorBtn, resetCameraBtn,
                detailsPanel, detailsHeader, powersViewport, scrollbarTrack, chooseBtn,
                dockBar, dockLeftArrow, dockRightArrow, dockViewport, dockCounter,
                dockTileSize, dockTileGap
        );
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
