package com.otectus.originsguiplus.client.data;

import io.github.edwinmindcraft.apoli.common.power.configuration.ParticleConfiguration;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Immutable visual preview profile extracted from an origin's powers and soft-compat integrations.
 */
public final class VisualPreviewProfile {
    public static final float MIN_PREVIEW_SCALE = 0.15F;
    public static final float MAX_PREVIEW_SCALE = 4.0F;
    public static final float STANDARD_PLAYER_BLOCKS = 1.8F;

    public static final VisualPreviewProfile DEFAULT = new VisualPreviewProfile(
            1.0F, 1.0F, 1.0F, 1.0F, false,
            false, true,
            false, false, null,
            false, 1.0F, 1.0F, 1.0F,
            List.of(), 1.0F, null, List.of()
    );

    public record OverlaySpec(ResourceLocation texture, boolean swirl, float speed, float alpha) {}

    private final float red;
    private final float green;
    private final float blue;
    private final float alpha;
    private final boolean hasModelColor;
    private final boolean invisible;
    private final boolean invisibilityRendersArmor;
    private final boolean elytraFlight;
    private final boolean renderElytra;
    @Nullable
    private final ResourceLocation elytraTexture;
    private final boolean selfGlow;
    private final float glowR;
    private final float glowG;
    private final float glowB;
    private final List<ParticleConfiguration> particles;
    private final float entityScale;
    @Nullable
    private final String runicWingRaceName;
    private final List<OverlaySpec> textureOverlays;

    public VisualPreviewProfile(
            float red,
            float green,
            float blue,
            float alpha,
            boolean hasModelColor,
            boolean invisible,
            boolean invisibilityRendersArmor,
            boolean elytraFlight,
            boolean renderElytra,
            @Nullable ResourceLocation elytraTexture,
            boolean selfGlow,
            float glowR,
            float glowG,
            float glowB,
            List<ParticleConfiguration> particles,
            float entityScale,
            @Nullable String runicWingRaceName,
            List<OverlaySpec> textureOverlays
    ) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
        this.hasModelColor = hasModelColor;
        this.invisible = invisible;
        this.invisibilityRendersArmor = invisibilityRendersArmor;
        this.elytraFlight = elytraFlight;
        this.renderElytra = renderElytra;
        this.elytraTexture = elytraTexture;
        this.selfGlow = selfGlow;
        this.glowR = glowR;
        this.glowG = glowG;
        this.glowB = glowB;
        this.particles = List.copyOf(particles);
        this.entityScale = clampPreviewScale(entityScale);
        this.runicWingRaceName = runicWingRaceName;
        this.textureOverlays = List.copyOf(textureOverlays);
    }

    public static float clampPreviewScale(float rawScale) {
        if (!Float.isFinite(rawScale) || rawScale <= 0.0F) {
            return 1.0F;
        }
        return Math.max(MIN_PREVIEW_SCALE, Math.min(MAX_PREVIEW_SCALE, rawScale));
    }

    public float red() { return red; }
    public float green() { return green; }
    public float blue() { return blue; }
    public float alpha() { return alpha; }
    public boolean hasModelColor() { return hasModelColor; }
    public boolean invisible() { return invisible; }
    public boolean invisibilityRendersArmor() { return invisibilityRendersArmor; }
    public boolean elytraFlight() { return elytraFlight; }
    public boolean renderElytra() { return renderElytra; }
    @Nullable public ResourceLocation elytraTexture() { return elytraTexture; }
    public boolean selfGlow() { return selfGlow; }
    public float glowR() { return glowR; }
    public float glowG() { return glowG; }
    public float glowB() { return glowB; }
    public List<ParticleConfiguration> particles() { return particles; }
    public float entityScale() { return entityScale; }
    @Nullable public String runicWingRaceName() { return runicWingRaceName; }
    public List<OverlaySpec> textureOverlays() { return textureOverlays; }

    public float effectiveAlpha() {
        return invisible ? Math.min(alpha, 0.30F) : alpha;
    }

    public boolean hasScaleChange() {
        return Math.abs(entityScale - 1.0F) > 0.02F;
    }

    public float approxBlockHeight() {
        return STANDARD_PLAYER_BLOCKS * entityScale;
    }

    public boolean hasRunicWings() {
        return runicWingRaceName != null && !runicWingRaceName.isEmpty();
    }
}
