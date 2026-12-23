package com.otectus.originsguiplus;

import com.otectus.originsguiplus.client.screen.OriginsPlusWaitForNextLayerScreen;
import io.github.apace100.origins.screen.WaitForNextLayerScreen;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandoffScreenContractTest {
    @Test
    void visualHandoffKeepsOriginsProtocolTypeWithoutForwardingChooserInput() {
        assertTrue(WaitForNextLayerScreen.class.isAssignableFrom(OriginsPlusWaitForNextLayerScreen.class));
        Set<String> overrides = Arrays.stream(OriginsPlusWaitForNextLayerScreen.class.getDeclaredMethods())
                .map(method -> method.getName())
                .collect(Collectors.toSet());
        assertTrue(overrides.contains("render"));
        assertTrue(overrides.contains("isPauseScreen"));
        assertTrue(overrides.contains("removed"));
        assertFalse(overrides.contains("mouseClicked"));
        assertFalse(overrides.contains("keyPressed"));
    }
}
