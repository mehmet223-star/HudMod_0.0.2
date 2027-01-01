package com.example.hudmod.mixin;

import com.example.hudmod.ModHooks;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyMixin {
    /** Özel gökyüzü: gökyüzü rengini, yıldız parlaklığını ve gün batımı ışımasını stile göre değiştirir. */
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void hudmod$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (!ModHooks.skyOn(world)) return;
        var acc = (SkyStateAccess) (Object) state;
        acc.hudmod$setSkyColor(ModHooks.skyTop(acc.hudmod$getSkyColor()));
        acc.hudmod$setStars(ModHooks.skyStars(acc.hudmod$getStars()));
        int g = ModHooks.skyGlow();
        if (g != 0) acc.hudmod$setGlow(g);
    }
}
