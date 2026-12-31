package com.example.hudmod;

import net.minecraft.client.gui.DrawContext;

/** 2B şekil yardımcıları (disk, parıltı, yıldız, elmas, kalp, halka, çizgi). Sadece görsel, ucuz dolgu şeritleri kullanır. */
final class Fx {
    private Fx() {}

    static int col(int rgb, int a) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }

    /** Deterministik 0..1 sayı. */
    static float rnd(long seed, int i) {
        long x = seed * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L + 0x632BE59BD9B4E019L;
        x ^= x >>> 30; x *= 0xBF58476D1CE4E5B9L;
        x ^= x >>> 27; x *= 0x94D049BB133111EBL;
        x ^= x >>> 31;
        return (x >>> 40) / (float) (1 << 24);
    }

    static int hue(float h, float s, float v) {
        return net.minecraft.util.math.MathHelper.hsvToRgb(h - (float) Math.floor(h), s, v) & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    static void disc(DrawContext c, int cx, int cy, int r, int col) { oval(c, cx, cy, r, r, col); }

    static void oval(DrawContext c, int cx, int cy, int rx, int ry, int col) {
        if (rx <= 1 || ry <= 1) { c.fill(cx - Math.max(1, rx), cy - Math.max(1, ry), cx + Math.max(1, rx), cy + Math.max(1, ry), col); return; }
        int st = Math.max(1, rx / 6);
        for (int dx = -rx; dx < rx; dx += st) {
            double u = (dx + st / 2.0) / rx;
            double h = ry * Math.sqrt(Math.max(0, 1 - u * u));
            c.fill(cx + dx, (int) Math.round(cy - h), cx + Math.min(rx, dx + st), (int) Math.round(cy + h), col);
        }
    }

    /** Yumuşak parıltı: üç katman. */
    static void glow(DrawContext c, int cx, int cy, int r, int rgb, int a) {
        disc(c, cx, cy, Math.max(2, (int) (r * 2.1f)), col(rgb, a / 7));
        disc(c, cx, cy, Math.max(2, (int) (r * 1.5f)), col(rgb, a / 5));
        disc(c, cx, cy, Math.max(1, (int) (r * 1.0f)), col(rgb, a / 3));
    }

    /** Dört köşeli içbükey yıldız (parıltı işareti). */
    static void sparkle(DrawContext c, int cx, int cy, int r, int col) {
        if (r <= 1) { c.fill(cx - 1, cy - 1, cx + 1, cy + 1, col); return; }
        int st = Math.max(1, r / 8);
        for (int dx = -r; dx < r; dx += st) {
            double u = Math.abs(dx + st / 2.0) / r;
            double h = r * (1 - u) * (1 - u);
            if (h < 0.5) continue;
            c.fill(cx + dx, (int) Math.round(cy - h), cx + Math.min(r, dx + st), (int) Math.round(cy + h), col);
        }
    }

    /** Dikey elmas; highlight verilirse sol-üst yüzey parlatılır. */
    static void diamond(DrawContext c, int cx, int cy, int rx, int ry, int col, int light) {
        int st = Math.max(1, rx / 6);
        for (int dx = -rx; dx < rx; dx += st) {
            double u = Math.abs(dx + st / 2.0) / rx;
            double h = ry * (1 - u);
            int x1 = cx + Math.min(rx, dx + st);
            c.fill(cx + dx, (int) Math.round(cy - h), x1, (int) Math.round(cy + h), col);
            if ((light >>> 24) != 0 && dx < 0) c.fill(cx + dx, (int) Math.round(cy - h), x1, (int) Math.round(cy - h + Math.max(1, h * 0.5)), light);
        }
    }

    /** Kalp (çakışmasız şeritler). */
    static void heart(DrawContext c, int cx, int cy, int r, int col) {
        if (r <= 2) { c.fill(cx - 1, cy - 1, cx + 1, cy + 1, col); return; }
        int st = Math.max(1, r / 7);
        for (int dx = -r; dx < r; dx += st) {
            double u = Math.abs((dx + st / 2.0) / r);
            double dd = u - 0.48;
            double top = -0.2 - Math.sqrt(Math.max(0, 0.2704 - dd * dd));
            double bot = 1.0 - 0.9 * u;
            if (bot <= top) continue;
            c.fill(cx + dx, (int) Math.round(cy + top * r), cx + Math.min(r, dx + st), (int) Math.round(cy + bot * r), col);
        }
    }

    /** Dönen çizgi (dikdörtgen). */
    static void line(DrawContext c, double x0, double y0, double x1, double y1, int col, int th) {
        double dx = x1 - x0, dy = y1 - y0;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 0.5 || len > 6000) return;
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate((float) x0, (float) y0);
        m.rotate((float) Math.atan2(dy, dx));
        int h = Math.max(1, th);
        c.fill(0, -h / 2, (int) Math.ceil(len), -h / 2 + h, col);
        m.popMatrix();
    }

    /** Ekran düzleminde halka (çokgen). */
    static void ring(DrawContext c, double cx, double cy, double r, int n, int col, int th) {
        if (r < 1) return;
        double px = cx + r, py = cy;
        for (int i = 1; i <= n; i++) {
            double a = i * Math.PI * 2 / n;
            double nx = cx + Math.cos(a) * r, ny = cy + Math.sin(a) * r;
            line(c, px, py, nx, ny, col, th);
            px = nx;
            py = ny;
        }
    }
}
