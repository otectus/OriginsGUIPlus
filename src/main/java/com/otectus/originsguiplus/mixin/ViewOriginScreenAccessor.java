package com.otectus.originsguiplus.mixin;

import io.github.apace100.origins.screen.ViewOriginScreen;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.core.Holder;
import net.minecraft.util.Tuple;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.ArrayList;

@Mixin(value = ViewOriginScreen.class, remap = false)
public interface ViewOriginScreenAccessor {
    @Accessor("originLayers")
    ArrayList<Tuple<Holder<OriginLayer>, Holder<Origin>>> originsguiplus$getOriginLayers();

    @Accessor("currentLayer")
    int originsguiplus$getCurrentLayer();
}
