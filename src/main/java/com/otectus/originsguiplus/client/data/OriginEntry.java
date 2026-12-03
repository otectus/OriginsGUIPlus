package com.otectus.originsguiplus.client.data;

import io.github.apace100.origins.badge.Badge;
import io.github.apace100.origins.origin.Impact;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Cached metadata and visual profile for a single origin (or synthetic Random entry).
 */
public final class OriginEntry {

    public record PowerEntry(
            ConfiguredPower<?, ?> power,
            Component name,
            Component description,
            List<Badge> badges
    ) {}

    private final Holder<Origin> originHolder;
    @Nullable
    private final ResourceLocation originId;
    private final String namespace;
    private final String displayNamespace;
    private final ItemStack icon;
    private final Component name;
    private final Component description;
    private final Impact impact;
    private final boolean choosable;
    private final boolean random;
    private final List<PowerEntry> visiblePowers;
    private final VisualPreviewProfile visualProfile;
    private final String searchHaystack;

    public OriginEntry(
            Holder<Origin> originHolder,
            @Nullable ResourceLocation originId,
            String namespace,
            String displayNamespace,
            ItemStack icon,
            Component name,
            Component description,
            Impact impact,
            boolean choosable,
            boolean random,
            List<PowerEntry> visiblePowers,
            VisualPreviewProfile visualProfile,
            String searchHaystack
    ) {
        this.originHolder = originHolder;
        this.originId = originId;
        this.namespace = namespace;
        this.displayNamespace = displayNamespace;
        this.icon = icon;
        this.name = name;
        this.description = description;
        this.impact = impact;
        this.choosable = choosable;
        this.random = random;
        this.visiblePowers = List.copyOf(visiblePowers);
        this.visualProfile = visualProfile;
        this.searchHaystack = searchHaystack.toLowerCase(Locale.ROOT);
    }

    public Holder<Origin> originHolder() { return originHolder; }
    @Nullable public ResourceLocation originId() { return originId; }
    public String namespace() { return namespace; }
    public String displayNamespace() { return displayNamespace; }
    public ItemStack icon() { return icon; }
    public Component name() { return name; }
    public Component description() { return description; }
    public Impact impact() { return impact; }
    public boolean choosable() { return choosable; }
    public boolean random() { return random; }
    public List<PowerEntry> visiblePowers() { return visiblePowers; }
    public VisualPreviewProfile visualProfile() { return visualProfile; }

    public boolean isSelectable() {
        if (random) {
            return true;
        }
        return originHolder.isBound()
                && originHolder.value() != Origin.EMPTY
                && choosable;
    }

    public boolean matchesFilter(String queryLower, @Nullable Impact impactFilter) {
        if (random) {
            return (queryLower == null || queryLower.isEmpty()) && impactFilter == null;
        }
        if (impactFilter != null && impact != impactFilter) {
            return false;
        }
        if (queryLower == null || queryLower.isEmpty()) {
            return true;
        }
        return searchHaystack.contains(queryLower);
    }
}
