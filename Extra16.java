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
        private static final int CAP = 3, MAXN = 21; // en fazla 21x21 hücre (yarıçap 5, boyut %50)
        private final Setting sTheme, sCol, sStyle, sRad, sDur, sJump, sLand, sTile;
        private final double[] ox = new double[CAP], oz = new double[CAP], gs = new double[CAP];
        private final int[] half = new int[CAP];
        private final long[] t0 = new long[CAP];
        private final float[][] ty = new float[CAP][(MAXN * 2 + 1) * (MAXN * 2 + 1)];
        private final boolean[] big = new boolean[CAP];
        private int head;
        private boolean wasGround = true;
        private int air;

        TileMod(boolean en) {
            super("jumptiles", "Zıplama Karoları", Cat.VIS, Items.LIGHT_GRAY_CONCRETE, false, en);
            interval = 1;
            sStyle = Setting.choice("style", "Stil", 0, "Çerçeve", "Dolgulu çizgi", "Çift çerçeve", "Köşeler");
            sTile = Setting.num("tile", "Karo boyutu", 50, 300, 25, 100, "%");
            sTheme = Setting.bool("theme", "Tema rengini kullan", true);
            sCol = Setting.color("col", "Renk (tema kapalıysa)", 5);
            sRad = Setting.num("rad", "Yarıçap", 2, 5, 1, 4, " blok");
            sDur = Setting.num("dur", "Süre", 400, 1600, 100, 800, " ms");
            sJump = Setting.bool("jump", "Zıplayınca", true);
            sLand = Setting.bool("land", "Yere inince", true);
            add(sStyle);
            add(sTile);
            add(sTheme);
            add(sCol);
            add(sRad);
            add(sDur);
            add(sJump);
            add(sLand);
        }

        private int dim(int k) { return half[k] * 2 + 1; }

        private void spawn(MinecraftClient mc, boolean land) {
            var p = mc.player;
            int k = head;
            head = (head + 1) % CAP;
            double g = sTile.value / 100.0;
            gs[k] = g;
            half[k] = (int) Math.min(MAXN, Math.ceil(sRad.value / g));
            ox[k] = Math.floor(p.getX() / g) * g;
            oz[k] = Math.floor(p.getZ() / g) * g;
            int by = (int) Math.floor(p.getY());
            big[k] = land;
            int n = dim(k);
            for (int i = -half[k]; i <= half[k]; i++) {
                for (int j = -half[k]; j <= half[k]; j++) {
                    float y = Float.NaN;
                    int bxx = (int) Math.floor(ox[k] + (i + 0.5) * g), bzz = (int) Math.floor(oz[k] + (j + 0.5) * g);
                    for (int yy = by + 1; yy >= by - 3; yy--) {
                        var bp = new BlockPos(bxx, yy, bzz);
                        if (mc.world.getBlockState(bp).isSolidBlock(mc.world, bp)) {
                            var up = new BlockPos(bxx, yy + 1, bzz);
                            if (!mc.world.getBlockState(up).isSolidBlock(mc.world, up)) y = yy + 1.02f;
                            break;
                        }
                    }
                    ty[k][(i + half[k]) * n + (j + half[k])] = y;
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
                double g = gs[k];
                double maxR = sRad.value * (big[k] ? 1.0 : 0.8) + 0.5;
                double front = maxR * (1 - (1 - t) * (1 - t));
                int n = dim(k);
                double pad = Math.min(0.08, g * 0.07);
                for (int i = -half[k]; i <= half[k]; i++) {
                    for (int j = -half[k]; j <= half[k]; j++) {
                        float y = ty[k][(i + half[k]) * n + (j + half[k])];
                        if (Float.isNaN(y)) continue;
                        double d = Math.sqrt(i * i + j * j) * g;
                        if (d > sRad.value + 0.6) continue;
                        double band = 1.0 - Math.abs(d - front) / 1.4;
                        if (band <= 0) continue;
                        int a = (int) (210 * band * (1 - t));
                        if (a < 10) continue;
                        double x0 = ox[k] + i * g + pad, x1 = ox[k] + (i + 1) * g - pad;
                        double z0 = oz[k] + j * g + pad, z1 = oz[k] + (j + 1) * g - pad;
                        int col = (a << 24) | base;
                        if (st == 3) {
                            double L = (x1 - x0) * 0.3;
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
                            double q = (x1 - x0) * 0.22;
                            int c2 = (a / 2 << 24) | Fx.mix(base, 0xFFFFFF, 0.4f);
                            w.seg(c, x0 + q, y, z0 + q, x1 - q, y, z0 + q, c2, 1);
                            w.seg(c, x1 - q, y, z0 + q, x1 - q, y, z1 - q, c2, 1);
                            w.seg(c, x1 - q, y, z1 - q, x0 + q, y, z1 - q, c2, 1);
                            w.seg(c, x0 + q, y, z1 - q, x0 + q, y, z0 + q, c2, 1);
                        } else if (st == 1) {
                            int c2 = (a / 3 << 24) | base;
                            for (int q = 1; q <= 3; q++) {
                                double zz = z0 + (z1 - z0) * q / 4.0;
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
        private final Setting sTheme, sCol, sDen, sRad, sStyle, sPud;
        private static final int PC = 10;
        private final double[] pdx = new double[PC], pdy = new double[PC], pdz = new double[PC], pdr = new double[PC];
        private final long[] pdt = new long[PC], pds = new long[PC];
        private int pdHead;
        private float wet;
        private final double[] rx = new double[CAP], ry = new double[CAP], rz = new double[CAP];
        private final long[] rt = new long[CAP];
        private int head;
        private long last;
        private double acc;

        RainMod(boolean en) {
            super("rainripples", "Yağmur Sıçramaları", Cat.VIS, Items.WATER_BUCKET, false, en);
            sStyle = Setting.choice("style", "Stil", 0, "Halka", "Çift halka", "Damla");
            sTheme = Setting.bool("theme", "Yağmur mavisi (kapalıysa tema rengi)", true);
            sCol = Setting.color("col", "Renk", 5);
            sDen = Setting.num("den", "Yoğunluk", 1, 5, 1, 3, "");
            sRad = Setting.num("rad", "Alan", 3, 8, 1, 6, " blok");
            sPud = Setting.bool("pud", "Islak zemin (su birikintileri)", true);
            add(sStyle);
            add(sPud);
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
            wet = rg > 0.1f ? Math.min(1f, wet + (float) dt / 7f) : Math.max(0f, wet - (float) dt / 12f);
            if (rg < 0.1f && !anyLive && wet < 0.02f) return;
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
            if (sPud.on()) puddles(c, mc, p, now, rg, sw, sh);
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

        private void puddles(DrawContext c, MinecraftClient mc, net.minecraft.entity.player.PlayerEntity p, long now, float rg, int sw, int sh) {
            var rnd = java.util.concurrent.ThreadLocalRandom.current();
            if (wet < 0.02f) { for (int i = 0; i < PC; i++) pdt[i] = 0; return; }
            if (rg > 0.1f && rnd.nextInt(25) == 0 && mc.world.getDimension().hasSkyLight()) {
                double ang = rnd.nextDouble() * Math.PI * 2, r = 1.5 + rnd.nextDouble() * 6;
                double x = p.getX() + Math.cos(ang) * r, z = p.getZ() + Math.sin(ang) * r;
                int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
                int top = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, ix, iz);
                boolean flat = Math.abs(top - p.getY()) <= 2.5
                        && mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, ix + 1, iz) == top
                        && mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, ix - 1, iz) == top
                        && mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, ix, iz + 1) == top
                        && mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, ix, iz - 1) == top;
                if (flat) {
                    int k = pdHead;
                    pdHead = (pdHead + 1) % PC;
                    pdx[k] = x; pdy[k] = top + 0.015; pdz[k] = z;
                    pdr[k] = 0.55 + rnd.nextDouble() * 0.8;
                    pdt[k] = now;
                    pds[k] = rnd.nextLong();
                }
            }
            Wire w = null;
            int rgb = 0x9DB4CC;
            var sk = Extra15.sky;
            if (sk != null && sk.active && Extra15.on(mc.world)) rgb = Fx.mix(sk.cur()[1], 0xFFFFFF, 0.3f);
            int N = 9;
            for (int k = 0; k < PC; k++) {
                if (pdt[k] == 0) continue;
                double grow = Math.min(1.0, (now - pdt[k]) / 5000.0) * wet;
                if (grow < 0.05) continue;
                if (w == null) w = Wire.of(mc, sw, sh, Wire.partial());
                double[] pc = w.proj(pdx[k], pdy[k], pdz[k]);
                if (pc == null || pc[2] > 24) continue;
                double[] px = new double[N], pz = new double[N];
                for (int i = 0; i < N; i++) {
                    double a = i * Math.PI * 2 / N;
                    double rr = pdr[k] * grow * (0.7 + 0.3 * Fx.rnd(pds[k], i));
                    px[i] = pdx[k] + Math.cos(a) * rr;
                    pz[i] = pdz[k] + Math.sin(a) * rr;
                }
                int th = (int) Math.max(1, Math.ceil(w.ppb(pc[2]) * 0.16)) + 1;
                int al = (int) (95 * grow);
                double zmin = 1e9, zmax = -1e9;
                for (int i = 0; i < N; i++) { zmin = Math.min(zmin, pz[i]); zmax = Math.max(zmax, pz[i]); }
                for (double zz = zmin + 0.05; zz < zmax; zz += 0.16) {
                    double xa = 1e9, xb = -1e9;
                    for (int i = 0; i < N; i++) {
                        int j = (i + 1) % N;
                        if ((pz[i] - zz) * (pz[j] - zz) > 0 || pz[i] == pz[j]) continue;
                        double x = px[i] + (px[j] - px[i]) * (zz - pz[i]) / (pz[j] - pz[i]);
                        xa = Math.min(xa, x);
                        xb = Math.max(xb, x);
                    }
                    if (xb > xa) w.seg(c, xa, pdy[k], zz, xb, pdy[k], zz, (al << 24) | rgb, th);
                }
                for (int i = 0; i < N; i++) {
                    int j = (i + 1) % N;
                    w.seg(c, px[i], pdy[k], pz[i], px[j], pdy[k], pz[j], ((int) (al * 1.3) << 24) | Fx.mix(rgb, 0xFFFFFF, 0.4f), 1);
                }
                double gx = pdx[k] - pdr[k] * grow * 0.25, gz = pdz[k] - pdr[k] * grow * 0.15;
                w.seg(c, gx, pdy[k], gz, gx + pdr[k] * grow * 0.4, pdy[k], gz, ((int) (al * 1.6) << 24) | 0xFFFFFF, 2);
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
