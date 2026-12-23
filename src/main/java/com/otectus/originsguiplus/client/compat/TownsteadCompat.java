package com.otectus.originsguiplus.client.compat;

import com.otectus.originsguiplus.OriginsGuiPlusMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reflective bridge to Townstead Roots (third-party; never compiled against).
 * <p>
 * Townstead draws a Root's ears, horns, tails, skin overlays and other attachments for any rendered entity
 * whose id is mapped to that Root in its client store and that has no synced gene expression: it then falls
 * back to the Root's inherited genes. The preview entity uses a synthetic id, so mapping that id to the
 * Root of the origin being previewed shows that race's look without touching the real player's entry.
 * <p>
 * Origin → Root resolution: an explicit mapping from {@link PreviewRootMappings} wins; otherwise a Root whose
 * id path equals the origin's path (e.g. {@code runic_races:high_elf} → {@code ultima:high_elf}).
 */
public final class TownsteadCompat {
    private static final String MOD_ID = "townstead";

    private static boolean initialized;
    private static boolean available;
    private static boolean loggedError;

    private static Method storeSet;
    private static Method storeGet;
    private static Method storeRemove;
    private static Method storeCopy;
    private static Method catalogOrigins;
    @Nullable
    private static Method catalogEntryId;
    @Nullable
    private static Method previewParticlesRender;
    @Nullable
    private static Method previewParticlesClear;

    @Nullable
    private static String lastAppliedKey;
    private static final Map<ResourceLocation, String> ROOT_CACHE = new HashMap<>();
    private static int rootCacheCatalogSize = -1;

    private TownsteadCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    private static synchronized void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!isLoaded()) {
            return;
        }
        try {
            Class<?> store = Class.forName("com.aetherianartificer.townstead.client.root.RootClientStore");
            storeSet = store.getMethod("set", int.class, String.class);
            storeGet = store.getMethod("get", int.class);
            storeRemove = store.getMethod("remove", int.class);
            storeCopy = store.getMethod("copy", int.class, int.class);
            Class<?> catalog = Class.forName("com.aetherianartificer.townstead.client.root.RootCatalogClient");
            catalogOrigins = catalog.getMethod("origins");
            available = true;
            try {
                Class<?> pp = Class.forName("com.aetherianartificer.townstead.client.root.PreviewParticles");
                previewParticlesRender = pp.getMethod("render", GuiGraphics.class, Entity.class, LivingEntity.class, int.class, int.class, int.class, int.class);
                previewParticlesClear = pp.getMethod("clear");
            } catch (Throwable ignored) {
                previewParticlesRender = null;
                previewParticlesClear = null;
            }
        } catch (Throwable t) {
            available = false;
            warnOnce("Townstead Roots preview compat disabled (API mismatch)", t);
        }
    }

    public static boolean isAvailable() {
        ensureInit();
        return available;
    }

    /**
     * Resolves the Townstead Root id to preview for an origin, or null to keep the player's own look.
     */
    @Nullable
    public static String resolveRoot(@Nullable ResourceLocation originId) {
        if (originId == null || !isAvailable()) {
            return null;
        }
        PreviewRootMappings.Mapping explicit = PreviewRootMappings.lookup(originId);
        if (explicit != null) {
            return explicit.rootId();
        }
        List<?> roots = catalogRoots();
        if (roots.size() != rootCacheCatalogSize) {
            ROOT_CACHE.clear();
            rootCacheCatalogSize = roots.size();
        }
        if (ROOT_CACHE.containsKey(originId)) {
            return ROOT_CACHE.get(originId);
        }
        String match = null;
        for (Object entry : roots) {
            String id = entryId(entry);
            ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
            if (rl != null && rl.getPath().equals(originId.getPath())) {
                if (rl.getNamespace().equals(originId.getNamespace()) || match == null) {
                    match = id;
                }
            }
        }
        ROOT_CACHE.put(originId, match);
        return match;
    }

    /**
     * Makes the preview entity id show {@code rootId}'s default look, or mirror the real player's Townstead
     * state when {@code rootId} is null. A Root is staged once per change; the mirror is refreshed every frame
     * (a handful of map copies) so it follows the real player when the selection bridge assigns a Root.
     */
    public static void preparePreview(int previewId, int realId, @Nullable String rootId) {
        if (!isAvailable()) {
            return;
        }
        try {
            // Previewing the Root the player already has: show their actual (customised) look, not the default.
            if (rootId != null && rootId.equals(storeGet.invoke(null, realId))) {
                rootId = null;
            }
            if (rootId == null) {
                // copy() replaces or removes every per-entity entry, so no stale gene state survives.
                storeCopy.invoke(null, realId, previewId);
                lastAppliedKey = null;
                return;
            }
            String key = "root:" + rootId;
            if (Objects.equals(key, lastAppliedKey)) {
                return;
            }
            storeRemove.invoke(null, previewId);
            storeSet.invoke(null, previewId, rootId);
            lastAppliedKey = key;
        } catch (Throwable t) {
            available = false;
            warnOnce("Failed to stage Townstead Root for the preview", t);
        }
    }

    /** Drops every Townstead entry for the preview id (called when a preview screen closes). */
    public static void clearPreview(int previewId) {
        lastAppliedKey = null;
        if (!isAvailable()) {
            return;
        }
        try {
            storeRemove.invoke(null, previewId);
        } catch (Throwable t) {
            warnOnce("Failed to clear Townstead preview state", t);
        }
    }

    /** Renders Townstead's ambient root particles ({@code pheno:particle}) inside the given GUI stage bounds. */
    public static void renderPreviewParticles(GuiGraphics g, Entity rootEntity, LivingEntity subject,
                                              int x0, int y0, int x1, int y1) {
        if (!isAvailable() || previewParticlesRender == null) {
            return;
        }
        try {
            previewParticlesRender.invoke(null, g, rootEntity, subject, x0, y0, x1, y1);
        } catch (Throwable t) {
            previewParticlesRender = null;
            warnOnce("Failed to render Townstead preview particles", t);
        }
    }

    /** Clears Townstead's live GUI preview particles (call when closing the screen or showing Random). */
    public static void clearPreviewParticles() {
        if (!isAvailable() || previewParticlesClear == null) {
            return;
        }
        try {
            previewParticlesClear.invoke(null);
        } catch (Throwable t) {
            previewParticlesClear = null;
            warnOnce("Failed to clear Townstead preview particles", t);
        }
    }

    private static List<?> catalogRoots() {
        try {
            Object result = catalogOrigins.invoke(null);
            return result instanceof List<?> list ? list : List.of();
        } catch (Throwable t) {
            warnOnce("Failed to read Townstead Root catalog", t);
            return List.of();
        }
    }

    @Nullable
    private static String entryId(Object entry) {
        try {
            if (catalogEntryId == null || catalogEntryId.getDeclaringClass() != entry.getClass()) {
                catalogEntryId = entry.getClass().getMethod("id");
            }
            Object id = catalogEntryId.invoke(entry);
            return id == null ? null : id.toString();
        } catch (Throwable t) {
            warnOnce("Failed to read a Townstead Root id", t);
            return null;
        }
    }

    private static void warnOnce(String message, Throwable t) {
        if (!loggedError) {
            loggedError = true;
            OriginsGuiPlusMod.LOGGER.warn("[OriginsGUI+] {}: {}", message, t.toString());
        }
    }
}
