package com.otectus.originsguiplus;

import com.otectus.originsguiplus.client.data.VisualPreviewProfile;
import com.otectus.originsguiplus.client.screen.OriginDockWidget;
import com.otectus.originsguiplus.client.screen.OriginsPlusChooseScreen;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NavigationAndFilterMathTest {

    @Test
    void wrapAroundNavigationStepping() {
        assertEquals(0, OriginsPlusChooseScreen.stepIndex(4, 1, 5, true));
        assertEquals(4, OriginsPlusChooseScreen.stepIndex(0, -1, 5, true));
        assertEquals(2, OriginsPlusChooseScreen.stepIndex(1, 1, 5, true));
        assertEquals(-1, OriginsPlusChooseScreen.stepIndex(0, 1, 0, true));
    }

    @Test
    void clampedNavigationStepping() {
        assertEquals(4, OriginsPlusChooseScreen.stepIndex(4, 1, 5, false));
        assertEquals(0, OriginsPlusChooseScreen.stepIndex(0, -1, 5, false));
        assertEquals(3, OriginsPlusChooseScreen.stepIndex(2, 1, 5, false));
    }

    @Test
    void dockScrollClampsWithinRange() {
        assertEquals(0.0F, OriginDockWidget.clampScroll(-50.0F, 120), 0.001F);
        assertEquals(120.0F, OriginDockWidget.clampScroll(300.0F, 120), 0.001F);
        assertEquals(0.0F, OriginDockWidget.clampScroll(40.0F, 0), 0.001F);
    }

    @Test
    void previewScaleClampsSafely() {
        assertEquals(1.0F, VisualPreviewProfile.clampPreviewScale(Float.NaN), 0.001F);
        assertEquals(1.0F, VisualPreviewProfile.clampPreviewScale(-2.0F), 0.001F);
        assertEquals(VisualPreviewProfile.MIN_PREVIEW_SCALE, VisualPreviewProfile.clampPreviewScale(0.01F), 0.001F);
        assertEquals(VisualPreviewProfile.MAX_PREVIEW_SCALE, VisualPreviewProfile.clampPreviewScale(12.0F), 0.001F);
        assertEquals(0.65F, VisualPreviewProfile.clampPreviewScale(0.65F), 0.001F);
    }
}
