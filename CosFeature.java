package com.example.hudmod;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;

/** Kozmetikleri sadece kendi oyuncunun modeline ekleyen özellik çizicisi. */
final class CosFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    CosFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx) {
        super(ctx);
    }

    static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer pr) helper.register(new CosFeature(pr));
        });
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        try {
            var mc = MinecraftClient.getInstance();
            boolean mine = state.id == Cosmetics.PREVIEW_ID || (mc.player != null && state.id == mc.player.getId());
            if (!mine || state.invisible) return;
            if (!Cosmetics.any() && Cosmetics.previewIdx == 0) return;
            Cosmetics.render(getContextModel(), matrices, queue, light);
        } catch (Throwable ignored) {}
    }
}
