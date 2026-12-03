package com.otectus.originsguiplus.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.otectus.originsguiplus.client.data.VisualPreviewProfile;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Facade aggregating optional mod visual previews (Runic Races, Townstead Roots, Pehkui, Apugli).
 */
public final class SoftCompatVisuals {
    private SoftCompatVisuals() {}

    public static float resolveOriginScale(@Nullable ResourceLocation originId, float powerScale) {
        float scale = powerScale;
        float raceScale = RunicRacesCompat.getRaceScale(originId);
        if (Math.abs(raceScale - 1.0F) > 0.001F) {
            scale *= raceScale;
        }
        return VisualPreviewProfile.clampPreviewScale(scale);
    }

    @Nullable
    public static String resolveRunicWingRace(@Nullable ResourceLocation originId) {
        return RunicRacesCompat.getWingRaceName(originId);
    }

    /** Townstead Root whose look the preview should show for this origin, or null for the player's own. */
    @Nullable
    public static String resolvePreviewRoot(@Nullable ResourceLocation originId) {
        return TownsteadCompat.resolveRoot(originId);
    }

    public static boolean runicWingsEnabled() {
        return RunicRacesCompat.wingsEnabled();
    }

    public static float inspectPowerScale(ConfiguredPower<?, ?> power, @Nullable ResourceLocation factoryId) {
        return ApugliCompat.inspectPowerScale(power, factoryId);
    }

    public static void inspectOverlays(
            ConfiguredPower<?, ?> power,
            @Nullable ResourceLocation factoryId,
            List<VisualPreviewProfile.OverlaySpec> outOverlays
    ) {
        ApugliCompat.inspectOverlays(power, factoryId, outOverlays);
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
        RunicRacesCompat.renderRacialWings(raceName, poseStack, bufferSource, packedLight, ageInTicks, hasChestArmor, alphaMultiplier);
    }
}
