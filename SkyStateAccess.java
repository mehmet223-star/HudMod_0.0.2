package com.example.hudmod.mixin;

import net.minecraft.client.render.state.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SkyRenderState.class)
public interface SkyStateAccess {
    @Accessor("skyColor")
    int hudmod$getSkyColor();

    @Accessor("skyColor")
    void hudmod$setSkyColor(int v);

    @Accessor("starBrightness")
    float hudmod$getStars();

    @Accessor("starBrightness")
    void hudmod$setStars(float v);

    @Accessor("sunriseAndSunsetColor")
    void hudmod$setGlow(int v);
}
