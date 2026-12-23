package com.otectus.originsguiplus.client.api;

import com.otectus.originsguiplus.OriginsGuiPlusMod;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.client.OriginsClient;
import net.minecraft.core.Holder;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Scoped client-side handoff allowing an external character-creation host (such as Runecraft Core inside
 * MCA Destiny) to claim initial Origins layer selection so Origins GUI+ does not replace or hijack that
 * initial chooser while preserving standalone choosers, View Origin, and Orb flows.
 */
public final class ExternalSelectionHandoff {
    private static final List<Predicate<List<Holder<OriginLayer>>>> CLAIMS = new CopyOnWriteArrayList<>();

    private ExternalSelectionHandoff() {}

    public static void register(Predicate<List<Holder<OriginLayer>>> claim) {
        Objects.requireNonNull(claim, "claim");
        if (!CLAIMS.contains(claim)) {
            CLAIMS.add(claim);
        }
    }

    public static void unregister(Predicate<List<Holder<OriginLayer>>> claim) {
        if (claim != null) {
            CLAIMS.remove(claim);
        }
    }

    /**
     * Returns true when an external host claims the supplied initial-selection layers.
     * Orb-driven reselections are never suppressed by this hook.
     */
    public static boolean isExternallyHosted(@Nullable List<Holder<OriginLayer>> layers) {
        if (layers == null || layers.isEmpty() || CLAIMS.isEmpty()) {
            return false;
        }
        try {
            if (OriginsClient.SELECTION_WAS_ORB) {
                return false;
            }
        } catch (Throwable ignored) {
        }
        for (Predicate<List<Holder<OriginLayer>>> claim : CLAIMS) {
            try {
                if (claim.test(layers)) {
                    return true;
                }
            } catch (RuntimeException e) {
                OriginsGuiPlusMod.LOGGER.warn("[OriginsGUI+] ExternalSelectionHandoff claim threw: {}", e.toString());
            }
        }
        return false;
    }
}
