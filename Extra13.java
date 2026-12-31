package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/**
 * Özel FOV. Dünya görüntüsü için oyun ayarındaki FOV değerini (Zoom modülü gibi) doğrudan yazar,
 * böylece 110 sınırını da aşar; el FOV'u ise getFov kancasıyla ayrı ayarlanır. Sadece görseldir.
 */
final class Extra13 {
    private Extra13() {}

    static CustomFovMod fov;

    static void init() {
        fov = new CustomFovMod(false);
        fov.desc = "Oyun ayarından bağımsız FOV değeri (110 üstü dahil) ve istersen ayrı el FOV'u. Kapatınca eski ayar geri gelir.";
        Mods.add(fov.at(0, 0, 0, 0), false);
    }

    static final class CustomFovMod extends Mod {
        private final Setting sFov, sHandOn, sHand, sShow;
        private int orig = -1;

        CustomFovMod(boolean en) {
            super("customfov", "Özel FOV", Cat.UTIL, Items.SPYGLASS, false, en);
            interval = 2;
            sFov = Setting.num("fov", "FOV", 30, 140, 1, 90, "°");
            sHandOn = Setting.bool("handon", "Ayrı el FOV'u", false);
            sHand = Setting.num("hand", "El FOV", 30, 140, 1, 70, "°");
            sShow = Setting.bool("showtxt", "FOV yazısını ekranda göster", false);
            add(sFov);
            add(sHandOn);
            add(sHand);
            add(sShow);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.options == null) return;
            var opt = mc.options.getFov();
            if (Mods.zoomFactor() < 0.999f) return; // zoom açıkken ona karışma
            if (orig < 0) orig = opt.getValue();
            if (opt.getValue() != sFov.value) Mods.ZoomMod.setFov(opt, sFov.value);
            if (sShow.on() && mc.player != null) {
                mc.inGameHud.setOverlayMessage(Text.literal("FOV: " + opt.getValue() + "°" + (sHandOn.on() ? "  El: " + sHand.value + "°" : "")), false);
            }
        }

        @Override
        public void onDisable(MinecraftClient mc) {
            restore(mc);
        }

        void restore(MinecraftClient mc) {
            if (orig >= 0 && mc.options != null) {
                Mods.ZoomMod.setFov(mc.options.getFov(), orig);
                orig = -1;
            }
        }

        /** El çizimi (changing = false) için ayrı FOV; dünya değerine dokunmaz. */
        float fov(float value, boolean changing) {
            return !changing && sHandOn.on() ? sHand.value : value;
        }
    }
}
