package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Gökyüzü efektleri: parlak ay, kayan yıldızlar, gezegenler, aurora ve nebula.
 * Ekranın üstüne çizilir; her öğenin önünde blok var mı diye ışın atılarak (önbellekli) gizlenir.
 */
final class Extra17 {
    private Extra17() {}

    private static final double R = 100.0;
    private static final int SLOTS = 64;
    private static final boolean[] open = new boolean[SLOTS];
    private static final long[] openT = new long[SLOTS];

    private static final int SC = 4;
    private static final double[] sAz = new double[SC], sEl = new double[SC], sVa = new double[SC], sVe = new double[SC];
    private static final long[] sT = new long[SC];
    private static long nextShoot;
    private static final java.util.Random rnd = new java.util.Random();

    private static Vec3d eye;

    /** Gökyüzü yönünü (azimut, yükseklik) birim vektöre çevirir. */
    private static double[] dir(double az, double el) {
        return new double[]{Math.cos(el) * Math.sin(az), Math.sin(el), Math.cos(el) * Math.cos(az)};
    }

    private static boolean sky(MinecraftClient mc, int slot, double[] d, long now) {
        if (now - openT[slot] > 300) {
            openT[slot] = now;
            try {
                var end = eye.add(d[0] * 72, d[1] * 72, d[2] * 72);
                var hit = mc.world.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, mc.player));
                open[slot] = hit.getType() == HitResult.Type.MISS;
            } catch (Throwable t) {
                open[slot] = true;
            }
        }
        return open[slot];
    }

    private static double[] pt(Wire w, double[] d) {
        return w.proj(w.eyeX() + d[0] * R, w.eyeY() + d[1] * R, w.eyeZ() + d[2] * R);
    }

    static void overlay(DrawContext c, MinecraftClient mc, int sw, int sh) {
        var s = Extra15.sky;
        if (s == null || !s.active || mc.player == null || mc.world == null || !Extra15.on(mc.world)) return;
        if (mc.world.isThundering()) return;
        long now = System.currentTimeMillis();
        long tod = mc.world.getTimeOfDay() % 24000L;
        double dd = ((tod / 24000.0) - 0.25 + 1.0) % 1.0;
        double e = 0.5 - Math.cos(dd * Math.PI) / 2.0;
        double a = dd + (e - dd) / 3.0;
        double phi = a * Math.PI * 2;
        double[] moon = {Math.sin(phi), -Math.cos(phi), 0};
        double nf = Math.max(0, Math.min(1, (moon[1] + 0.12) / 0.35));
        double vis = Math.max(nf, s.cur()[2] / 100.0) * (1.0 - mc.world.getRainGradient(1f) * 0.8);
        if (vis < 0.05) return;
        Wire w = Wire.of(mc, sw, sh, Wire.partial());
        eye = new Vec3d(w.eyeX(), w.eyeY(), w.eyeZ());
        int[] st = s.cur();
        double t = now / 1000.0;

        if (s.sNeb.on() && !s.sShader.on()) nebula(c, mc, w, st, vis, now);
        if (s.sAur.on() && !s.sShader.on()) aurora(c, mc, w, st, vis, now, t, sw);
        if (s.sPlan.on()) planets(c, mc, w, st, vis, now);
        if (s.sMoon.on() && moon[1] > 0.02) moon(c, mc, w, moon, now);
        if (s.sShoot.value > 0) shooting(c, mc, w, s.sShoot.value, vis, now);
    }

    private static void moon(DrawContext c, MinecraftClient mc, Wire w, double[] d, long now) {
        if (!sky(mc, 0, d, now)) return;
        double[] p = pt(w, d);
        if (p == null) return;
        double fade = Math.min(1.0, d[1] * 5);
        int r = (int) Math.max(6, Math.min(140, w.ppb(p[2]) * R * 0.085));
        int px = (int) p[0], py = (int) p[1];
        int al = (int) (255 * fade);
        Fx.disc(c, px, py, (int) (r * 3.4), Fx.col(0xBFD0FF, al / 22));
        Fx.disc(c, px, py, (int) (r * 2.4), Fx.col(0xD8E2FF, al / 14));
        Fx.disc(c, px, py, (int) (r * 1.7), Fx.col(0xF0F0FF, al / 9));
        Fx.disc(c, px, py, (int) (r * 1.15), Fx.col(0xFFF6DC, al * 3 / 5));
        Fx.disc(c, px, py, r, Fx.col(0xFFFBEA, al * 9 / 10));
        int cr = Math.max(1, r / 5);
        Fx.disc(c, px - r / 3, py - r / 4, cr, Fx.col(0xC8C0A8, al / 4));
        Fx.disc(c, px + r / 3, py + r / 5, Math.max(1, cr * 3 / 4), Fx.col(0xC8C0A8, al / 5));
        Fx.disc(c, px - r / 6, py + r / 2, Math.max(1, cr / 2), Fx.col(0xC8C0A8, al / 5));
    }

    private static void shooting(DrawContext c, MinecraftClient mc, Wire w, int lvl, double vis, long now) {
        if (vis > 0.3 && now >= nextShoot) {
            int gap = lvl == 1 ? 9000 + rnd.nextInt(8000) : lvl == 2 ? 4000 + rnd.nextInt(5000) : 1500 + rnd.nextInt(2500);
            nextShoot = now + gap;
            for (int k = 0; k < SC; k++) {
                if (sT[k] != 0) continue;
                sAz[k] = rnd.nextDouble() * Math.PI * 2;
                sEl[k] = 0.45 + rnd.nextDouble() * 0.8;
                double th = rnd.nextDouble() * Math.PI * 2, sp = 0.7 + rnd.nextDouble() * 0.6;
                sVa[k] = Math.cos(th) * sp;
                sVe[k] = Math.sin(th) * sp * 0.6 - 0.25;
                sT[k] = now;
                break;
            }
        }
        for (int k = 0; k < SC; k++) {
            if (sT[k] == 0) continue;
            double age = (now - sT[k]) / 1000.0;
            if (age > 1.1) { sT[k] = 0; continue; }
            double fade = age < 0.15 ? age / 0.15 : Math.max(0, (1.1 - age) / 0.95);
            double[] head = dir(sAz[k] + sVa[k] * age, sEl[k] + sVe[k] * age);
            if (head[1] < 0.05 || !sky(mc, 1 + k, head, now)) continue;
            double[] prev = null;
            for (int i = 0; i < 10; i++) {
                double ta = Math.max(0, age - i * 0.025);
                double[] d = dir(sAz[k] + sVa[k] * ta, sEl[k] + sVe[k] * ta);
                double[] p = pt(w, d);
                if (p != null && prev != null) {
                    int al = (int) (240 * fade * (1 - i / 10.0));
                    Fx.line(c, prev[0], prev[1], p[0], p[1], Fx.col(0xE8F0FF, al), i < 3 ? 2 : 1);
                }
                prev = p;
            }
            double[] hp = pt(w, head);
            if (hp != null) {
                int r = (int) Math.max(2, Math.min(10, w.ppb(hp[2]) * R * 0.006));
                Fx.glow(c, (int) hp[0], (int) hp[1], r, 0xCFE4FF, (int) (255 * fade));
                Fx.disc(c, (int) hp[0], (int) hp[1], Math.max(1, r / 2), Fx.col(0xFFFFFF, (int) (255 * fade)));
            }
        }
    }

    private static void planets(DrawContext c, MinecraftClient mc, Wire w, int[] st, double vis, long now) {
        double[][] cfg = {{0.9, 0.55, 0.09, 1}, {-1.7, 0.38, 0.04, 0}};
        int body = Fx.mix(st[1], 0xFFFFFF, 0.35f), dark = Fx.mix(st[0], 0x000000, 0.35f);
        for (int k = 0; k < cfg.length; k++) {
            double[] d = dir(cfg[k][0], cfg[k][1]);
            if (!sky(mc, 5 + k, d, now)) continue;
            double[] p = pt(w, d);
            if (p == null) continue;
            int al = (int) (235 * Math.min(1.0, vis * 1.3));
            int r = (int) Math.max(3, Math.min(120, w.ppb(p[2]) * R * cfg[k][2]));
            int px = (int) p[0], py = (int) p[1];
            boolean ring = cfg[k][3] > 0;
            if (ring) ring(c, px, py, r, al, body, true);
            Fx.disc(c, px, py, (int) (r * 1.5), Fx.col(body, al / 14));
            Fx.disc(c, px, py, r, Fx.col(Fx.mix(body, dark, 0.35f), al));
            Fx.disc(c, px - r / 5, py - r / 5, (int) (r * 0.78), Fx.col(body, al * 2 / 3));
            Fx.disc(c, px - r / 3, py - r / 3, Math.max(1, r / 3), Fx.col(0xFFFFFF, al / 4));
            Fx.disc(c, px + r * 2 / 5, py + r * 2 / 5, Math.max(1, r / 2), Fx.col(0x000018, al / 3));
            if (ring) ring(c, px, py, r, al, body, false);
        }
    }

    private static void ring(DrawContext c, int px, int py, int r, int al, int rgb, boolean back) {
        double rr = r * 1.9, tilt = -0.35;
        double ct = Math.cos(tilt), stt = Math.sin(tilt);
        double x0 = 0, y0 = 0;
        int n = 28;
        for (int i = 0; i <= n; i++) {
            double th = (back ? 0 : Math.PI) + i * Math.PI / n;
            double ux = Math.cos(th) * rr, uy = Math.sin(th) * rr * 0.28;
            double x = px + ux * ct - uy * stt, y = py + ux * stt + uy * ct;
            if (i > 0) {
                Fx.line(c, x0, y0, x, y, Fx.col(rgb, al * 2 / 3), Math.max(1, r / 6));
                Fx.line(c, x0, y0 + Math.max(1, r / 6), x, y + Math.max(1, r / 6), Fx.col(0xFFFFFF, al / 5), 1);
            }
            x0 = x;
            y0 = y;
        }
    }

    private static void aurora(DrawContext c, MinecraftClient mc, Wire w, int[] st, double vis, long now, double t, int sw) {
        int n = 28;
        double a0 = 2.2, span = 2.0;
        int lo = Fx.mix(0x3CFFA0, st[3], 0.25f), hi = Fx.mix(0xB450FF, st[1], 0.25f);
        double[] pb0 = null, pt0 = null;
        for (int i = 0; i <= n; i++) {
            double az = a0 + span * i / n;
            double base = 0.2 + 0.07 * Math.sin(az * 3 + t * 0.5);
            double top = base + 0.5 + 0.18 * Math.sin(az * 5 - t * 0.8);
            double[] db = dir(az, base), dt = dir(az, top);
            double[] pb = pt(w, db), ptp = pt(w, dt);
            if (i > 0 && pb != null && ptp != null && pb0 != null && pt0 != null) {
                double[] mid = dir(az, base + 0.2);
                if (sky(mc, 8 + i, mid, now)) {
                    int x = (int) Math.min(pb0[0], pb[0]);
                    int wd = (int) Math.ceil(Math.abs(pb[0] - pb0[0])) + 1;
                    int yt = (int) Math.min(pt0[1], ptp[1]), yb = (int) Math.max(pb0[1], pb[1]);
                    if (wd < sw && yb > yt && x + wd > 0 && x < sw) {
                        double wave = 0.55 + 0.45 * Math.sin(az * 7 + t * 1.1);
                        int al = (int) (110 * vis * wave);
                        Gfx.vgrad(c, x, yt, wd, yb - yt, Fx.col(hi, 0), Fx.col(lo, al));
                    }
                }
            }
            pb0 = pb;
            pt0 = ptp;
        }
    }

    private static void nebula(DrawContext c, MinecraftClient mc, Wire w, int[] st, double vis, long now) {
        int[] cols = {st[1], Fx.mix(st[0], 0xFFFFFF, 0.3f), Fx.mix(st[1], 0xFF60D0, 0.4f), Fx.mix(st[0], 0x6080FF, 0.4f)};
        for (int i = 0; i < 10; i++) {
            double az = 0.3 + i * 0.62, el = 0.55 + 0.35 * Math.sin(i * 1.7);
            double[] d = dir(az, el);
            if (!sky(mc, 40 + i, d, now)) continue;
            double[] p = pt(w, d);
            if (p == null) continue;
            int r = (int) Math.max(8, Math.min(260, w.ppb(p[2]) * R * (0.13 + 0.09 * ((i * 7) % 5) / 4.0)));
            int al = (int) (26 * vis);
            Fx.disc(c, (int) p[0], (int) p[1], r, Fx.col(cols[i % 4], al));
            Fx.disc(c, (int) p[0], (int) p[1], (int) (r * 0.6), Fx.col(cols[(i + 1) % 4], al));
        }
    }
}
