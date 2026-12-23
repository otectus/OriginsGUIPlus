package com.otectus.originsguiplus.api;

import com.otectus.originsguiplus.OriginsGuiPlusMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Lets another mod dress the selection preview for an origin, e.g. a class showing its starter armour and weapon.
 * Register from client setup. Providers are asked in registration order; the first non-empty answer wins.
 * Hands are always shown; armour follows the preview's Armor toggle like the player's own armour.
 */
public final class PreviewEquipment {
    @FunctionalInterface
    public interface Provider {
        /** Items per slot for this origin, or null/empty when the provider has nothing for it. Returned stacks are not copied. */
        @Nullable
        Map<EquipmentSlot, ItemStack> equipment(ResourceLocation originId);
    }

    private static final List<Provider> PROVIDERS = new CopyOnWriteArrayList<>();

    private PreviewEquipment() {}

    public static void register(Provider provider) {
        PROVIDERS.add(provider);
    }

    public static Map<EquipmentSlot, ItemStack> forOrigin(@Nullable ResourceLocation originId) {
        if (originId == null) {
            return Map.of();
        }
        for (Provider provider : PROVIDERS) {
            try {
                Map<EquipmentSlot, ItemStack> out = provider.equipment(originId);
                if (out != null && !out.isEmpty()) {
                    return out;
                }
            } catch (RuntimeException e) {
                OriginsGuiPlusMod.LOGGER.warn("[OriginsGUI+] A preview equipment provider failed for {}: {}", originId, e.toString());
            }
        }
        return Map.of();
    }
}
