package com.otectus.originsguiplus.client;

import com.otectus.originsguiplus.OriginsGuiPlusMod;
import com.otectus.originsguiplus.client.api.ExternalSelectionHandoff;
import com.otectus.originsguiplus.client.compat.PreviewRootMappings;
import com.otectus.originsguiplus.client.preview.PreviewPlayer;
import com.otectus.originsguiplus.client.screen.OriginsPlusChooseScreen;
import com.otectus.originsguiplus.client.screen.OriginsPlusViewScreen;
import com.otectus.originsguiplus.client.theme.GuiThemeLoader;
import com.otectus.originsguiplus.config.OriginsGuiPlusConfig;
import com.otectus.originsguiplus.mixin.ChooseOriginScreenAccessor;
import com.otectus.originsguiplus.mixin.OriginDisplayScreenAccessor;
import io.github.apace100.origins.screen.ChooseOriginScreen;
import io.github.apace100.origins.screen.ViewOriginScreen;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.List;

/**
 * Client wiring: swaps Origins' selection and view screens for Origins GUI+'s subclasses via
 * {@link ScreenEvent.Opening}, registers the theme and preview-mapping resource listeners, and keeps the
 * preview stand-in's name tag hidden.
 */
public final class ClientScreenHooks {
    private ClientScreenHooks() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, ClientScreenHooks::onScreenOpening);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ClientScreenHooks::onRenderNameTag);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ClientScreenHooks::onScreenInitPost);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientScreenHooks::onRegisterReloadListeners);
    }

    private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new GuiThemeLoader());
        event.registerReloadListener(new PreviewRootMappings());
    }

    /** Runs after other mods' Init.Post listeners so their header buttons can be fitted into the layout. */
    private static void onScreenInitPost(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof OriginsPlusChooseScreen screen) {
            screen.adoptHeaderWidgets();
        }
    }

    /** The stand-in shares the player's profile; without this its name would float over the preview. */
    private static void onRenderNameTag(RenderNameTagEvent event) {
        if (event.getEntity() instanceof PreviewPlayer) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static void onScreenOpening(ScreenEvent.Opening event) {
        Screen newScreen = event.getNewScreen();
        if (newScreen == null) {
            return;
        }

        if (newScreen.getClass() == ChooseOriginScreen.class
                && OriginsGuiPlusConfig.ENABLE_CUSTOM_SELECTION_GUI.get()) {
            ChooseOriginScreenAccessor chooseAccessor = (ChooseOriginScreenAccessor) newScreen;
            int maxSelection = chooseAccessor.originsguiplus$getMaxSelection();
            if (maxSelection <= 0) {
                return;
            }
            List<Holder<OriginLayer>> layerList = chooseAccessor.originsguiplus$getLayerList();
            int currentLayerIndex = chooseAccessor.originsguiplus$getCurrentLayerIndex();
            if (layerList == null || currentLayerIndex < 0 || currentLayerIndex >= layerList.size()) {
                OriginsGuiPlusMod.LOGGER.warn("Skipping custom ChooseOriginScreen replacement due to invalid layer state: index={}, size={}",
                        currentLayerIndex, layerList == null ? -1 : layerList.size());
                return;
            }
            if (ExternalSelectionHandoff.isExternallyHosted(layerList)) {
                return;
            }
            boolean showDirtBackground = ((OriginDisplayScreenAccessor) newScreen).originsguiplus$getShowDirtBackground();
            event.setNewScreen(new OriginsPlusChooseScreen(layerList, currentLayerIndex, showDirtBackground));
            return;
        }

        if (newScreen.getClass() == ViewOriginScreen.class
                && OriginsGuiPlusConfig.APPLY_TO_VIEW_ORIGIN_SCREEN.get()) {
            event.setNewScreen(new OriginsPlusViewScreen());
        }
    }
}
