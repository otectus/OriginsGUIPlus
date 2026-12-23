package com.otectus.originsguiplus.client.preview;

import com.otectus.originsguiplus.client.compat.SoftCompatVisuals;
import com.otectus.originsguiplus.client.data.OriginEntry;
import com.otectus.originsguiplus.client.data.OriginMetadataCache;
import com.otectus.originsguiplus.client.data.VisualPreviewProfile;
import io.github.edwinmindcraft.apoli.common.power.configuration.ParticleConfiguration;
import io.github.edwinmindcraft.origins.api.OriginsAPI;
import io.github.edwinmindcraft.origins.api.capabilities.IOriginContainer;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The look a player already has from origins chosen on other layers. While choosing a later layer (a class after
 * a race), the preview keeps that race's Townstead Root, wings, size and colouring, and the previewed origin's own
 * visuals are laid over it.
 */
public final class InheritedLook {
    static final InheritedLook NONE = new InheritedLook(Map.of(), List.of());

    private final Map<ResourceKey<OriginLayer>, ResourceKey<Origin>> source;
    /** Chosen origins on other layers, lowest layer order first. */
    private final List<OriginEntry> entries;

    private InheritedLook(Map<ResourceKey<OriginLayer>, ResourceKey<Origin>> source, List<OriginEntry> entries) {
        this.source = source;
        this.entries = entries;
    }

    /** Reuses {@code previous} while the player's chosen origins are unchanged. */
    static InheritedLook resolve(Player player, @Nullable ResourceKey<OriginLayer> currentLayer, InheritedLook previous) {
        if (currentLayer == null) {
            return NONE;
        }
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        if (container == null) {
            return NONE;
        }
        Map<ResourceKey<OriginLayer>, ResourceKey<Origin>> chosen = Map.copyOf(container.getOrigins());
        if (chosen.equals(previous.source)) {
            return previous;
        }
        Registry<OriginLayer> layers = OriginsAPI.getLayersRegistry(null);
        Registry<Origin> origins = OriginsAPI.getOriginsRegistry(null);
        if (layers == null || origins == null) {
            return NONE;
        }
        List<Map.Entry<ResourceKey<OriginLayer>, ResourceKey<Origin>>> ordered = new ArrayList<>();
        for (Map.Entry<ResourceKey<OriginLayer>, ResourceKey<Origin>> e : chosen.entrySet()) {
            if (!e.getKey().equals(currentLayer) && layers.containsKey(e.getKey()) && !isEmpty(e.getValue())) {
                ordered.add(e);
            }
        }
        ordered.sort(Comparator.comparingInt(e -> Optional.ofNullable(layers.get(e.getKey())).map(OriginLayer::order).orElse(0)));
        List<OriginEntry> out = new ArrayList<>();
        for (Map.Entry<ResourceKey<OriginLayer>, ResourceKey<Origin>> e : ordered) {
            Optional<Holder.Reference<Origin>> holder = origins.getHolder(e.getValue());
            holder.ifPresent(h -> out.add(OriginMetadataCache.buildSingleEntry(h, player)));
        }
        return new InheritedLook(chosen, List.copyOf(out));
    }

    private static boolean isEmpty(@Nullable ResourceKey<Origin> origin) {
        return origin == null || ("origins".equals(origin.location().getNamespace()) && "empty".equals(origin.location().getPath()));
    }

    /** The Townstead Root of the highest chosen layer that maps to one, or null. */
    @Nullable
    String root() {
        String root = null;
        for (OriginEntry entry : entries) {
            String r = SoftCompatVisuals.resolvePreviewRoot(entry.originId());
            if (r != null) {
                root = r;
            }
        }
        return root;
    }

    /** {@code own} drawn over the inherited look: later layers win per visual, sizes multiply, effects add up. */
    VisualPreviewProfile merge(VisualPreviewProfile own) {
        if (entries.isEmpty()) {
            return own;
        }
        List<VisualPreviewProfile> stack = new ArrayList<>();
        for (OriginEntry entry : entries) {
            stack.add(entry.visualProfile());
        }
        stack.add(own);
        VisualPreviewProfile color = null;
        VisualPreviewProfile invisible = null;
        VisualPreviewProfile elytra = null;
        VisualPreviewProfile glow = null;
        String wings = null;
        float scale = 1.0F;
        List<ParticleConfiguration> particles = new ArrayList<>();
        List<VisualPreviewProfile.OverlaySpec> overlays = new ArrayList<>();
        for (VisualPreviewProfile p : stack) {
            if (p.hasModelColor() || p.alpha() < 1.0F) color = p;
            if (p.invisible()) invisible = p;
            if (p.elytraFlight() || p.renderElytra()) elytra = p;
            if (p.selfGlow()) glow = p;
            if (p.hasRunicWings()) wings = p.runicWingRaceName();
            scale *= p.entityScale();
            particles.addAll(p.particles());
            overlays.addAll(p.textureOverlays());
        }
        VisualPreviewProfile d = VisualPreviewProfile.DEFAULT;
        VisualPreviewProfile c = color == null ? d : color;
        VisualPreviewProfile e = elytra == null ? d : elytra;
        VisualPreviewProfile g = glow == null ? d : glow;
        return new VisualPreviewProfile(
                c.red(), c.green(), c.blue(), c.alpha(), c.hasModelColor(),
                invisible != null, invisible == null || invisible.invisibilityRendersArmor(),
                e.elytraFlight(), e.renderElytra(), e.elytraTexture(),
                g.selfGlow(), g.glowR(), g.glowG(), g.glowB(),
                particles, scale, wings, overlays);
    }
}
