package com.example.hudmod.mixin;

import com.example.hudmod.ModHooks;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    /** El Ayarları: eşya ve el çizilmeden önce konum, ölçek ve dönüş uygulanır (sadece görsel). */
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), require = 0)
    private void hudmod$hand(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand, float swingProgress,
                             ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        boolean right = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT);
        ModHooks.handTransform(matrices, player, tickProgress, right, hand == Hand.MAIN_HAND, item.isEmpty());
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), index = 5, argsOnly = true, require = 0)
    private float hudmod$swing(float swingProgress) {
        return ModHooks.viewSwing(swingProgress);
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), index = 7, argsOnly = true, require = 0)
    private float hudmod$equip(float equipProgress) {
        return ModHooks.viewEquip(equipProgress);
    }

    /** Vuruş Animasyonu: seçili stil vanilla sallamanın yerine geçer. */
    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void hudmod$swingAnim(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        if (ModHooks.swingAnim(matrices, arm == Arm.RIGHT, swingProgress)) ci.cancel();
    }
}
