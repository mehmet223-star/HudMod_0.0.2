package com.example.hudmod;

import net.minecraft.item.Items;

/** Islak Zemin Yansıması: yağmurda su birikintileri ve ekran-uzayı yansıma (shader). Sadece görsel. */
final class Extra18 {
    private Extra18() {}

    static WetMod wet;
    static float wetness;

    static void init() {
        wet = new WetMod(false);
        wet.desc = "Yağmurda zeminde su birikintileri ve gerçek yansıma (shader). Düşük kalitede hafiftir; telefonda Düşük/Orta önerilir.";
        Mods.add(wet.at(0, 0, 0, 0), false);
    }

    static final class WetMod extends Mod {
        final Setting sQual, sStr, sAlways;

        WetMod(boolean en) {
            super("wetrefl", "Islak Yansıma", Cat.VIS, Items.WATER_BUCKET, false, en);
            sQual = Setting.choice("qual", "Kalite", 0, "Düşük", "Orta", "Yüksek");
            sStr = Setting.num("str", "Yansıma gücü", 10, 100, 5, 80, "%");
            sAlways = Setting.bool("always", "Her zaman ıslak (test)", false);
            add(sQual);
            add(sStr);
            add(sAlways);
        }

        int steps() { return sQual.value == 0 ? 8 : sQual.value == 1 ? 14 : 22; }
    }
}
