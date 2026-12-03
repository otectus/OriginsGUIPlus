package com.otectus.originsguiplus.client.data;

import com.otectus.originsguiplus.client.compat.ApugliCompat;
import com.otectus.originsguiplus.client.compat.SoftCompatVisuals;
import io.github.apace100.origins.Origins;
import io.github.apace100.origins.badge.Badge;
import io.github.apace100.origins.badge.BadgeManager;
import io.github.apace100.origins.origin.Impact;
import io.github.apace100.origins.registry.ModItems;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import io.github.edwinmindcraft.apoli.common.power.ElytraFlightPower;
import io.github.edwinmindcraft.apoli.common.power.EntityGlowPower;
import io.github.edwinmindcraft.apoli.common.power.InvisibilityPower;
import io.github.edwinmindcraft.apoli.common.power.ModelColorPower;
import io.github.edwinmindcraft.apoli.common.power.ParticlePower;
import io.github.edwinmindcraft.apoli.common.power.configuration.ColorConfiguration;
import io.github.edwinmindcraft.apoli.common.power.configuration.ElytraFlightConfiguration;
import io.github.edwinmindcraft.apoli.common.power.configuration.EntityGlowConfiguration;
import io.github.edwinmindcraft.apoli.common.power.configuration.InvisibilityConfiguration;
import io.github.edwinmindcraft.apoli.common.power.configuration.ParticleConfiguration;
import io.github.edwinmindcraft.apoli.common.registry.ApoliPowers;
import io.github.edwinmindcraft.origins.api.OriginsAPI;
import io.github.edwinmindcraft.origins.api.data.PartialOrigin;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Parses and caches all origins, powers, badges, search text, and visual profiles once per screen open.
 */
public final class OriginMetadataCache {
    private static final Comparator<Holder<Origin>> ORIGIN_COMPARATOR = Comparator
            .<Holder<Origin>>comparingInt(h -> h.value().getImpact().getImpactValue())
            .thenComparingInt(h -> h.value().getOrder());

    private final List<OriginEntry> entries;
    private final boolean hasMultipleNamespaces;
    private final boolean hasRandomOption;
    private final Component randomOriginsListText;
    private int fingerprint;

    private OriginMetadataCache(
            List<OriginEntry> entries,
            boolean hasMultipleNamespaces,
            boolean hasRandomOption,
            Component randomOriginsListText
    ) {
        this.entries = List.copyOf(entries);
        this.hasMultipleNamespaces = hasMultipleNamespaces;
        this.hasRandomOption = hasRandomOption;
        this.randomOriginsListText = randomOriginsListText;
    }

    /** Identity of the layer's origins and their resolved power counts when this cache was built. */
    public int fingerprint() {
        return fingerprint;
    }

    /**
     * Changes when the layer's origins or their powers change on the client, e.g. when Origins' registry sync
     * lands after the chooser already opened (the cache would otherwise list origins with no powers).
     */
    public static int fingerprint(Holder<OriginLayer> layerHolder, Player player) {
        int h = 1;
        for (Holder<Origin> holder : layerHolder.value().origins(player)) {
            if (!holder.isBound()) {
                continue;
            }
            h = 31 * h + System.identityHashCode(holder.value());
            h = 31 * h + (int) holder.value().getValidPowers().filter(Holder::isBound).count();
        }
        return h;
    }

    public List<OriginEntry> entries() {
        return entries;
    }

    public boolean hasMultipleNamespaces() {
        return hasMultipleNamespaces;
    }

    public boolean hasRandomOption() {
        return hasRandomOption;
    }

    public Component randomOriginsListText() {
        return randomOriginsListText;
    }

    public static OriginMetadataCache buildForChooseLayer(Holder<OriginLayer> layerHolder, Player player) {
        OriginLayer layer = layerHolder.value();
        List<Holder<Origin>> sorted = new ArrayList<>();
        for (Holder<Origin> holder : layer.origins(player)) {
            if (holder.isBound() && holder.value().isChoosable()) {
                sorted.add(holder);
            }
        }
        sorted.sort(ORIGIN_COMPARATOR);

        List<OriginEntry> entries = new ArrayList<>(sorted.size() + 1);
        Set<String> namespaces = new HashSet<>();
        for (Holder<Origin> holder : sorted) {
            OriginEntry entry = buildEntry(holder, player);
            entries.add(entry);
            if (!entry.namespace().isEmpty()) {
                namespaces.add(entry.namespace());
            }
        }

        boolean allowRandom = layer.allowRandom() && !layer.randomOrigins(player).isEmpty();
        Component randomListText = Component.empty();
        if (allowRandom) {
            List<Holder<Origin>> randomPool = layer.randomOrigins(player).stream()
                    .filter(Holder::isBound)
                    .sorted(ORIGIN_COMPARATOR)
                    .toList();
            MutableComponent listBuilder = Component.literal("");
            for (Holder<Origin> holder : randomPool) {
                listBuilder.append(holder.value().getName()).append("\n");
            }
            randomListText = listBuilder;
            entries.add(buildRandomEntry(randomListText));
        }

        OriginMetadataCache cache = new OriginMetadataCache(entries, namespaces.size() > 1, allowRandom, randomListText);
        cache.fingerprint = fingerprint(layerHolder, player);
        return cache;
    }

    public static OriginEntry buildSingleEntry(Holder<Origin> originHolder, @Nullable Player player) {
        if (!originHolder.isBound() || originHolder.value() == Origin.EMPTY) {
            return buildEmptyEntry(originHolder);
        }
        return buildEntry(originHolder, player);
    }

    private static OriginEntry buildEmptyEntry(Holder<Origin> originHolder) {
        return new OriginEntry(
                originHolder,
                Origins.identifier("empty"),
                "origins",
                "Origins",
                new ItemStack(Items.BARRIER),
                Component.translatable("gui.originsguiplus.view.none_title"),
                Component.translatable("gui.originsguiplus.view.none_description"),
                Impact.NONE,
                false,
                false,
                List.of(),
                VisualPreviewProfile.DEFAULT,
                ""
        );
    }

    private static OriginEntry buildRandomEntry(Component randomListText) {
        ItemStack orbIcon = new ItemStack(ModItems.ORB_OF_ORIGIN.get());
        Origin syntheticRandom = PartialOrigin.builder()
                .icon(orbIcon)
                .impact(Impact.NONE)
                .order(Integer.MAX_VALUE)
                .loadingOrder(Integer.MAX_VALUE)
                .build()
                .create(Origins.identifier("random"));

        return new OriginEntry(
                Holder.direct(syntheticRandom),
                Origins.identifier("random"),
                "origins",
                "Origins",
                orbIcon,
                Component.translatable("gui.originsguiplus.random.name"),
                Component.translatable("gui.originsguiplus.random.description"),
                Impact.NONE,
                true,
                true,
                List.of(),
                VisualPreviewProfile.DEFAULT,
                "random " + randomListText.getString()
        );
    }

    private static OriginEntry buildEntry(Holder<Origin> holder, @Nullable Player player) {
        Origin origin = holder.value();
        ResourceLocation originId = resolveOriginId(holder);
        String namespace = originId != null ? originId.getNamespace() : "";
        String displayNs = formatNamespace(namespace);

        ItemStack icon = sanitizeIcon(origin.getIcon(), player);
        Component name = origin.getName() != null ? origin.getName() : Component.literal(originId != null ? originId.getPath() : "Unknown");
        Component description = origin.getDescription() != null ? origin.getDescription() : Component.empty();
        Impact impact = origin.getImpact() != null ? origin.getImpact() : Impact.NONE;

        List<OriginEntry.PowerEntry> visiblePowers = new ArrayList<>();
        StringBuilder haystack = new StringBuilder();
        haystack.append(name.getString()).append(' ')
                .append(description.getString()).append(' ')
                .append(namespace).append(' ')
                .append(displayNs).append(' ');
        if (originId != null) {
            haystack.append(originId.getPath().replace('_', ' ')).append(' ');
        }

        VisualAccumulator visuals = new VisualAccumulator();
        Set<ConfiguredPower<?, ?>> visited = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

        origin.getValidPowers().forEach(powerHolder -> {
            if (!powerHolder.isBound()) {
                return;
            }
            ConfiguredPower<?, ?> power = powerHolder.value();
            if (!power.getData().hidden()) {
                Component powerName = power.getData().getName();
                Component powerDesc = power.getData().getDescription();
                List<Badge> badges = fetchBadges(power);
                visiblePowers.add(new OriginEntry.PowerEntry(power, powerName, powerDesc, badges));
                haystack.append(powerName.getString()).append(' ')
                        .append(powerDesc.getString()).append(' ');
            }
            collectVisualsRecursive(power, visited, visuals);
        });

        float resolvedScale = SoftCompatVisuals.resolveOriginScale(originId, visuals.scale);
        String wingRaceName = SoftCompatVisuals.resolveRunicWingRace(originId);

        VisualPreviewProfile profile = new VisualPreviewProfile(
                visuals.red, visuals.green, visuals.blue, visuals.alpha, visuals.hasModelColor,
                visuals.invisible, visuals.invisibilityRendersArmor,
                visuals.elytraFlight, visuals.renderElytra, visuals.elytraTexture,
                visuals.selfGlow, visuals.glowR, visuals.glowG, visuals.glowB,
                visuals.particles, resolvedScale, wingRaceName, visuals.overlays
        );

        return new OriginEntry(
                holder,
                originId,
                namespace,
                displayNs,
                icon,
                name,
                description,
                impact,
                origin.isChoosable(),
                false,
                visiblePowers,
                profile,
                haystack.toString()
        );
    }

    private static void collectVisualsRecursive(
            ConfiguredPower<?, ?> power,
            Set<ConfiguredPower<?, ?>> visited,
            VisualAccumulator visuals
    ) {
        if (power == null || !visited.add(power)) {
            return;
        }
        Object factory = power.getFactory();
        Object config = power.getConfiguration();

        if (factory instanceof ModelColorPower && config instanceof ColorConfiguration color) {
            visuals.hasModelColor = true;
            visuals.red *= clampColor(color.red());
            visuals.green *= clampColor(color.green());
            visuals.blue *= clampColor(color.blue());
            visuals.alpha *= clampColor(color.alpha());
        } else if (factory instanceof InvisibilityPower && config instanceof InvisibilityConfiguration inv) {
            visuals.invisible = true;
            if (!inv.renderArmor()) {
                visuals.invisibilityRendersArmor = false;
            }
        } else if (factory instanceof ElytraFlightPower && config instanceof ElytraFlightConfiguration elytra) {
            visuals.elytraFlight = true;
            if (elytra.render()) {
                visuals.renderElytra = true;
                if (elytra.texture() != null) {
                    visuals.elytraTexture = elytra.texture();
                }
            }
        } else if (factory instanceof EntityGlowPower && config instanceof EntityGlowConfiguration glow) {
            if (ApoliPowers.SELF_GLOW.isPresent() && factory == ApoliPowers.SELF_GLOW.get()) {
                visuals.selfGlow = true;
                ColorConfiguration color = glow.color();
                if (color != null) {
                    visuals.glowR = clampColor(color.red());
                    visuals.glowG = clampColor(color.green());
                    visuals.glowB = clampColor(color.blue());
                }
            }
        } else if (factory instanceof ParticlePower && config instanceof ParticleConfiguration particle) {
            visuals.particles.add(particle);
        }

        ResourceLocation factoryId = ApugliCompat.getFactoryId(power);
        float powerScale = SoftCompatVisuals.inspectPowerScale(power, factoryId);
        if (Math.abs(powerScale - 1.0F) > 0.001F) {
            visuals.scale *= powerScale;
        }
        SoftCompatVisuals.inspectOverlays(power, factoryId, visuals.overlays);

        try {
            for (Holder<ConfiguredPower<?, ?>> child : power.getChildren()) {
                if (child.isBound()) {
                    collectVisualsRecursive(child.value(), visited, visuals);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static List<Badge> fetchBadges(ConfiguredPower<?, ?> power) {
        try {
            ResourceLocation regName = power.getRegistryName();
            if (regName == null) {
                return List.of();
            }
            List<Badge> badges = BadgeManager.getPowerBadges(regName);
            return badges != null ? List.copyOf(badges) : List.of();
        } catch (Throwable ignored) {
            return List.of();
        }
    }

    @Nullable
    private static ResourceLocation resolveOriginId(Holder<Origin> holder) {
        Optional<ResourceKey<Origin>> key = holder.unwrap().map(Optional::of, origin -> {
            try {
                var reg = OriginsAPI.getOriginsRegistry(null);
                return reg != null ? reg.getResourceKey(origin) : Optional.empty();
            } catch (Throwable ignored) {
                return Optional.empty();
            }
        });
        return key.map(ResourceKey::location).orElse(null);
    }

    private static ItemStack sanitizeIcon(@Nullable ItemStack raw, @Nullable Player player) {
        if (raw == null || raw.isEmpty()) {
            return new ItemStack(Items.PAPER);
        }
        ItemStack copy = raw.copy();
        if (copy.is(Items.PLAYER_HEAD) && player != null) {
            if (!copy.hasTag() || !copy.getTag().contains("SkullOwner")) {
                copy.getOrCreateTag().putString("SkullOwner", player.getDisplayName().getString());
            }
        }
        return copy;
    }

    private static float clampColor(float v) {
        return Float.isFinite(v) ? Math.max(0.0F, Math.min(1.0F, v)) : 1.0F;
    }

    private static String formatNamespace(String ns) {
        if (ns == null || ns.isEmpty()) {
            return "";
        }
        String[] parts = ns.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return sb.toString();
    }

    private static final class VisualAccumulator {
        float red = 1.0F;
        float green = 1.0F;
        float blue = 1.0F;
        float alpha = 1.0F;
        boolean hasModelColor;
        boolean invisible;
        boolean invisibilityRendersArmor = true;
        boolean elytraFlight;
        boolean renderElytra;
        @Nullable ResourceLocation elytraTexture;
        boolean selfGlow;
        float glowR = 1.0F;
        float glowG = 0.92F;
        float glowB = 0.55F;
        final List<ParticleConfiguration> particles = new ArrayList<>();
        float scale = 1.0F;
        final List<VisualPreviewProfile.OverlaySpec> overlays = new ArrayList<>();
    }
}
