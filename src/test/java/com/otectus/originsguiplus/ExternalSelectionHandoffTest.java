package com.otectus.originsguiplus;

import com.otectus.originsguiplus.client.api.ExternalSelectionHandoff;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.client.OriginsClient;
import net.minecraft.core.Holder;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalSelectionHandoffTest {

    @Test
    void handoffClaimsOnlyNonOrbSelectionsAndUnregistersCleanly() {
        List<Holder<OriginLayer>> dummy = List.of(Holder.direct(null));
        Predicate<List<Holder<OriginLayer>>> claim = layers -> layers.size() == 1;
        assertFalse(ExternalSelectionHandoff.isExternallyHosted(dummy));

        ExternalSelectionHandoff.register(claim);
        boolean previousOrb = OriginsClient.SELECTION_WAS_ORB;
        try {
            OriginsClient.SELECTION_WAS_ORB = false;
            assertTrue(ExternalSelectionHandoff.isExternallyHosted(dummy));

            OriginsClient.SELECTION_WAS_ORB = true;
            assertFalse(ExternalSelectionHandoff.isExternallyHosted(dummy));
        } finally {
            OriginsClient.SELECTION_WAS_ORB = previousOrb;
            ExternalSelectionHandoff.unregister(claim);
        }
        assertFalse(ExternalSelectionHandoff.isExternallyHosted(dummy));
    }
}
