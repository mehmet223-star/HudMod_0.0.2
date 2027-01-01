package com.example.hudmod.mixin;

import com.example.hudmod.ModHooks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FogRenderer.class)
public class FogMixin {
    @ModifyReturnValue(method = "getFogColor", at = @At("RETURN"))
    private Vector4f hudmod$color(Vector4f orig) {
        return ModHooks.fogColor(orig);
    }

    @ModifyVariable(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float hudmod$envStart(float v) { return v * ModHooks.fogMul(); }

    @ModifyVariable(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float hudmod$envEnd(float v) { return v * ModHooks.fogMul(); }

    @ModifyVariable(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float hudmod$rdEnd(float v) { return v * ModHooks.fogMul(); }
}
