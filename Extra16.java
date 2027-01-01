package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** Yer efektleri: zıplayınca yayılan karolar ve yağmurda yerde halkalar. Sadece görsel. */
final class Extra16 {
    private Extra16() {}

    static TileMod tiles;
    static RainMod rain;

    static void init() {
        tiles = new TileMod(false);
        tiles.desc = "Zıpladığında ve yere indiğinde ayağının altından blok blok yayılan, solan karo dalgası. F5'te de görünür. Sadece görseldir.";
        Mods.add(tiles.at(0, 0, 0, 0), false);
        rain = new RainMod(false);
        rain.desc = "Yağmur yağarken yerde yayılan şeffaf halkalar (su sıçramaları). Sadece görseldir.";
        Mods.add(rain.at(0, 0, 0, 0), false);
    }

    static void overlay(DrawContext c, MinecraftClient mc, int sw, int sh) {
        if (tiles != null && tiles.active) tiles.render(c, mc, sw, sh);
        if (rain != null && rain.active) rain.render(c, mc, sw, sh);
    }

    // ================= Zıplama Karoları =================
    static final class TileMod extends Mod {
        private static final int CAP = 3, R = 5, D = R * 2 + 1;
        private final Setting sTheme, sCol, sStyle, sRad, sDur, sJump, sLand;
        private final int[] cx = new int[CAP], cz = new int[CAP];
        private final long[] t0 = new long[CAP];
        private final float[][] ty = new float[CAP][D * D];
        private final boolean[] big = new boolean[CAP];
        private int head;
        private boolean wasGround = true;
        private int air;

        TileMod(boolean en) {
            super("jumptiles", "Zıplama Karoları", Cat.UTIL, Items.LIGHT_GRAY_CONCRETE, false, en);
            interval = 1;
            sStyle = Setting.choice("style", "Stil", 0, "Çerçeve", "Dolgulu çizgi", "Çift çerçeve", "Köşeler");
            sTheme = Setting.bool("theme", "Tema rengini kullan", true);
            sCol = Setting.color("col", "Renk (tema kapalıysa)", 5);
            sRad = Setting.num("rad", "Yarıçap", 2, R, 1, 4, " blok");
            sDur = Setting.num("dur", "Süre", 400, 1600, 100, 800, " ms");
            sJump = Setting.bool("jump", "Zıplayınca", true);
            sLand = Setting.bool("land", "Yere inince", true);
            add(sStyle);
            add(sTheme);
            add(sCol);
            add(sRad);
            add(sDur);
            add(sJump);
            add(sLand);
        }

        private void spawn(MinecraftClient mc, boolean land) {
            var p = mc.player;
            int k = head;
            head = (head + 1) % CAP;
            cx[k] = (int) Math.floor(p.getX());
            cz[k] = (int) Math.floor(p.getZ());
            int by = (int) Math.floor(p.getY());
            big[k] = land;
            for (int dx = -R; dx <= R; dx++) {
                for (int dz = -R; dz <= R; dz++) {
                    float y = Float.NaN;
                    for (int yy = by + 1; yy >= by - 3; yy--) {
                        var bp = new BlockPos(cx[k] + dx, yy, cz[k] + dz);
                        var st = mc.world.getBlockState(bp);
                        if (st.isSolidBlock(mc.world, bp)) {
                            var up = new BlockPos(cx[k] + dx, yy + 1, cz[k] + dz);
                            if (!mc.world.getBlockState(up).isSolidBlock(mc.world, up)) y = yy + 1.02f;
                            break;
                        }
                    }
                    ty[k][(dx + R) * D + (dz + R)] = y;
                }
            }
            t0[k] = System.currentTimeMillis();
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) { air = 0; wasGround = true; return; }
            boolean g = p.isOnGround();
            if (wasGround && !g && p.getVelocity().y > 0.1 && sJump.on()) spawn(mc, false);
            if (!g) air++;
            if (!wasGround && g) {
                if (air >= 4 && sLand.on()) spawn(mc, true);
                air = 0;
            }
            wasGround = g;
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (mc.player == null || mc.world == null) return;
            long now = System.currentTimeMillis();
            long dur = Math.max(200, sDur.value);
            int base = sTheme.on() ? (Mods.accent() & 0xFFFFFF) : (Mods.colorOf(sCol.value, 0xFF55FFFF) & 0xFFFFFF);
            Wire w = null;
            int st = sStyle.value;
            for (int k = 0; k < CAP; k++) {
                if (t0[k] == 0) continue;
                float t = (now - t0[k]) / (float) dur;
                if (t >= 1f) { t0[k] = 0; continue; }
                if (w == null) w = Wire.of(mc, sw, sh, Wire.partial());
                double maxR = sRad.value * (big[k] ? 1.0 : 0.8) + 0.5;
                double front = maxR * (1 - (1 - t) * (1 - t));
                double px = cx[k] + 0.5, pz = cz[k] + 0.5;
                for (int dx = -R; dx <= R; dx++) {
                    for (int dz = -R; dz <= R; dz++) {
                        float y = ty[k][(dx + R) * D + (dz + R)];
                        if (Float.isNaN(y)) continue;
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (d > sRad.value + 0.6) continue;
                        double band = 1.0 - Math.abs(d - front) / 1.4;
                        if (band <= 0) continue;
                        int a = (int) (210 * band * (1 - t));
                        if (a < 10) continue;
                        double x0 = cx[k] + dx + 0.06, x1 = cx[k] + dx + 0.94, z0 = cz[k] + dz + 0.06, z1 = cz[k] + dz + 0.94;
                        int col = (a << 24) | base;
                        if (st == 3) {
                            double L = 0.28;
                            corner(w, c, x0, z0, y, L, L, col);
                            corner(w, c, x1, z0, y, -L, L, col);
                            corner(w, c, x0, z1, y, L, -L, col);
                            corner(w, c, x1, z1, y, -L, -L, col);
                            continue;
                        }
                        w.seg(c, x0, y, z0, x1, y, z0, col, 1);
                        w.seg(c, x1, y, z0, x1, y, z1, col, 1);
                        w.seg(c, x1, y, z1, x0, y, z1, col, 1);
                        w.seg(c, x0, y, z1, x0, y, z0, col, 1);
                        if (st == 2) {
                            double i0 = 0.22, i1 = 0.78;
                            int c2 = (a / 2 << 24) | Fx.mix(base, 0xFFFFFF, 0.4f);
                            w.seg(c, cx[k] + dx + i0, y, cz[k] + dz + i0, cx[k] + dx + i1, y, cz[k] + dz + i0, c2, 1);
                            w.seg(c, cx[k] + dx + i1, y, cz[k] + dz + i0, cx[k] + dx + i1, y, cz[k] + dz + i1, c2, 1);
                            w.seg(c, cx[k] + dx + i1, y, cz[k] + dz + i1, cx[k] + dx + i0, y, cz[k] + dz + i1, c2, 1);
                            w.seg(c, cx[k] + dx + i0, y, cz[k] + dz + i1, cx[k] + dx + i0, y, cz[k] + dz + i0, c2, 1);
                        } else if (st == 1) {
                            int c2 = (a / 3 << 24) | base;
                            for (int q = 1; q <= 3; q++) {
                                double zz = cz[k] + dz + q * 0.25;
                                w.seg(c, x0, y, zz, x1, y, zz, c2, 2);
                            }
                        }
                    }
                }
            }
        }

        private static void corner(Wire w, DrawContext c, double x, double z, double y, double lx, double lz, int col) {
            w.seg(c, x, y, z, x + lx, y, z, col, 2);
            w.seg(c, x, y, z, x, y, z + lz, col, 2);
        }
    }

    // ================= Yağmur Sıçramaları =================
    static final class RainMod extends Mod {
        private static final int CAP = 40;
        private final Setting sTheme, sCol, sDen, sRad, sStyle;
        private final double[] rx = new double[CAP], ry = new double[CAP], rz = new double[CAP];
        private final long[] rt = new long[CAP];
        private int head;
        private long last;
        private double acc;

        RainMod(boolean en) {
            super("rainripples", "Yağmur Sıçramaları", Cat.UTIL, Items.WATER_BUCKET, false, en);
            sStyle = Setting.choice("style", "Stil", 0, "Halka", "Çift halka", "Damla");
            sTheme = Setting.bool("theme", "Yağmur mavisi (kapalıysa tema rengi)", true);
            sCol = Setting.color("col", "Renk", 5);
            sDen = Setting.num("den", "Yoğunluk", 1, 5, 1, 3, "");
            sRad = Setting.num("rad", "Alan", 3, 8, 1, 6, " blok");
            add(sStyle);
            add(sTheme);
            add(sDen);
            add(sRad);
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            long now = System.currentTimeMillis();
            double dt = last == 0 ? 0 : Math.min(0.1, (now - last) / 1000.0);
            last = now;
            float rg = mc.world.getRainGradient(1f);
            boolean anyLive = false;
            for (int i = 0; i < CAP; i++) if (rt[i] != 0) { anyLive = true; break; }
            if (rg < 0.1f && !anyLive) return;
            var rnd = java.util.concurrent.ThreadLocalRandom.current();
            if (rg > 0.1f && mc.world.getDimension().hasSkyLight()) {
                acc += dt * sDen.value * 7.0 * rg;
                while (acc >= 1) {
                    acc -= 1;
                    double ang = rnd.nextDouble() * Math.PI * 2, r = 1.0 + Math.sqrt(rnd.nextDouble()) * (sRad.value - 1);
                    double x = p.getX() + Math.cos(ang) * r, z = p.getZ() + Math.sin(ang) * r;
                    int top = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                    if (top < p.getY() - 4 || top > p.getY() + 3) continue;
                    int k = head;
                    head = (head + 1) % CAP;
                    rx[k] = x; ry[k] = top + 0.02; rz[k] = z; rt[k] = now;
                }
            }
            int rgb = sTheme.on() ? 0xBFE6FF : (Mods.colorOf(sCol.value, 0xFF55FFFF) & 0xFFFFFF);
            Wire w = null;
            int st = sStyle.value;
            for (int k = 0; k < CAP; k++) {
                if (rt[k] == 0) continue;
                float t = (now - rt[k]) / 700f;
                if (t >= 1f) { rt[k] = 0; continue; }
                if (w == null) w = Wire.of(mc, sw, sh, Wire.partial());
                int a = (int) (170 * (1 - t) * (1 - t));
                if (a < 8) continue;
                double r = 0.08 + 0.38 * t;
                if (st == 2) {
                    double[] pr = w.proj(rx[k], ry[k] + 0.15 * Math.sin(t * Math.PI), rz[k]);
                    if (pr != null) {
                        int rr = (int) Math.max(1, Math.min(4, w.ppb(pr[2]) * 0.025));
                        c.fill((int) pr[0] - rr, (int) pr[1] - rr, (int) pr[0] + rr, (int) pr[1] + rr, (a << 24) | rgb);
                    }
                }
                ringGround(w, c, rx[k], ry[k], rz[k], r, a, rgb);
                if (st == 1 && t > 0.2f) ringGround(w, c, rx[k], ry[k], rz[k], r * 0.55, a * 2 / 3, rgb);
            }
        }

        private static void ringGround(Wire w, DrawContext c, double x, double y, double z, double r, int a, int rgb) {
            double px = x + r, pz = z;
            for (int s = 1; s <= 10; s++) {
                double ang = s * Math.PI * 2 / 10;
                double nx = x + Math.cos(ang) * r, nz = z + Math.sin(ang) * r;
                w.seg(c, px, y, pz, nx, y, nz, (a << 24) | rgb, 1);
                px = nx;
                pz = nz;
            }
        }
    }
}
