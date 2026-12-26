package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.lang.reflect.RecordComponent;

/** Zıplama Halkaları (sadece görsel) ve profil kartı için oyuncu kafası. Paket/hitbox/reach ile ilgisi yoktur. */
final class Extra12 {
    private Extra12() {}

    static JumpMod jump;

    static TrailMod trail;
    static HitFxMod hitfx;
    static FilterMod filter;

    static void init() {
        jump = new JumpMod(false);
        jump.desc = "Zıpladığında veya yere indiğinde ayaklarının altında yayılan, renkli ve solan halka. Sadece görseldir.";
        Mods.add(jump.at(0, 0, 0, 0), false);

        trail = new TrailMod(false);
        trail.desc = "Yürürken ve koşarken arkanda kısa süreli, solan renkli bir iz bırakır. Sadece görseldir.";
        Mods.add(trail.at(0, 0, 0, 0), false);

        hitfx = new HitFxMod(false);
        hitfx.desc = "Vurduğunda crosshair çevresinde temalı kıvılcımlar çıkar; kritik vuruşta altın renkli ve daha büyük.";
        Mods.add(hitfx.at(0, 0, 0, 0), false);

        filter = new FilterMod(false);
        filter.desc = "Ekrana hafif renk tonu ve vinyet ekler (sıcak, soğuk, gün batımı...). Sadece görüntüyü boyar.";
        Mods.add(filter.at(0, 0, 0, 0), false);

        TextMod am = new TextMod("ambiance", "Ambiyans", Mod.Cat.UTIL, Items.SUNFLOWER, false, 20, (mc, t) -> t.set(ambiance(mc)));
        am.desc = "Oyun içi gün sayısı, saat, gündüz/gece evresi ve hava durumunu gösterir.";
        Mods.add(am.at(1, 0, 0, 44), false);
    }

    private static String ambiance(MinecraftClient mc) {
        if (mc.world == null) return "Ambiyans: -";
        long ticks = mc.world.getTimeOfDay();
        long day = ticks / 24000L + 1;
        long t = ticks % 24000L;
        int hour = (int) ((t / 1000L + 6L) % 24L), min = (int) ((t % 1000L) * 60L / 1000L);
        String phase = t < 12000 ? "Gündüz" : t < 13800 ? "Gün batımı" : t < 22200 ? "Gece" : "Gün doğumu";
        String w = mc.world.isThundering() ? "Fırtına" : mc.world.isRaining() ? "Yağmur" : "Açık";
        return String.format("Gün %d  %02d:%02d  %s · %s", day, hour, min, phase, w);
    }

    static void onAttack(net.minecraft.entity.Entity e) {
        if (hitfx != null && hitfx.active) hitfx.spawn(MinecraftClient.getInstance());
    }

    static void overlay(DrawContext c, MinecraftClient mc, int sw, int sh) {
        if (filter != null && filter.active) filter.render(c, mc, sw, sh);
        if (jump != null && jump.active) jump.render(c, mc, sw, sh);
        if (trail != null && trail.active) trail.render(c, mc, sw, sh);
        if (hitfx != null && hitfx.active) hitfx.render(c, mc, sw, sh);
    }

    // ================= oyuncu kafası (profil kartı) =================
    static Identifier headId;
    private static int tries;

    /** Skin sorgusunda (her karede çağrılabilir, ucuz) yerel oyuncunun doku kimliğini bir kez yakalar. */
    static void capture(Object self, Object skinObj) {
        if (headId != null || skinObj == null || tries > 40) return;
        if (self != MinecraftClient.getInstance().player) return;
        tries++;
        try {
            headId = findId(skinObj, 0);
        } catch (Throwable ignored) {
            headId = null;
        }
    }

    private static Identifier findId(Object o, int depth) throws Exception {
        if (o == null || depth > 2) return null;
        if (o instanceof Identifier id) return id;
        Class<?> k = o.getClass();
        if (!k.isRecord()) return null;
        Identifier best = null;
        for (RecordComponent rc : k.getRecordComponents()) {
            var acc = rc.getAccessor();
            acc.setAccessible(true);
            Object v = acc.invoke(o);
            Identifier r = findId(v, depth + 1);
            if (r != null) {
                // gövde bileşeni içinde hem kimlik hem doku yolu olabilir: ".png" olanı tercih et
                if (best == null || r.getPath().endsWith(".png")) best = r;
                if (depth == 0) return best;
            }
            if (depth == 0) break;
        }
        return best;
    }

    /** size px karelik kafa (katman dahil). Doku yoksa baş harfli renkli kare. */
    static void head(DrawContext c, int x, int y, int size, String name) {
        if (headId != null) {
            var m = c.getMatrices();
            float s = size / 8f;
            m.pushMatrix();
            m.translate(x, y);
            m.scale(s, s);
            c.drawTexture(RenderPipelines.GUI_TEXTURED, headId, 0, 0, 8f, 8f, 8, 8, 64, 64);
            c.drawTexture(RenderPipelines.GUI_TEXTURED, headId, 0, 0, 40f, 8f, 8, 8, 64, 64);
            m.popMatrix();
        } else {
            c.fill(x, y, x + size, y + size, 0xFF000000 | (Mods.accent() & 0xFFFFFF));
            String ch = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            var tr = MinecraftClient.getInstance().textRenderer;
            Ui.center(c, tr, ch, x + size / 2, y + (size - 8) / 2, 0xFFFFFFFF, false);
        }
    }

    // ================= Zıplama Halkaları =================
    static final class JumpMod extends Mod {
        private static final int CAP = 6, SEG = 20;
        private final Setting sCol, sTheme, sSize, sDur, sTh, sJump, sLand, sStyle;
        private final double[] rx = new double[CAP], ry = new double[CAP], rz = new double[CAP];
        private final long[] rt = new long[CAP];
        private final boolean[] rl = new boolean[CAP];
        private int head, count;
        private boolean wasGround = true;
        private int airTicks;

        JumpMod(boolean en) {
            super("jumpcircles", "Zıplama Halkaları", Cat.UTIL, Items.SLIME_BALL, false, en);
            interval = 1;
            sTheme = Setting.bool("theme", "Tema rengini kullan", true);
            sCol = Setting.color("col", "Renk (tema kapalıysa)", 5);
            sSize = Setting.num("size", "Boyut", 1, 4, 1, 2, " blok");
            sDur = Setting.num("dur", "Süre", 300, 1500, 100, 700, " ms");
            sTh = Setting.num("th", "Kalınlık", 1, 3, 1, 2, " px");
            sStyle = Setting.choice("style", "Stil", 0, "Tek halka", "Çift halka", "Dalga", "Gökkuşağı");
            sJump = Setting.bool("jump", "Zıplayınca", true);
            sLand = Setting.bool("land", "Yere inince", true);
            add(sStyle);
            add(sTheme);
            add(sCol);
            add(sSize);
            add(sDur);
            add(sTh);
            add(sJump);
            add(sLand);
        }

        private void spawn(MinecraftClient mc, boolean land) {
            var p = mc.player;
            int i = head;
            head = (head + 1) % CAP;
            count = Math.min(CAP, count + 1);
            rx[i] = p.getX();
            ry[i] = p.getY() + 0.03;
            rz[i] = p.getZ();
            rt[i] = System.currentTimeMillis();
            rl[i] = land;
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) { airTicks = 0; wasGround = true; return; }
            boolean g = p.isOnGround();
            if (wasGround && !g && p.getVelocity().y > 0.1 && sJump.on()) spawn(mc, false);
            if (!g) airTicks++;
            if (!wasGround && g) {
                if (airTicks >= 4 && sLand.on()) spawn(mc, true);
                airTicks = 0;
            }
            wasGround = g;
        }

        private void ring(Wire w, DrawContext c, int k, double r, int col) {
            double px = rx[k] + r, pz = rz[k];
            for (int s = 1; s <= SEG; s++) {
                double ang = s * (Math.PI * 2 / SEG);
                double nx = rx[k] + Math.cos(ang) * r, nz = rz[k] + Math.sin(ang) * r;
                w.seg(c, px, ry[k], pz, nx, ry[k], nz, col, sTh.value);
                px = nx;
                pz = nz;
            }
        }

        private void ringRainbow(Wire w, DrawContext c, int k, double r, int a, long now) {
            double px = rx[k] + r, pz = rz[k];
            for (int s = 1; s <= SEG; s++) {
                double ang = s * (Math.PI * 2 / SEG);
                double nx = rx[k] + Math.cos(ang) * r, nz = rz[k] + Math.sin(ang) * r;
                float hue = (float) ((s / (double) SEG + (now % 2000L) / 2000.0) % 1.0);
                int col = (a << 24) | (net.minecraft.util.math.MathHelper.hsvToRgb(hue, 0.7f, 1f) & 0xFFFFFF);
                w.seg(c, px, ry[k], pz, nx, ry[k], nz, col, sTh.value);
                px = nx;
                pz = nz;
            }
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (count == 0 || mc.player == null || mc.world == null) return;
            if (!mc.options.getPerspective().isFirstPerson()) return;
            long now = System.currentTimeMillis();
            long dur = Math.max(100, sDur.value);
            int base = sTheme.on() ? (Mods.accent() & 0xFFFFFF) : (Mods.colorOf(sCol.value, 0xFF55FFFF) & 0xFFFFFF);
            Wire w = null;
            for (int k = 0; k < CAP; k++) {
                if (rt[k] == 0) continue;
                float t = (now - rt[k]) / (float) dur;
                if (t >= 1f) { rt[k] = 0; continue; }
                if (w == null) w = Wire.of(mc, sw, sh, Wire.partial());
                float e = 1f - (1f - t) * (1f - t) * (1f - t);
                double r = (rl[k] ? 0.4 : 0.25) + sSize.value * e * (rl[k] ? 1.0 : 0.85);
                int a = (int) (230 * (1f - t) * (1f - t));
                if (a < 6) continue;
                int col = (a << 24) | base;
                int st = sStyle.value;
                if (st == 1) { ring(w, c, k, r, col); ring(w, c, k, r * 0.6, (a * 3 / 4 << 24) | base); }
                else if (st == 2) {
                    for (int q = 0; q < 3; q++) {
                        double rr = r * (1.0 - q * 0.25);
                        int qa = a * (3 - q) / 3;
                        if (rr > 0.15) ring(w, c, k, rr, (qa << 24) | base);
                    }
                } else if (st == 3) ringRainbow(w, c, k, r, a, now);
                else ring(w, c, k, r, col);
            }
        }
    }

    // ================= Yürüme İzi =================
    static final class TrailMod extends Mod {
        private static final int CAP = 28;
        private final Setting sTheme, sCol, sDur, sLen, sTh;
        private final double[] tx = new double[CAP], ty = new double[CAP], tz = new double[CAP];
        private final long[] tt = new long[CAP];
        private int head, count;

        TrailMod(boolean en) {
            super("trail", "Yürüme İzi", Cat.UTIL, Items.LEATHER_BOOTS, false, en);
            interval = 1;
            sTheme = Setting.bool("theme", "Tema rengini kullan", true);
            sCol = Setting.color("col", "Renk (tema kapalıysa)", 5);
            sDur = Setting.num("dur", "Süre", 300, 2000, 100, 900, " ms");
            sLen = Setting.num("len", "Uzunluk", 8, CAP, 2, 20, "");
            sTh = Setting.num("th", "Kalınlık", 1, 3, 1, 2, " px");
            add(sTheme);
            add(sCol);
            add(sDur);
            add(sLen);
            add(sTh);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) { count = 0; return; }
            var v = p.getVelocity();
            if (v.x * v.x + v.z * v.z < 0.0009) return;
            int i = head;
            head = (head + 1) % CAP;
            count = Math.min(CAP, count + 1);
            tx[i] = p.getX();
            ty[i] = p.getY() + 0.06;
            tz[i] = p.getZ();
            tt[i] = System.currentTimeMillis();
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (count < 2 || mc.player == null || mc.world == null) return;
            if (!mc.options.getPerspective().isFirstPerson()) return;
            long now = System.currentTimeMillis();
            long dur = Math.max(100, sDur.value);
            int base = sTheme.on() ? (Mods.accent() & 0xFFFFFF) : (Mods.colorOf(sCol.value, 0xFF55FFFF) & 0xFFFFFF);
            Wire w = Wire.of(mc, sw, sh, Wire.partial());
            int n = Math.min(count, sLen.value);
            for (int j = 1; j < n; j++) {
                int a = ((head - j) % CAP + CAP) % CAP, b = ((head - j - 1) % CAP + CAP) % CAP;
                if (tt[a] == 0 || tt[b] == 0) continue;
                float t = (now - tt[b]) / (float) dur;
                if (t >= 1f) break;
                if (tt[a] - tt[b] > 250) continue;
                double dx = tx[a] - tx[b], dz = tz[a] - tz[b];
                if (dx * dx + dz * dz > 9.0) continue;
                int al = (int) (220 * (1f - t) * (1f - t));
                if (al < 6) continue;
                w.seg(c, tx[a], ty[a], tz[a], tx[b], ty[b], tz[b], (al << 24) | base, sTh.value);
            }
        }
    }

    // ================= Vuruş Efekti =================
    static final class HitFxMod extends Mod {
        private static final int CAP = 48;
        private final Setting sCol, sAmt;
        private final float[] px = new float[CAP], py = new float[CAP], vx = new float[CAP], vy = new float[CAP];
        private final long[] t0 = new long[CAP];
        private final int[] col = new int[CAP], size = new int[CAP];
        private int head;
        private final java.util.Random rnd = new java.util.Random();
        private long last;

        HitFxMod(boolean en) {
            super("hitfx", "Vuruş Efekti", Cat.PVP, Items.BLAZE_POWDER, false, en);
            sCol = Setting.choice("col", "Renk", 0, "Tema", "Beyaz", "Kırmızı", "Altın");
            sAmt = Setting.num("amt", "Parçacık sayısı", 4, 16, 2, 10, "");
            add(sCol);
            add(sAmt);
        }

        void spawn(MinecraftClient mc) {
            var p = mc.player;
            if (p == null) return;
            boolean crit = !p.isOnGround() && p.getVelocity().y < 0 && !p.isClimbing() && !p.isTouchingWater();
            int n = crit ? sAmt.value + 6 : sAmt.value;
            int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
            int base = crit ? 0xFFD84A : switch (sCol.value) {
                case 1 -> 0xFFFFFF;
                case 2 -> 0xFF4444;
                case 3 -> 0xFFD84A;
                default -> Mods.accent() & 0xFFFFFF;
            };
            long now = System.currentTimeMillis();
            for (int i = 0; i < n; i++) {
                int k = head;
                head = (head + 1) % CAP;
                double ang = rnd.nextDouble() * Math.PI * 2, sp = 25 + rnd.nextDouble() * (crit ? 90 : 60);
                px[k] = sw / 2f;
                py[k] = sh / 2f;
                vx[k] = (float) (Math.cos(ang) * sp);
                vy[k] = (float) (Math.sin(ang) * sp);
                t0[k] = now;
                col[k] = base;
                size[k] = crit ? 3 : 2;
            }
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            long now = System.currentTimeMillis();
            float dt = last == 0 ? 0f : Math.min(0.1f, (now - last) / 1000f);
            last = now;
            for (int k = 0; k < CAP; k++) {
                if (t0[k] == 0) continue;
                float t = (now - t0[k]) / 450f;
                if (t >= 1f) { t0[k] = 0; continue; }
                px[k] += vx[k] * dt;
                py[k] += vy[k] * dt;
                vx[k] *= 0.96f;
                vy[k] *= 0.96f;
                int a = (int) (255 * (1f - t) * (1f - t));
                if (a < 8) continue;
                int x = (int) px[k], y = (int) py[k], s = size[k];
                c.fill(x, y, x + s, y + s, (a << 24) | col[k]);
            }
        }
    }

    // ================= Ekran Filtresi =================
    static final class FilterMod extends Mod {
        private static final int[] TONES = {0xFF9A40, 0x4C8DFF, 0xFF6A3D, 0x101840, 0x3DDC84};
        private final Setting sTone, sStr, sVig;

        FilterMod(boolean en) {
            super("screenfilter", "Ekran Filtresi", Cat.UTIL, Items.SPYGLASS, false, en);
            sTone = Setting.choice("tone", "Ton", 0, "Sıcak", "Soğuk", "Gün batımı", "Gece", "Orman", "Tema rengi");
            sStr = Setting.num("str", "Ton şiddeti", 0, 40, 2, 12, "%");
            sVig = Setting.num("vig", "Vinyet", 0, 60, 5, 20, "%");
            add(sTone);
            add(sStr);
            add(sVig);
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (mc.currentScreen != null) return;
            int rgb = sTone.value >= TONES.length ? (Mods.accent() & 0xFFFFFF) : TONES[sTone.value];
            int a = sStr.value * 255 / 100;
            if (a > 0) c.fill(0, 0, sw, sh, (a << 24) | rgb);
            int v = sVig.value * 255 / 100;
            if (v <= 0) return;
            int d = Math.max(24, sh / 4);
            Gfx.vgrad(c, 0, 0, sw, d, (v << 24), 0x00000000);
            Gfx.vgrad(c, 0, sh - d, sw, d, 0x00000000, (v << 24));
            int dw = Math.max(24, sw / 6), steps = 16, step = Math.max(1, dw / steps);
            for (int i = 0; i < steps; i++) {
                float f = 1f - i / (float) steps;
                int al = (int) (v * f * f);
                c.fill(i * step, 0, (i + 1) * step, sh, (al << 24));
                c.fill(sw - (i + 1) * step, 0, sw - i * step, sh, (al << 24));
            }
        }
    }
}
