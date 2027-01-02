package com.example.hudmod.mixin;

import com.example.hudmod.ModHooks;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dönüşümler: yerel oyuncunun model ölçeği. Sadece görsel. */
@Mixin(PlayerEntityRenderer.class)
public class PlayerScaleMixin {
    @Inject(method = {"scale", "method_4042"}, at = @At("TAIL"), require = 0)
    private void hudmod$tf(PlayerEntityRenderState state, MatrixStack matrices, CallbackInfo ci) {
        ModHooks.transform(state, matrices);
    }
}
