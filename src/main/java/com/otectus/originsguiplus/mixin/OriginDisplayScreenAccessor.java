package com.otectus.originsguiplus.mixin;

import io.github.apace100.origins.screen.OriginDisplayScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = OriginDisplayScreen.class, remap = false)
public interface OriginDisplayScreenAccessor {
    @Accessor("showDirtBackground")
    boolean originsguiplus$getShowDirtBackground();
}
