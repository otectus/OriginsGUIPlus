package com.otectus.originsguiplus.mixin;

import io.github.apace100.origins.screen.ChooseOriginScreen;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(value = ChooseOriginScreen.class, remap = false)
public interface ChooseOriginScreenAccessor {
    @Accessor("layerList")
    List<Holder<OriginLayer>> originsguiplus$getLayerList();

    @Accessor("currentLayerIndex")
    int originsguiplus$getCurrentLayerIndex();

    @Accessor("maxSelection")
    int originsguiplus$getMaxSelection();

    @Accessor("originSelection")
    List<Holder<Origin>> originsguiplus$getOriginSelection();

    @Invoker("openNextLayerScreen")
    void originsguiplus$invokeOpenNextLayerScreen();
}
