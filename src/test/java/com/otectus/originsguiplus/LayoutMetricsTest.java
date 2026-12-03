package com.otectus.originsguiplus;

import com.otectus.originsguiplus.client.screen.LayoutMetrics;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutMetricsTest {

    private static final int[][] RESOLUTIONS = {
            {427, 240},   // 854x480 @ GUI scale 2
            {480, 270},   // 1920x1080 @ GUI scale 4
            {640, 360},   // 1920x1080 @ GUI scale 3
            {960, 540},   // 1920x1080 @ GUI scale 2
            {1920, 1080}  // 4K @ GUI scale 2
    };

    @Test
    void allZonesRemainWithinScreenAndNeverOverlap() {
        for (int[] res : RESOLUTIONS) {
            for (boolean reserveBack : new boolean[]{false, true}) {
                for (boolean search : new boolean[]{false, true}) {
                    for (boolean random : new boolean[]{false, true}) {
                        for (boolean close : new boolean[]{false, true}) {
                            verifyLayout(res[0], res[1], reserveBack, search, random, close);
                        }
                    }
                }
            }
        }
    }

    private void verifyLayout(
            int w, int h,
            boolean reserveBack,
            boolean search,
            boolean random,
            boolean close
    ) {
        LayoutMetrics m = LayoutMetrics.compute(w, h, reserveBack, search, random, close);

        List<LayoutMetrics.Rect> allBoxes = new ArrayList<>();
        allBoxes.add(m.headerBar);
        allBoxes.add(m.leftArrowBtn);
        allBoxes.add(m.rightArrowBtn);
        allBoxes.add(m.previewPanel);
        allBoxes.add(m.detailsPanel);
        allBoxes.add(m.chooseBtn);
        allBoxes.add(m.dockBar);

        for (LayoutMetrics.Rect r : allBoxes) {
            assertTrue(r.w() > 0 && r.h() > 0, "Positive dimensions expected at " + w + "x" + h + ": " + r);
            assertTrue(r.x() >= 0 && r.y() >= 0 && r.right() <= w && r.bottom() <= h,
                    "Rect must fit in " + w + "x" + h + ": " + r);
        }

        // Major top-level zones must not overlap
        assertNoOverlap(m.headerBar, m.previewPanel);
        assertNoOverlap(m.headerBar, m.detailsPanel);
        assertNoOverlap(m.headerBar, m.leftArrowBtn);
        assertNoOverlap(m.headerBar, m.rightArrowBtn);

        assertNoOverlap(m.dockBar, m.previewPanel);
        assertNoOverlap(m.dockBar, m.chooseBtn);
        assertNoOverlap(m.dockBar, m.leftArrowBtn);
        assertNoOverlap(m.dockBar, m.rightArrowBtn);

        assertNoOverlap(m.previewPanel, m.detailsPanel);
        assertNoOverlap(m.previewPanel, m.chooseBtn);
        assertNoOverlap(m.detailsPanel, m.chooseBtn);
        assertNoOverlap(m.leftArrowBtn, m.previewPanel);
        assertNoOverlap(m.rightArrowBtn, m.detailsPanel);

        // Preview sub-elements
        assertNoOverlap(m.previewStage, m.autoRotateBtn);
        assertNoOverlap(m.previewStage, m.armorBtn);
        assertNoOverlap(m.previewStage, m.resetCameraBtn);
        assertNoOverlap(m.autoRotateBtn, m.armorBtn);
        assertNoOverlap(m.armorBtn, m.resetCameraBtn);

        // Details sub-elements
        assertNoOverlap(m.detailsHeader, m.powersViewport);
        assertNoOverlap(m.powersViewport, m.scrollbarTrack);
        assertTrue(m.powersViewport.w() >= 60 && m.powersViewport.h() >= 30);

        // Dock sub-elements
        assertNoOverlap(m.dockLeftArrow, m.dockViewport);
        assertNoOverlap(m.dockViewport, m.dockRightArrow);
        assertNoOverlap(m.dockRightArrow, m.dockCounter);

        // Header sub-elements, including the reserved add-on Back slot
        List<LayoutMetrics.Rect> headerParts = new ArrayList<>();
        headerParts.add(m.titleArea);
        if (search) {
            assertTrue(m.searchBox.w() >= 64 && m.searchBox.h() >= 18);
            assertTrue(m.impactFilterBtn.w() >= 60 && m.impactFilterBtn.h() >= 20);
            headerParts.add(m.searchBox);
            headerParts.add(m.impactFilterBtn);
        }
        if (random) {
            assertTrue(m.randomBtn.w() >= 40);
            headerParts.add(m.randomBtn);
        }
        if (close) {
            assertTrue(m.closeBtn.w() == 20 && m.closeBtn.h() == 20);
            headerParts.add(m.closeBtn);
        }
        for (int i = 0; i < headerParts.size(); i++) {
            for (int j = i + 1; j < headerParts.size(); j++) {
                assertNoOverlap(headerParts.get(i), headerParts.get(j));
            }
        }
        if (reserveBack) {
            LayoutMetrics.Rect back = m.backBtn;
            assertTrue(back.w() >= 40 && back.h() == 20, "Back slot too small: " + back);
            assertTrue(back.x() >= m.headerBar.x() && back.right() <= m.headerBar.right()
                    && back.y() >= m.headerBar.y() && back.bottom() <= m.headerBar.bottom(), "Back slot outside header: " + back);
            for (LayoutMetrics.Rect part : headerParts) {
                assertNoOverlap(back, part);
            }
        }
    }

    private static void assertNoOverlap(LayoutMetrics.Rect a, LayoutMetrics.Rect b) {
        assertFalse(a.intersects(b), "Unexpected overlap between " + a + " and " + b);
    }
}
