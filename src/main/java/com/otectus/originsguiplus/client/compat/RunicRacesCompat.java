package com.otectus.originsguiplus.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.otectus.originsguiplus.OriginsGuiPlusMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Purely reflective soft-compat bridge for Runic Races (scale &amp; 3D racial wings).
 * Zero compile-time or hard runtime dependency on Runic Races.
 */
public final class RunicRacesCompat {
    private static final String MOD_ID = "runic_races";
    private static final float DEG_TO_RAD = Mth.PI / 180.0F;

    private static boolean initialized;
    /** RaceHelper scale lookup resolved (independent of the wing renderer, so one cannot disable the other). */
    private static boolean scaleAvailable;
    /** Wing renderer classes resolved. */
    private static boolean available;
    private static boolean loggedError;

    private static Method getRaceScaleMethod;
    private static Method forRaceNameMethod;
    private static ModelLayerLocation wingModelLayer;
    private static Constructor<?> wingModelConstructor;
    private static Method setSilhouetteMethod;
    private static Method applyPoseMethod;

    private static Method wtGetTexturePath;
    private static Method wtGetScale;
    private static Method wtGetFoldedZDeg;
    private static Method wtIsTranslucent;
    private static Method wtIsFullBright;
    private static Method wtGetSilhouette;

    @Nullable
    private static Object cachedWingModel;
    @Nullable
    private static java.util.function.BooleanSupplier wingsEnabled;

    private RunicRacesCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    private static synchronized void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!isLoaded()) {
            available = false;
            return;
        }
        try {
            Class<?> raceHelperClass = Class.forName("com.otectus.runic_races.util.RaceHelper");
            getRaceScaleMethod = raceHelperClass.getMethod("getRaceScale", String.class);
            scaleAvailable = true;
        } catch (Throwable t) {
            scaleAvailable = false;
            warnOnce("Runic Races scale compat disabled due to reflection mismatch", t);
        }
        try {
            Class<?> wingTypeClass = Class.forName("com.otectus.runic_races.client.render.WingType");
            forRaceNameMethod = wingTypeClass.getMethod("forRaceName", String.class);
            wtGetTexturePath = wingTypeClass.getMethod("getTexturePath");
            wtGetScale = wingTypeClass.getMethod("getScale");
            wtGetFoldedZDeg = wingTypeClass.getMethod("getFoldedZDeg");
            wtIsTranslucent = wingTypeClass.getMethod("isTranslucent");
            wtIsFullBright = wingTypeClass.getMethod("isFullBright");
            wtGetSilhouette = wingTypeClass.getMethod("getSilhouette");

            Class<?> wingRenderLayerClass = Class.forName("com.otectus.runic_races.client.render.WingRenderLayer");
            Field layerField = wingRenderLayerClass.getField("WING_MODEL_LAYER");
            wingModelLayer = (ModelLayerLocation) layerField.get(null);

            Class<?> wingModelClass = Class.forName("com.otectus.runic_races.client.render.WingModel");
            Class<?> silhouetteClass = Class.forName("com.otectus.runic_races.client.render.WingModel$Silhouette");
            wingModelConstructor = wingModelClass.getConstructor(ModelPart.class);
            setSilhouetteMethod = wingModelClass.getMethod("setSilhouette", silhouetteClass);
            applyPoseMethod = wingModelClass.getMethod(
                    "applyPose", silhouetteClass,
                    float.class, float.class, float.class, float.class, float.class,
                    float.class, float.class, float.class, float.class
            );
            // renderToBuffer is a Minecraft method (SRG-named in production), so it is called through the
            // Model type below rather than looked up by name here.
            if (!Model.class.isAssignableFrom(wingModelClass)) {
                throw new IllegalStateException("WingModel is not a Model");
            }

            available = true;
        } catch (Throwable t) {
            available = false;
            warnOnce("Runic Races wing compat disabled due to reflection mismatch", t);
        }
    }

    /**
     * Mirrors Runic Races' own {@code wings.enabled} client option, so the preview never shows wings the
     * pack has switched off (Runecraft RPG disables them and draws wings as Townstead attachments instead).
     */
    public static boolean wingsEnabled() {
        if (!isLoaded()) {
            return false;
        }
        if (wingsEnabled == null) {
            try {
                Class<?> config = Class.forName("com.otectus.runic_races.config.RRClientConfig");
                Object value = config.getField("WINGS_ENABLED").get(null);
                if (value instanceof net.minecraftforge.common.ForgeConfigSpec.BooleanValue bool) {
                    wingsEnabled = () -> {
                        try {
                            return bool.get();
                        } catch (IllegalStateException notLoaded) {
                            return true;
                        }
                    };
                } else {
                    wingsEnabled = () -> true;
                }
            } catch (Throwable t) {
                wingsEnabled = () -> true;
            }
        }
        return wingsEnabled.getAsBoolean();
    }

    @Nullable
    public static String extractRaceName(@Nullable ResourceLocation originId) {
        if (originId == null || !MOD_ID.equals(originId.getNamespace())) {
            return null;
        }
        String path = originId.getPath();
        if (path.startsWith("family_")) {
            return null;
        }
        return path;
    }

    public static float getRaceScale(@Nullable ResourceLocation originId) {
        String raceName = extractRaceName(originId);
        // Runic Races applies its race scale through Pehkui; without Pehkui races keep player size in-world.
        if (raceName == null || !ModList.get().isLoaded("pehkui")) {
            return 1.0F;
        }
        ensureInit();
        if (!scaleAvailable || getRaceScaleMethod == null) {
            return 1.0F;
        }
        try {
            Object result = getRaceScaleMethod.invoke(null, raceName);
            if (result instanceof Number num) {
                float val = num.floatValue();
                return Float.isFinite(val) && val > 0.0F ? val : 1.0F;
            }
        } catch (Throwable t) {
            warnOnce("Failed to query Runic Races scale", t);
        }
        return 1.0F;
    }

    @Nullable
    public static String getWingRaceName(@Nullable ResourceLocation originId) {
        String raceName = extractRaceName(originId);
        if (raceName == null) {
            return null;
        }
        ensureInit();
        if (!available || forRaceNameMethod == null) {
            return null;
        }
        try {
            Object opt = forRaceNameMethod.invoke(null, raceName);
            if (opt instanceof Optional<?> optional && optional.isPresent()) {
                return raceName;
            }
        } catch (Throwable t) {
            warnOnce("Failed to query Runic Races wing type", t);
        }
        return null;
    }

    public static void renderRacialWings(
            String raceName,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float ageInTicks,
            boolean hasChestArmor,
            float alphaMultiplier
    ) {
        ensureInit();
        if (!available || raceName == null || raceName.isEmpty()) {
            return;
        }
        try {
            Object opt = forRaceNameMethod.invoke(null, raceName);
            if (!(opt instanceof Optional<?> optional) || optional.isEmpty()) {
                return;
            }
            Object wingType = optional.get();

            if (cachedWingModel == null) {
                ModelPart baked = Minecraft.getInstance().getEntityModels().bakeLayer(wingModelLayer);
                cachedWingModel = wingModelConstructor.newInstance(baked);
            }

            Object silhouette = wtGetSilhouette.invoke(wingType);
            float foldedZDeg = ((Number) wtGetFoldedZDeg.invoke(wingType)).floatValue();
            float breath = Mth.sin(ageInTicks * 0.05F) * 2.5F * DEG_TO_RAD;
            float baseZ = foldedZDeg * DEG_TO_RAD + breath;
            float xRot = Mth.PI / 12.0F;

            setSilhouetteMethod.invoke(cachedWingModel, silhouette);
            applyPoseMethod.invoke(
                    cachedWingModel, silhouette,
                    xRot, 0.0F, baseZ, 0.0F, -baseZ,
                    0.0F, 0.0F, 0.0F, 0.0F
            );

            String texturePath = (String) wtGetTexturePath.invoke(wingType);
            float scale = ((Number) wtGetScale.invoke(wingType)).floatValue();
            boolean translucent = (Boolean) wtIsTranslucent.invoke(wingType);
            boolean fullBright = (Boolean) wtIsFullBright.invoke(wingType);

            ResourceLocation texture = new ResourceLocation(MOD_ID, texturePath);
            RenderType renderType = translucent
                    ? RenderType.entityTranslucent(texture)
                    : RenderType.entityCutoutNoCull(texture);
            VertexConsumer consumer = bufferSource.getBuffer(renderType);

            int light = fullBright ? LightTexture.FULL_BRIGHT : packedLight;
            float baseAlpha = translucent ? 0.85F : 1.0F;
            float finalAlpha = Mth.clamp(baseAlpha * alphaMultiplier, 0.05F, 1.0F);

            poseStack.pushPose();
            float backOffset = 0.135F + (hasChestArmor ? 0.045F : 0.0F);
            poseStack.translate(0.0F, 0.0F, backOffset);
            poseStack.scale(scale, scale, scale);
            ((Model) cachedWingModel).renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY,
                    1.0F, 1.0F, 1.0F, finalAlpha);
            poseStack.popPose();
        } catch (Throwable t) {
            cachedWingModel = null;
            warnOnce("Failed to render Runic Races wings in preview", t);
        }
    }

    private static void warnOnce(String message, Throwable t) {
        if (!loggedError) {
            loggedError = true;
            OriginsGuiPlusMod.LOGGER.warn("[OriginsGUI+] {}: {}", message, t.getMessage());
        }
    }
}
