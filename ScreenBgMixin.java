package com.example.hudmod.mixin;

import com.example.hudmod.MenuBg;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenBgMixin {
    /** Ana ekranda seçili Rift arka plan temasını çizer, oyunun panoramasını iptal eder. */
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void hudmod$bg(DrawContext c, int mx, int my, float delta, CallbackInfo ci) {
        Screen s = (Screen) (Object) this;
        if (s instanceof TitleScreen && MenuBg.title(c, s.width, s.height)) ci.cancel();
    }

    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void hudmod$pano(DrawContext c, float delta, CallbackInfo ci) {
        Screen s = (Screen) (Object) this;
        if (s instanceof TitleScreen && MenuBg.title(c, s.width, s.height)) ci.cancel();
    }
}
