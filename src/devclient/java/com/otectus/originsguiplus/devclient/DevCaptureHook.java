package com.otectus.originsguiplus.devclient;

import com.otectus.originsguiplus.OriginsGuiPlusMod;
import com.otectus.originsguiplus.client.screen.OriginsPlusChooseScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-client-only visual check (the devclient source set is never packaged). Inert unless the JVM runs with
 * {@code -Doriginsguiplus.dev.capture=<dir>}: it creates a fresh world, waits for the Origins chooser, steps
 * through every origin at several GUI scales, optionally enables a resource pack named by
 * {@code -Doriginsguiplus.dev.pack=<pack id>}, saves the game's own framebuffer to {@code <dir>/screenshots},
 * then quits.
 */
@Mod.EventBusSubscriber(modid = OriginsGuiPlusMod.MOD_ID, value = Dist.CLIENT)
public final class DevCaptureHook {
    private static final String DIR = System.getProperty("originsguiplus.dev.capture");
    private static final String PACK = System.getProperty("originsguiplus.dev.pack");
    /** Optional Runic Races flow: pick this family (e.g. "bestial"), then capture every race on the race layer. */
    private static final String FAMILY = System.getProperty("originsguiplus.dev.family");

    private static Object flowScreen;
    private static Object lastLoggedScreen;

    private static boolean worldRequested;
    private static final List<Runnable> steps = new ArrayList<>();
    private static int stepIndex;
    private static int waitTicks;
    private static boolean scripted;

    private DevCaptureHook() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (DIR == null || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Object screenNow = mc.screen;
        if (screenNow != lastLoggedScreen) {
            lastLoggedScreen = screenNow;
            OriginsGuiPlusMod.LOGGER.info("[dev capture] screen -> {}", screenNow == null ? "none" : screenNow.getClass().getName());
        }
        if (!worldRequested && mc.screen instanceof TitleScreen) {
            worldRequested = true;
            String name = "ogp_capture_" + System.currentTimeMillis();
            mc.createWorldOpenFlows().createFreshLevel(name,
                    new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(20261203L, false, false),
                    WorldPresets::createNormalWorldDimensions);
            return;
        }
        if (FAMILY != null) {
            familyFlow(mc);
            return;
        }
        if (!(mc.screen instanceof OriginsPlusChooseScreen) && !scripted) {
            return;
        }
        if (!scripted) {
            scripted = true;
            buildScript(mc);
            waitTicks = 80; // skins, chunks and the first theme reload settle
        }
        if (waitTicks-- > 0) {
            return;
        }
        if (stepIndex < steps.size()) {
            steps.get(stepIndex++).run();
        }
    }

    private static void buildScript(Minecraft mc) {
        for (int scale : new int[]{2, 3, 4, 1}) {
            steps.add(() -> setScale(mc, scale));
            steps.add(() -> shot(mc, "scale" + scale + "_initial"));
        }
        steps.add(() -> setScale(mc, 2));
        for (int i = 0; i < 10; i++) {
            int idx = i;
            steps.add(() -> {
                if (mc.screen != null) {
                    mc.screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
                }
                waitTicks = 15;
            });
            steps.add(() -> shot(mc, "scale2_origin" + (idx + 1)));
        }
        if (PACK != null) {
            steps.add(() -> {
                var repo = mc.getResourcePackRepository();
                List<String> selected = new ArrayList<>(repo.getSelectedIds());
                if (!selected.contains(PACK)) {
                    selected.add(PACK);
                }
                repo.setSelected(selected);
                mc.reloadResourcePacks();
                waitTicks = 200;
            });
            steps.add(() -> shot(mc, "pack_scale2"));
            steps.add(() -> setScale(mc, 3));
            steps.add(() -> shot(mc, "pack_scale3"));
        }
        steps.add(mc::stop);
    }

    /** Per chooser screen: race layer → capture each race and quit; family layer → pick FAMILY; else pick the first. */
    private static void familyFlow(Minecraft mc) {
        if (!(mc.screen instanceof OriginsPlusChooseScreen screen)) {
            return;
        }
        if (screen != flowScreen) {
            flowScreen = screen;
            steps.clear();
            stepIndex = 0;
            waitTicks = 60;
            setScale(mc, 2);
            waitTicks = 60;
            String layer = layerId(screen);
            OriginsGuiPlusMod.LOGGER.info("[dev capture] chooser for layer {}", layer);
            if ("runic_races:race".equals(layer)) {
                int count = filtered(screen).size();
                for (int i = 0; i < count; i++) {
                    int idx = i;
                    steps.add(() -> {
                        invoke(screen, "selectByIndex", idx);
                        waitTicks = 25;
                    });
                    steps.add(() -> shot(mc, "race_" + selectedPath(screen)));
                    steps.add(() -> {
                        setYaw(screen, 160.0F);
                        waitTicks = 10;
                    });
                    steps.add(() -> shot(mc, "race_back_" + selectedPath(screen)));
                    steps.add(() -> setYaw(screen, -22.0F));
                }
                steps.add(() -> {
                    invoke(screen, "selectByIndex", 0);
                    mc.options.guiScale().set(3);
                    mc.resizeDisplay();
                    waitTicks = 25;
                });
                steps.add(() -> shot(mc, "race_scale3_" + selectedPath(screen)));
                steps.add(mc::stop);
            } else {
                steps.add(() -> shot(mc, "layer_" + layer.replace(':', '_')));
                steps.add(() -> {
                    List<?> entries = filtered(screen);
                    int pick = 0;
                    if ("runic_races:family".equals(layer)) {
                        for (int i = 0; i < entries.size(); i++) {
                            if (("family_" + FAMILY).equals(pathOf(entries.get(i)))) {
                                pick = i;
                            }
                        }
                    }
                    invoke(screen, "selectByIndex", pick);
                    waitTicks = 25;
                });
                steps.add(() -> shot(mc, "layer_" + layer.replace(':', '_') + "_picked"));
                steps.add(() -> invoke(screen, "confirmSelection"));
            }
            return;
        }
        if (waitTicks-- > 0) {
            return;
        }
        if (stepIndex < steps.size()) {
            steps.get(stepIndex++).run();
        }
    }

    private static void setYaw(OriginsPlusChooseScreen screen, float yaw) {
        try {
            Object renderer = field(screen, "previewRenderer");
            var f = renderer.getClass().getDeclaredField("yawDegrees");
            f.setAccessible(true);
            f.setFloat(renderer, yaw);
        } catch (Exception e) {
            OriginsGuiPlusMod.LOGGER.error("[dev capture] yaw failed", e);
        }
    }

    private static String layerId(OriginsPlusChooseScreen screen) {
        try {
            List<?> layers = (List<?>) field(screen, "layerList");
            int index = (int) field(screen, "currentLayerIndex");
            var holder = (net.minecraft.core.Holder<?>) layers.get(index);
            return holder.unwrapKey().map(k -> k.location().toString()).orElse("?");
        } catch (Exception e) {
            return "?";
        }
    }

    private static List<?> filtered(OriginsPlusChooseScreen screen) {
        try {
            return (List<?>) field(screen, "filteredEntries");
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String selectedPath(OriginsPlusChooseScreen screen) {
        try {
            int idx = (int) field(screen, "selectedFilteredIndex");
            return pathOf(filtered(screen).get(idx));
        } catch (Exception e) {
            return "unknown";
        }
    }

    private static String pathOf(Object entry) {
        var id = ((com.otectus.originsguiplus.client.data.OriginEntry) entry).originId();
        return id == null ? "null" : id.getPath();
    }

    private static Object field(Object target, String name) throws Exception {
        var f = OriginsPlusChooseScreen.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static void invoke(Object target, String name, Object... args) {
        try {
            for (var m : OriginsPlusChooseScreen.class.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    m.invoke(target, args);
                    return;
                }
            }
        } catch (Exception e) {
            OriginsGuiPlusMod.LOGGER.error("[dev capture] {} failed", name, e);
        }
    }

    private static void setScale(Minecraft mc, int scale) {
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
        waitTicks = 20;
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(new File(DIR), name + ".png", mc.getMainRenderTarget(),
                msg -> OriginsGuiPlusMod.LOGGER.info("[dev capture] {}", msg.getString()));
        waitTicks = 5;
    }
}
