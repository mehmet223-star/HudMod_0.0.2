package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

/** Gökyüzü ve Sis: gökyüzü/ufuk rengi, yıldızlar ve sis yoğunluğu. Sadece görsel. */
final class Extra15 {
    private Extra15() {}

    static SkyMod sky;

    static final String[] NAMES = {"Galaksi", "Pembe Nebula", "Aurora", "Gün Batımı", "Altın Saat", "Şeker Bulutu",
            "Kızıl Ay", "Buz Mavisi", "Okyanus Gecesi", "Toksik Yeşil", "Gece Yarısı", "Fırtına", "Lavanta", "Şafak"};
    //                         üst        ufuk/sis   yıldız  gün batımı ışıması
    static final int[][] STY = {
            {0x2A0A5E, 0x7A2CC8, 100, 0xB04CFF},
            {0x5A1466, 0xE0559E, 100, 0xFF7AC0},
            {0x1B0B3B, 0x29B6A0, 90, 0x40FFC0},
            {0x5B2A86, 0xFF9A4D, 30, 0xFF7A30},
            {0xE8A33D, 0xFFD27A, 0, 0xFFB040},
            {0xF08CC0, 0xFFD1E3, 0, 0xFFA0D0},
            {0x2B0606, 0x9B1B1B, 80, 0xFF2020},
            {0x7FC8F8, 0xDFF3FF, 0, 0xA0E0FF},
            {0x021B3A, 0x0C6A8A, 100, 0x30B0E0},
            {0x0C2A10, 0x5BE03A, 70, 0x80FF40},
            {0x02030A, 0x0B1030, 100, 0x2040A0},
            {0x4A4F55, 0x8A9096, 0, 0x9098A0},
            {0x4B3A8C, 0xC9A8F0, 60, 0xD0A0FF},
            {0x3A2A6A, 0xFFB38A, 50, 0xFF9060},
    };

    static void init() {
        sky = new SkyMod(false);
        sky.desc = "Özel gökyüzü: 14 hazır gökyüzü (galaksi, aurora, gün batımı...), gündüz bile yıldızlar ve ayarlanabilir sis. Sadece görseldir.";
        Mods.add(sky.at(0, 0, 0, 0), false);
    }

    static final class SkyMod extends Mod {
        final Setting sShader, sStyle, sStars, sFog, sFogCol, sShoot, sMoon, sPlan, sAur, sNeb;

        SkyMod(boolean en) {
            super("customsky", "Gökyüzü & Sis", Cat.VIS, Items.ENDER_EYE, false, en);
            sShader = Setting.bool("shader", "Shader gökyüzü (texture gibi)", true);
            sStyle = Setting.choice("style", "Gökyüzü", 0, NAMES);
            sStars = Setting.bool("stars", "Yıldızlar", true);
            sFog = Setting.choice("fog", "Sis yoğunluğu", 2, "Yok (uzak)", "Hafif", "Normal", "Yoğun", "Çok yoğun");
            sFogCol = Setting.bool("fogcol", "Sis rengi gökyüzüne uysun", true);
            sShoot = Setting.choice("shoot", "Kayan yıldızlar", 2, "Kapalı", "Az", "Orta", "Çok");
            sMoon = Setting.bool("bigmoon", "Parlak ay", true);
            sPlan = Setting.bool("planets", "Gezegenler", true);
            sAur = Setting.bool("aurora", "Aurora", true);
            sNeb = Setting.bool("nebula", "Nebula bulutları", true);
            add(sShader);
            add(sStyle);
            add(sShoot);
            add(sMoon);
            add(sPlan);
            add(sAur);
            add(sNeb);
            add(sStars);
            add(sFog);
            add(sFogCol);
        }

        int[] cur() { return STY[Math.max(0, Math.min(STY.length - 1, sStyle.value))]; }
    }

    static boolean on(Object world) {
        var s = sky;
        if (s == null || !s.active) return false;
        var mc = MinecraftClient.getInstance();
        if (mc.world == null || world != mc.world) return false;
        var dim = mc.world.getDimension();
        return dim.hasSkyLight() && !dim.hasCeiling();
    }
}
