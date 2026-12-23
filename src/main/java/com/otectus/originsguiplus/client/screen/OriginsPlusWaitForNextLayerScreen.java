package com.otectus.originsguiplus.client.screen;

import io.github.apace100.origins.screen.WaitForNextLayerScreen;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;

import java.util.List;

/**
 * Origins' authoritative between-layer wait state with the completed GUI+ chooser retained as its backdrop.
 * Input intentionally remains the empty wait screen's input: the submitted choice cannot be changed in flight.
 */
public final class OriginsPlusWaitForNextLayerScreen extends WaitForNextLayerScreen {
    private final OriginsPlusChooseScreen outgoing;

    OriginsPlusWaitForNextLayerScreen(List<Holder<OriginLayer>> layerList, int currentLayerIndex,
                                       boolean showDirtBackground, OriginsPlusChooseScreen outgoing) {
        super(layerList, currentLayerIndex, showDirtBackground);
        this.outgoing = outgoing;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        outgoing.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        outgoing.releaseAfterHandoff();
        super.removed();
    }
}
