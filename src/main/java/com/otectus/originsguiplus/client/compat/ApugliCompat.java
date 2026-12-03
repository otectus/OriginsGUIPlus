package com.otectus.originsguiplus.client.compat;

import com.otectus.originsguiplus.client.data.VisualPreviewProfile;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Guarded soft-compat extractor for Apugli and Pehkui-based powers.
 * Uses ModList checks and reflection so zero compile/runtime hard dependencies exist.
 */
public final class ApugliCompat {
    private static final Pattern PEHKUI_SCALE_CMD = Pattern.compile("scale\\s+set\\s+(?:pehkui:base\\s+)?([0-9]+(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE);

    private ApugliCompat() {}

    public static boolean isApugliLoaded() {
        return ModList.get().isLoaded("apugli");
    }

    public static boolean isPehkuiLoaded() {
        return ModList.get().isLoaded("pehkui");
    }

    public static float inspectPowerScale(ConfiguredPower<?, ?> power, @Nullable ResourceLocation factoryId) {
        if (!isPehkuiLoaded() && !isApugliLoaded()) {
            return 1.0F;
        }
        try {
            Object config = power.getConfiguration();
            if (config == null) {
                return 1.0F;
            }
            if (factoryId != null) {
                String ns = factoryId.getNamespace();
                String path = factoryId.getPath();
                if (("apugli".equals(ns) || "pehkui".equals(ns)) && path.contains("scale")) {
                    Float direct = tryReadFloatAccessor(config, "scale", "amount", "value", "multiplier");
                    if (direct != null && direct > 0.0F) {
                        return direct;
                    }
                }
            }
            if (isPehkuiLoaded()) {
                String text = config.toString();
                Matcher matcher = PEHKUI_SCALE_CMD.matcher(text);
                if (matcher.find()) {
                    float parsed = Float.parseFloat(matcher.group(1));
                    if (Float.isFinite(parsed) && parsed > 0.0F) {
                        return parsed;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 1.0F;
    }

    public static void inspectOverlays(
            ConfiguredPower<?, ?> power,
            @Nullable ResourceLocation factoryId,
            List<VisualPreviewProfile.OverlaySpec> outOverlays
    ) {
        if (!isApugliLoaded() || factoryId == null || !"apugli".equals(factoryId.getNamespace())) {
            return;
        }
        String path = factoryId.getPath();
        boolean isOverlay = path.contains("entity_texture_overlay");
        boolean isSwirl = path.contains("energy_swirl");
        if (!isOverlay && !isSwirl) {
            return;
        }
        try {
            Object config = power.getConfiguration();
            if (config == null) {
                return;
            }
            ResourceLocation texture = tryReadResourceLocation(config, "textureLocation", "texture", "texture_location");
            if (texture == null) {
                return;
            }
            Float speedVal = tryReadFloatAccessor(config, "speed", "swirlSpeed");
            Float alphaVal = tryReadFloatAccessor(config, "alpha", "opacity");
            float speed = speedVal != null ? speedVal : (isSwirl ? 0.015F : 0.0F);
            float alpha = alphaVal != null ? alphaVal : (isSwirl ? 0.55F : 0.85F);
            outOverlays.add(new VisualPreviewProfile.OverlaySpec(texture, isSwirl, speed, alpha));
        } catch (Throwable ignored) {
        }
    }

    @Nullable
    public static ResourceLocation getFactoryId(ConfiguredPower<?, ?> power) {
        try {
            var supplier = io.github.edwinmindcraft.apoli.api.registry.ApoliRegistries.POWER_FACTORY;
            if (supplier == null) {
                return null;
            }
            var registry = supplier.get();
            return registry != null ? registry.getKey(power.getFactory()) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    private static Float tryReadFloatAccessor(Object target, String... methodNames) {
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                Object val = m.invoke(target);
                if (val instanceof Number n) {
                    return n.floatValue();
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    @Nullable
    private static ResourceLocation tryReadResourceLocation(Object target, String... methodNames) {
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                Object val = m.invoke(target);
                if (val instanceof ResourceLocation rl) {
                    return rl;
                }
                if (val instanceof java.util.Optional<?> opt && opt.isPresent() && opt.get() instanceof ResourceLocation rl) {
                    return rl;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }
}
