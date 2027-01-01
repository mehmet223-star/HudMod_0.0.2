package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

/** Süzülen Kalıntılar: oyuncunun çevresinde dünyada yavaşça süzülen, parlayan küçük nesneler. Sadece görsel. */
final class Extra14 {
    private Extra14() {}

    static RelicMod relics;

    static void init() {
        relics = new RelicMod(false);
        relics.desc = "Çevrende havada yavaşça süzülen, parlayan küçük nesneler (yıldız, elmas, küre, kalp, kar tanesi, halka). Yaklaştıkça büyür, F5'te de görünür. Sadece görseldir.";
        Mods.add(relics.at(0, 0, 0, 0), false);
    }

    static void overlay(DrawContext c, MinecraftClient mc, int sw, int sh) {
        if (relics != null && relics.active) relics.render(c, mc, sw, sh);
    }

    static final class RelicMod extends Mod {
        private static final int CAP = 24;
        private final Setting sStyle, sCol, sCnt, sRad, sSize, sSpd, sGlow;
        private final double[] ox = new double[CAP], oy = new double[CAP], oz = new double[CAP];
        private final long[] born = new long[CAP], life = new long[CAP], seed = new long[CAP];
        private long counter;

        RelicMod(boolean en) {
            super("relics", "Floating Relics", Cat.VIS, Items.AMETHYST_SHARD, false, en);
            sStyle = Setting.choice("style", "Stil", 0, "Yıldızlar", "Elmaslar", "Küreler", "Kalpler", "Kar taneleri", "Halkalar", "Ateş böcekleri");
            sCol = Setting.color("col", "Renk", 5);
            sCnt = Setting.num("cnt", "Adet", 3, CAP, 1, 10, "");
            sRad = Setting.num("rad", "Alan", 2, 10, 1, 5, " blok");
            sSize = Setting.num("size", "Boyut", 50, 250, 10, 100, "%");
            sSpd = Setting.num("spd", "Hız", 30, 200, 10, 100, "%");
            sGlow = Setting.bool("glow", "Parlama", true);
            add(sStyle);
            add(sCol);
            add(sCnt);
            add(sRad);
            add(sSize);
            add(sSpd);
            add(sGlow);
        }

        private void respawn(MinecraftClient mc, int i, long now, boolean stagger) {
            var p = mc.player;
            long s = ++counter * 7919L + i * 104729L + now;
            seed[i] = s;
            double ang = Fx.rnd(s, 1) * Math.PI * 2;
            double r = 1.4 + Fx.rnd(s, 2) * Math.max(0.5, sRad.value - 1.4);
            ox[i] = p.getX() + Math.cos(ang) * r;
            oz[i] = p.getZ() + Math.sin(ang) * r;
            oy[i] = p.getY() - 0.2 + Fx.rnd(s, 3) * 2.8;
            life[i] = 4500 + (long) (Fx.rnd(s, 4) * 3500);
            born[i] = stagger ? now - (long) (Fx.rnd(s, 5) * life[i]) : now;
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            var p = mc.player;
            if (p == null || mc.world == null || mc.currentScreen != null) return;
            long now = System.currentTimeMillis();
            int n = sCnt.value;
            Wire w = Wire.of(mc, sw, sh, Wire.partial());
            int base = Mods.colorOf(sCol.value, Mods.accent()) & 0xFFFFFF;
            boolean rainbow = sCol.value == Setting.RAINBOW;
            double spd = sSpd.value / 100.0, sz = sSize.value / 100.0;
            int st = sStyle.value;
            for (int i = 0; i < n; i++) {
                if (life[i] == 0) respawn(mc, i, now, true);
                double age = (now - born[i]) / (double) life[i];
                if (age >= 1.0) { respawn(mc, i, now, false); age = 0; }
                long s = seed[i];
                double el = (now - born[i]) / 1000.0 * spd;
                double wx = ox[i] + Math.sin(el * 0.9 + Fx.rnd(s, 6) * 6.28) * 0.35;
                double wz = oz[i] + Math.cos(el * 0.7 + Fx.rnd(s, 7) * 6.28) * 0.35;
                double wy = oy[i] + el * 0.18 + Math.sin(el * 1.3 + Fx.rnd(s, 8) * 6.28) * 0.12;
                double dxp = wx - p.getX(), dzp = wz - p.getZ();
                if (dxp * dxp + dzp * dzp > (sRad.value + 3) * (sRad.value + 3)) { life[i] = 0; continue; }
                var bp = BlockPos.ofFloored(wx, wy, wz);
                var bs = mc.world.getBlockState(bp);
                if (bs.isSolidBlock(mc.world, bp)) continue;
                double[] pr = w.proj(wx, wy, wz);
                if (pr == null) continue;
                double fade = age < 0.15 ? age / 0.15 : age > 0.75 ? (1 - age) / 0.25 : 1.0;
                int a = (int) (235 * fade);
                if (a < 8) continue;
                int rgb = rainbow ? Fx.hue((float) (Fx.rnd(s, 9) + now % 4000L / 4000.0), 0.65f, 1f) : base;
                int px = (int) pr[0], py = (int) pr[1];
                if (px < -60 || px > sw + 60 || py < -60 || py > sh + 60) continue;
                double wsize = 0.16 * sz * (0.8 + Fx.rnd(s, 10) * 0.5);
                int r = (int) Math.max(3, Math.min(48, w.ppb(pr[2]) * wsize));
                int soft = Fx.mix(rgb, 0xFFFFFF, 0.45f);
                if (sGlow.on()) Fx.glow(c, px, py, Math.max(2, r * 6 / 10), rgb, a);
                switch (st) {
                    case 1 -> {
                        double sq = Math.abs(Math.cos(el * 1.1 + Fx.rnd(s, 11) * 6.28)) * 0.6 + 0.4;
                        int rx = Math.max(2, (int) (r * 0.7 * sq));
                        Fx.diamond(c, px, py, rx, r, (a << 24) | rgb, (a * 2 / 3 << 24) | soft);
                    }
                    case 2 -> {
                        Fx.disc(c, px, py, r, (a * 3 / 4 << 24) | rgb);
                        Fx.disc(c, px - r / 4, py - r / 4, Math.max(1, r / 2), (a / 2 << 24) | soft);
                        Fx.disc(c, px - r / 3, py - r / 3, Math.max(1, r / 5), (a << 24) | 0xFFFFFF);
                    }
                    case 3 -> {
                        Fx.heart(c, px, py, r, (a << 24) | rgb);
                        Fx.heart(c, px - r / 4, py - r / 3, Math.max(1, r / 4), (a / 2 << 24) | soft);
                    }
                    case 4 -> {
                        double rot = el * 0.5 + Fx.rnd(s, 12) * 6.28;
                        for (int q = 0; q < 3; q++) {
                            double an = rot + q * Math.PI / 3;
                            double cx = Math.cos(an) * r, cy = Math.sin(an) * r;
                            Fx.line(c, px - cx, py - cy, px + cx, py + cy, (a << 24) | soft, Math.max(1, r / 6));
                        }
                        Fx.disc(c, px, py, Math.max(1, r / 5), (a << 24) | 0xFFFFFF);
                    }
                    case 5 -> {
                        Fx.ring(c, px, py, r, 16, (a << 24) | rgb, Math.max(1, r / 5));
                        Fx.ring(c, px, py, r * 0.55, 12, (a / 2 << 24) | soft, 1);
                        Fx.disc(c, px, py, Math.max(1, r / 6), (a << 24) | 0xFFFFFF);
                    }
                    case 6 -> {
                        double pl = 0.55 + 0.45 * Math.sin(el * 3.2 + Fx.rnd(s, 13) * 6.28);
                        int ra = (int) (a * pl);
                        Fx.glow(c, px, py, Math.max(2, r * 9 / 10), rgb, ra);
                        Fx.disc(c, px, py, Math.max(1, r / 4), (ra << 24) | 0xFFFFFF);
                    }
                    default -> {
                        Fx.sparkle(c, px, py, r, (a << 24) | soft);
                        Fx.sparkle(c, px, py, Math.max(1, r / 2), (a << 24) | 0xFFFFFF);
                    }
                }
            }
        }
    }
}
