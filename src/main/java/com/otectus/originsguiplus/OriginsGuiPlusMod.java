package com.otectus.originsguiplus;

import com.otectus.originsguiplus.client.ClientScreenHooks;
import com.otectus.originsguiplus.config.OriginsGuiPlusConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Purely client-side UI overhaul for Origins (Forge) 1.20.1.
 */
@Mod(OriginsGuiPlusMod.MOD_ID)
public class OriginsGuiPlusMod {
    public static final String MOD_ID = "originsguiplus";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public OriginsGuiPlusMod() {
        ModLoadingContext.get().registerExtensionPoint(
                IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(
                        () -> IExtensionPoint.DisplayTest.IGNORESERVERONLY,
                        (remote, isServer) -> true
                )
        );
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, OriginsGuiPlusConfig.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientScreenHooks::register);
    }
}
