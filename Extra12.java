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

    // ---- Dolap "Efektler" sekmesi için ortak erişim: 0 = iz, 1 = zıplama, 2 = vuruş ----
    static final String[] FX_KIND = {"İz", "Zıplama", "Vuruş"};
    static final String[][] FX_STY = {
            {"Çizgi", "Gökkuşağı", "Işıltı", "Kurdele", "Ayak izi", "Kıvılcım", "Duman", "Yıldız tozu"},
            {"Tek halka", "Çift halka", "Dalga", "Gökkuşağı", "Kesikli", "Yıldız", "Çiçek", "Spiral", "Gezegen", "Parıltı"},
            {"Kıvılcım", "Halka", "Yıldız", "Kalp", "Parçalar", "Şimşek", "Konfeti"}};

    static Mod fxMod(int kind) { return kind == 0 ? trail : kind == 1 ? jump : hitfx; }

    static Setting fxStyle(int kind) { return kind == 0 ? trail.sStyle : kind == 1 ? jump.sStyle : hitfx.sStyle; }

    static boolean fxOn(int kind, int style) { return fxMod(kind).enabled && fxStyle(kind).value == style; }

    /** Aynı stil tekrar seçilirse efekt kapanır. */
    static void fxPick(int kind, int style) {
        if (fxOn(kind, style)) { fxMod(kind).enabled = false; return; }
        fxStyle(kind).value = style;
        fxMod(kind).enabled = true;
    }

    static void init() {
        jump = new JumpMod(false);
        jump.desc = "Zıpladığında veya yere indiğinde ayaklarının altında yayılan, renkli ve solan halka. Sadece görseldir.";
        Mods.add(jump.at(0, 0, 0, 0), false);

        trail = new TrailMod(false);
        trail.desc = "Yürürken ve koşarken arkanda kısa süreli, solan renkli bir iz bırakır. Sadece görseldir.";
        Mods.add(trail.at(0, 0, 0, 0), false);

        hitfx = new HitFxMod(false);
        hitfx.desc = "Vurduğun hedefin üzerinde seçtiğin stilde efekt patlar (kıvılcım, halka, yıldız, kalp, şimşek...). Kritik vuruşta daha büyük. F5'te de görünür.";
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
        if (hitfx != null && hitfx.active) hitfx.spawn(MinecraftClient.getInstance(), e);
    }

    static void overlay(DrawContext c, MinecraftClient mc, int sw, int sh) {
        Extra17.overlay(c, mc, sw, sh);
        if (filter != null && filter.active) filter.render(c, mc, sw, sh);
        if (jump != null && jump.active) jump.render(c, mc, sw, sh);
        if (trail != null && trail.active) trail.render(c, mc, sw, sh);
        if (hitfx != null && hitfx.active) hitfx.render(c, mc, sw, sh);
        Extra14.overlay(c, mc, sw, sh);
        Extra16.overlay(c, mc, sw, sh);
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
        private static final int CAP = 6;
        final Setting sCol, sTheme, sSize, sDur, sTh, sJump, sLand, sStyle;
        private final double[] rx = new double[CAP], ry = new double[CAP], rz = new double[CAP];
        private final long[] rt = new long[CAP];
        private final boolean[] rl = new boolean[CAP];
        private int head, count;
        private boolean wasGround = true;
        private int airTicks;

        JumpMod(boolean en) {
            super("jumpcircles", "Zıplama Halkaları", Cat.VIS, Items.SLIME_BALL, false, en);
            interval = 1;
            sTheme = Setting.bool("theme", "Tema rengini kullan", true);
            sCol = Setting.color("col", "Renk (tema kapalıysa)", 5);
            sSize = Setting.num("size", "Boyut", 1, 4, 1, 2, " blok");
            sDur = Setting.num("dur", "Süre", 300, 1500, 100, 700, " ms");
            sTh = Setting.num("th", "Kalınlık", 1, 3, 1, 2, " px");
            sStyle = Setting.choice("style", "Stil", 0, "Tek halka", "Çift halka", "Dalga", "Gökkuşağı",
                    "Kesikli", "Yıldız", "Çiçek", "Spiral", "Gezegen", "Parıltı");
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

        /** Çokgen/eğri halka. kind: 0 daire, 1 gökkuşağı, 2 kesikli, 3 yıldız, 4 çiçek, 5 spiral. */
        private void shape(Wire w, DrawContext c, int k, int kind, double r, int a, int base, long now) {
            int n = switch (kind) { case 2 -> 28; case 3 -> 10; case 4 -> 44; case 5 -> 48; default -> 24; };
            double rot = kind == 2 ? (now % 3000L) / 3000.0 * Math.PI * 2 : kind == 3 ? -Math.PI / 2 + (now % 4000L) / 4000.0 * Math.PI * 2 : 0;
            double px = 0, pz = 0;
            for (int s = 0; s <= n; s++) {
                double f = s / (double) n;
                double ang = (kind == 5 ? f * Math.PI * 6 : f * Math.PI * 2) + rot;
                double rr = r;
                if (kind == 3) rr = (s % 2 == 0) ? r : r * 0.45;
                else if (kind == 4) rr = r * (0.68 + 0.32 * Math.cos(f * Math.PI * 2 * 6));
                else if (kind == 5) rr = r * f;
                double nx = rx[k] + Math.cos(ang) * rr, nz = rz[k] + Math.sin(ang) * rr;
                if (s > 0 && !(kind == 2 && s % 2 == 1)) {
                    int col = (a << 24) | base;
                    if (kind == 1) col = (a << 24) | Fx.hue((float) (f + (now % 2000L) / 2000.0), 0.7f, 1f);
                    w.seg(c, px, ry[k], pz, nx, ry[k], nz, col, sTh.value);
                }
                px = nx;
                pz = nz;
            }
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (count == 0 || mc.player == null || mc.world == null) return;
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
                switch (sStyle.value) {
                    case 1 -> { shape(w, c, k, 0, r, a, base, now); shape(w, c, k, 0, r * 0.6, a * 3 / 4, base, now); }
                    case 2 -> {
                        for (int q = 0; q < 3; q++) {
                            double rr = r * (1.0 - q * 0.25);
                            if (rr > 0.15) shape(w, c, k, 0, rr, a * (3 - q) / 3, base, now);
                        }
                    }
                    case 3 -> shape(w, c, k, 1, r, a, base, now);
                    case 4 -> shape(w, c, k, 2, r, a, base, now);
                    case 5 -> { shape(w, c, k, 3, r, a, base, now); shape(w, c, k, 3, r * 0.55, a / 2, base, now); }
                    case 6 -> shape(w, c, k, 4, r, a, base, now);
                    case 7 -> shape(w, c, k, 5, r, a, base, now);
                    case 8 -> {
                        shape(w, c, k, 0, r, a / 2, base, now);
                        for (int q = 0; q < 3; q++) {
                            double ang = now / 380.0 + q * Math.PI * 2 / 3;
                            double[] p = w.proj(rx[k] + Math.cos(ang) * r, ry[k] + 0.05, rz[k] + Math.sin(ang) * r);
                            if (p == null) continue;
                            int rad = (int) Math.max(2, Math.min(14, w.ppb(p[2]) * 0.1));
                            Fx.glow(c, (int) p[0], (int) p[1], rad, base, a);
                            Fx.disc(c, (int) p[0], (int) p[1], Math.max(1, rad / 2), (a << 24) | 0xFFFFFF);
                        }
                    }
                    case 9 -> {
                        shape(w, c, k, 0, r, a / 3, base, now);
                        long seed = rt[k];
                        for (int q = 0; q < 12; q++) {
                            double ang = Fx.rnd(seed, q) * Math.PI * 2;
                            double rr = r * (0.55 + 0.45 * Fx.rnd(seed, q + 40));
                            double lift = e * (0.3 + 0.9 * Fx.rnd(seed, q + 80));
                            double[] p = w.proj(rx[k] + Math.cos(ang) * rr, ry[k] + lift, rz[k] + Math.sin(ang) * rr);
                            if (p == null) continue;
                            int rad = (int) Math.max(2, Math.min(12, w.ppb(p[2]) * 0.07 * (1.2 - t)));
                            Fx.sparkle(c, (int) p[0], (int) p[1], rad, (a << 24) | Fx.mix(base, 0xFFFFFF, 0.5f));
                        }
                    }
                    default -> shape(w, c, k, 0, r, a, base, now);
                }
            }
        }
    }

    // ================= Yürüme İzi =================
    static final class TrailMod extends Mod {
        private static final int CAP = 28;
        final Setting sTheme, sCol, sDur, sLen, sTh, sStyle;
        private final double[] tx = new double[CAP], ty = new double[CAP], tz = new double[CAP];
        private final long[] tt = new long[CAP];
        private int head, count;

        TrailMod(boolean en) {
            super("trail", "Yürüme İzi", Cat.VIS, Items.LEATHER_BOOTS, false, en);
            interval = 1;
            sStyle = Setting.choice("style", "Stil", 2, "Çizgi", "Gökkuşağı", "Işıltı", "Kurdele",
                    "Ayak izi", "Kıvılcım", "Duman", "Yıldız tozu");
            sTheme = Setting.bool("theme", "Tema rengini kullan", true);
            sCol = Setting.color("col", "Renk (tema kapalıysa)", 5);
            sDur = Setting.num("dur", "Süre", 300, 2000, 100, 900, " ms");
            sLen = Setting.num("len", "Uzunluk", 8, CAP, 2, 20, "");
            sTh = Setting.num("th", "Kalınlık", 1, 3, 1, 2, " px");
            add(sStyle);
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

        private int idx(int j) { return ((head - 1 - j) % CAP + CAP) % CAP; }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (count < 2 || mc.player == null || mc.world == null) return;
            long now = System.currentTimeMillis();
            long dur = Math.max(100, sDur.value);
            int base = sTheme.on() ? (Mods.accent() & 0xFFFFFF) : (Mods.colorOf(sCol.value, 0xFF55FFFF) & 0xFFFFFF);
            Wire w = Wire.of(mc, sw, sh, Wire.partial());
            int n = Math.min(count, sLen.value);
            int st = sStyle.value, th = sTh.value;
            for (int j = 0; j < n; j++) {
                int a = idx(j);
                if (tt[a] == 0) continue;
                float t = (now - tt[a]) / (float) dur;
                if (t >= 1f) break;
                float f = 1f - t;
                int al = (int) (230 * f * f);
                if (al < 6) continue;
                int b = j + 1 < n ? idx(j + 1) : -1;
                boolean seg = b >= 0 && tt[b] != 0 && tt[a] - tt[b] <= 250
                        && (tx[a] - tx[b]) * (tx[a] - tx[b]) + (tz[a] - tz[b]) * (tz[a] - tz[b]) <= 9.0;
                long seed = tt[a];
                switch (st) {
                    case 0 -> { if (seg) w.seg(c, tx[a], ty[a], tz[a], tx[b], ty[b], tz[b], (al << 24) | base, th); }
                    case 1 -> {
                        if (seg) {
                            int col = (al << 24) | Fx.hue((float) (j * 0.045 + (now % 2500L) / 2500.0), 0.75f, 1f);
                            w.seg(c, tx[a], ty[a], tz[a], tx[b], ty[b], tz[b], col, th + 1);
                        }
                    }
                    case 2 -> {
                        if (seg) {
                            w.seg(c, tx[a], ty[a], tz[a], tx[b], ty[b], tz[b], (al / 6 << 24) | base, th * 5);
                            w.seg(c, tx[a], ty[a], tz[a], tx[b], ty[b], tz[b], (al / 3 << 24) | base, th * 3);
                            w.seg(c, tx[a], ty[a], tz[a], tx[b], ty[b], tz[b], (al << 24) | Fx.mix(base, 0xFFFFFF, 0.55f), th);
                        }
                    }
                    case 3 -> {
                        if (seg) {
                            for (int q = 0; q < 5; q++) {
                                double h = q * 0.13;
                                int qa = al * (5 - q) / 6;
                                w.seg(c, tx[a], ty[a] + h, tz[a], tx[b], ty[b] + h, tz[b], (qa << 24) | base, q == 0 ? th + 1 : th);
                            }
                            w.seg(c, tx[a], ty[a], tz[a], tx[a], ty[a] + 0.52, tz[a], (al / 2 << 24) | base, 1);
                        }
                    }
                    case 4 -> {
                        if (b < 0 || j % 3 != 0 || !seg) break;
                        double dx = tx[a] - tx[b], dz = tz[a] - tz[b], L = Math.sqrt(dx * dx + dz * dz);
                        if (L < 1e-4) break;
                        dx /= L; dz /= L;
                        double side = ((j / 3) % 2 == 0 ? 1 : -1) * 0.15;
                        double ox = tx[a] - dz * side, oz = tz[a] + dx * side;
                        print(w, c, ox + dx * 0.1, ty[a], oz + dz * 0.1, dx, dz, 0.10, 0.065, al, base);
                        print(w, c, ox - dx * 0.14, ty[a], oz - dz * 0.14, dx, dz, 0.055, 0.05, al, base);
                    }
                    case 5 -> {
                        double ox = (Fx.rnd(seed, 1) - 0.5) * 0.45, oz = (Fx.rnd(seed, 2) - 0.5) * 0.45;
                        double[] p = w.proj(tx[a] + ox, ty[a] + 0.05 + t * (0.5 + Fx.rnd(seed, 3)), tz[a] + oz);
                        if (p == null) break;
                        int r = (int) Math.max(1, Math.min(8, w.ppb(p[2]) * 0.045 * f + 1));
                        Fx.glow(c, (int) p[0], (int) p[1], r, base, al);
                        Fx.disc(c, (int) p[0], (int) p[1], Math.max(1, r / 2), (al << 24) | Fx.mix(base, 0xFFFFFF, 0.7f));
                    }
                    case 6 -> {
                        double ox = (Fx.rnd(seed, 1) - 0.5) * 0.25, oz = (Fx.rnd(seed, 2) - 0.5) * 0.25;
                        double[] p = w.proj(tx[a] + ox, ty[a] + 0.1 + t * 0.7, tz[a] + oz);
                        if (p == null) break;
                        int r = (int) Math.max(2, Math.min(40, w.ppb(p[2]) * (0.10 + 0.32 * t)));
                        int sm = Fx.mix(base, 0x909090, 0.6f);
                        Fx.disc(c, (int) p[0], (int) p[1], r, ((int) (70 * f * f) << 24) | sm);
                        Fx.disc(c, (int) p[0], (int) p[1], Math.max(1, r * 6 / 10), ((int) (60 * f) << 24) | sm);
                    }
                    case 7 -> {
                        double ox = (Fx.rnd(seed, 1) - 0.5) * 0.6, oz = (Fx.rnd(seed, 2) - 0.5) * 0.6;
                        double[] p = w.proj(tx[a] + ox, ty[a] + 0.1 + t * 0.6 * Fx.rnd(seed, 3), tz[a] + oz);
                        if (p == null) break;
                        int r = (int) Math.max(2, Math.min(14, w.ppb(p[2]) * 0.075 * (1 - t * 0.5)));
                        int rgb = Fx.mix(base, Fx.hue(Fx.rnd(seed, 4), 0.5f, 1f), 0.5f);
                        Fx.sparkle(c, (int) p[0], (int) p[1], r, (al << 24) | Fx.mix(rgb, 0xFFFFFF, 0.35f));
                    }
                    default -> { }
                }
            }
        }

        /** Yer düzleminde elips çerçeve (ayak izi parçası): iki halka. */
        private void print(Wire w, DrawContext c, double cx, double cy, double cz, double dx, double dz,
                           double la, double lb, int al, int base) {
            for (int ring = 0; ring < 2; ring++) {
                double k = ring == 0 ? 1.0 : 0.5;
                double px = 0, pz = 0;
                for (int s = 0; s <= 10; s++) {
                    double ang = s * Math.PI * 2 / 10;
                    double u = Math.cos(ang) * la * k, v = Math.sin(ang) * lb * k;
                    double wx = cx + dx * u - dz * v, wz = cz + dz * u + dx * v;
                    if (s > 0) w.seg(c, px, cy, pz, wx, cy, wz, ((ring == 0 ? al : al * 2 / 3) << 24) | base, 2);
                    px = wx;
                    pz = wz;
                }
            }
        }
    }

    // ================= Vuruş Efekti =================
    static final class HitFxMod extends Mod {
        private static final int CAP = 8;
        final Setting sCol, sAmt, sStyle, sSize, sCritGold;
        private final double[] bx = new double[CAP], by = new double[CAP], bz = new double[CAP];
        private final long[] bt = new long[CAP];
        private final boolean[] bcrit = new boolean[CAP];
        private int head;

        HitFxMod(boolean en) {
            super("hitfx", "Vuruş Efekti", Cat.VIS, Items.BLAZE_POWDER, false, en);
            sStyle = Setting.choice("style", "Stil", 0, "Kıvılcım", "Halka", "Yıldız", "Kalp", "Parçalar", "Şimşek", "Konfeti");
            sCol = Setting.choice("col", "Renk", 0, "Tema", "Beyaz", "Kırmızı", "Altın", "Mavi", "Gökkuşağı");
            sAmt = Setting.num("amt", "Parçacık sayısı", 4, 16, 2, 10, "");
            sSize = Setting.num("size", "Boyut", 50, 200, 10, 100, "%");
            sCritGold = Setting.bool("critgold", "Kritikte altın renk", true);
            add(sStyle);
            add(sCol);
            add(sAmt);
            add(sSize);
            add(sCritGold);
        }

        void spawn(MinecraftClient mc, net.minecraft.entity.Entity e) {
            var p = mc.player;
            if (p == null) return;
            boolean crit = !p.isOnGround() && p.getVelocity().y < 0 && !p.isClimbing() && !p.isTouchingWater();
            int k = head;
            head = (head + 1) % CAP;
            if (e != null) {
                bx[k] = e.getX();
                by[k] = e.getY() + e.getHeight() * 0.65;
                bz[k] = e.getZ();
            } else {
                var look = p.getRotationVec(1f);
                bx[k] = p.getX() + look.x * 2.5;
                by[k] = p.getEyeY() + look.y * 2.5;
                bz[k] = p.getZ() + look.z * 2.5;
            }
            bcrit[k] = crit;
            bt[k] = System.currentTimeMillis();
        }

        private int color(long seed, int i, boolean crit) {
            if (crit && sCritGold.on()) return 0xFFD84A;
            return switch (sCol.value) {
                case 1 -> 0xFFFFFF;
                case 2 -> 0xFF4444;
                case 3 -> 0xFFD84A;
                case 4 -> 0x55AAFF;
                case 5 -> Fx.hue(Fx.rnd(seed, i + 500), 0.7f, 1f);
                default -> Mods.accent() & 0xFFFFFF;
            };
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (mc.player == null || mc.world == null) return;
            long now = System.currentTimeMillis();
            Wire w = null;
            double sz = sSize.value / 100.0;
            for (int k = 0; k < CAP; k++) {
                if (bt[k] == 0) continue;
                boolean crit = bcrit[k];
                float t = (now - bt[k]) / (crit ? 720f : 560f);
                if (t >= 1f) { bt[k] = 0; continue; }
                if (w == null) w = Wire.of(mc, sw, sh, Wire.partial());
                float e = 1f - (float) Math.pow(1f - t, 2.2);
                float f = 1f - t;
                int al = (int) (255 * f * f);
                if (al < 8) continue;
                long seed = bt[k];
                int n = sAmt.value + (crit ? 6 : 0);
                double spread = (crit ? 1.25 : 0.9) * sz;
                int st = sStyle.value;
                if (st == 1) {
                    double[] p0 = w.proj(bx[k], by[k], bz[k]);
                    if (p0 != null) {
                        double ppb = w.ppb(p0[2]);
                        int rgb = color(seed, 0, crit);
                        Fx.ring(c, p0[0], p0[1], ppb * spread * 0.9 * e, 28, (al << 24) | rgb, crit ? 3 : 2);
                        if (t > 0.12f) Fx.ring(c, p0[0], p0[1], ppb * spread * 0.55 * Math.max(0, e - 0.1f), 22, ((al * 2 / 3) << 24) | Fx.mix(rgb, 0xFFFFFF, 0.5f), 1);
                        Fx.glow(c, (int) p0[0], (int) p0[1], (int) Math.max(2, ppb * 0.12 * f), rgb, al);
                    }
                }
                for (int i = 0; i < n; i++) {
                    double th = Fx.rnd(seed, i) * Math.PI * 2;
                    double ph = (Fx.rnd(seed, i + 100) - 0.3) * Math.PI * 0.9;
                    double dx = Math.cos(ph) * Math.cos(th), dy = Math.sin(ph), dz = Math.cos(ph) * Math.sin(th);
                    double v = (0.5 + Fx.rnd(seed, i + 200) * 0.9) * spread;
                    int rgb = color(seed, i, crit);
                    switch (st) {
                        case 0 -> {
                            double e0 = Math.max(0, e - 0.14);
                            double ex = bx[k] + dx * v * e, ey = by[k] + dy * v * e - 0.5 * t * t, ez = bz[k] + dz * v * e;
                            double sx = bx[k] + dx * v * e0, sy = by[k] + dy * v * e0 - 0.5 * t * t, szz = bz[k] + dz * v * e0;
                            w.seg(c, sx, sy, szz, ex, ey, ez, (al / 3 << 24) | rgb, 4);
                            w.seg(c, sx, sy, szz, ex, ey, ez, (al << 24) | Fx.mix(rgb, 0xFFFFFF, 0.5f), 2);
                        }
                        case 2 -> {
                            double[] p = w.proj(bx[k] + dx * v * e, by[k] + dy * v * e, bz[k] + dz * v * e);
                            if (p == null) break;
                            int r = (int) Math.max(2, Math.min(18, w.ppb(p[2]) * 0.13 * sz * (1 - t * 0.5) * (0.7 + Fx.rnd(seed, i + 300) * 0.6)));
                            Fx.glow(c, (int) p[0], (int) p[1], Math.max(1, r / 2), rgb, al);
                            Fx.sparkle(c, (int) p[0], (int) p[1], r, (al << 24) | Fx.mix(rgb, 0xFFFFFF, 0.4f));
                        }
                        case 3 -> {
                            double[] p = w.proj(bx[k] + dx * v * 0.6 * e, by[k] + (0.2 + Math.abs(dy)) * v * e + 0.3 * t, bz[k] + dz * v * 0.6 * e);
                            if (p == null) break;
                            int r = (int) Math.max(3, Math.min(18, w.ppb(p[2]) * 0.11 * sz * (0.8 + Fx.rnd(seed, i + 300) * 0.5)));
                            int hc = (sCol.value == 0 && !(crit && sCritGold.on())) ? 0xFF4F7A : rgb;
                            Fx.heart(c, (int) p[0], (int) p[1], r, (al << 24) | hc);
                            Fx.heart(c, (int) p[0] - r / 4, (int) p[1] - r / 3, Math.max(1, r / 4), ((al / 2) << 24) | 0xFFFFFF);
                        }
                        case 4 -> {
                            double[] p = w.proj(bx[k] + dx * v * e, by[k] + dy * v * e - 1.6 * t * t, bz[k] + dz * v * e);
                            if (p == null) break;
                            int r = (int) Math.max(1, Math.min(8, w.ppb(p[2]) * 0.04 * sz * (0.6 + Fx.rnd(seed, i + 300))));
                            int shade = Fx.mix(rgb, 0x000000, Fx.rnd(seed, i + 400) * 0.45f);
                            c.fill((int) p[0] - r, (int) p[1] - r, (int) p[0] + r, (int) p[1] + r, (al << 24) | shade);
                            c.fill((int) p[0] - r, (int) p[1] - r, (int) p[0], (int) p[1], (al << 24) | Fx.mix(rgb, 0xFFFFFF, 0.4f));
                        }
                        case 5 -> {
                            if (i >= (crit ? 5 : 4)) break;
                            double len = spread * 1.15;
                            double px = bx[k], py = by[k], pz = bz[k];
                            int segs = 6;
                            double fl = t < 0.12 ? 1.0 : ((now / 45 + i) % 3 == 0 ? 0.35 : 1.0);
                            for (int s = 1; s <= segs; s++) {
                                double u = s / (double) segs;
                                double jx = (Fx.rnd(seed, i * 20 + s) - 0.5) * 0.28, jy = (Fx.rnd(seed, i * 20 + s + 7) - 0.5) * 0.28, jz = (Fx.rnd(seed, i * 20 + s + 13) - 0.5) * 0.28;
                                double nx = bx[k] + dx * len * u * Math.min(1, e * 3) + (s == segs ? 0 : jx);
                                double ny = by[k] + dy * len * u * Math.min(1, e * 3) + (s == segs ? 0 : jy);
                                double nz = bz[k] + dz * len * u * Math.min(1, e * 3) + (s == segs ? 0 : jz);
                                int la = (int) (al * fl);
                                w.seg(c, px, py, pz, nx, ny, nz, (la / 4 << 24) | rgb, 5);
                                w.seg(c, px, py, pz, nx, ny, nz, (la << 24) | Fx.mix(rgb, 0xFFFFFF, 0.75f), 1);
                                px = nx; py = ny; pz = nz;
                            }
                        }
                        case 6 -> {
                            double[] p = w.proj(bx[k] + dx * v * e, by[k] + dy * v * e - 2.0 * t * t + 0.25 * t, bz[k] + dz * v * e);
                            if (p == null) break;
                            int hc = (sCol.value == 5 || sCol.value == 0 && !(crit && sCritGold.on())) ? Fx.hue(Fx.rnd(seed, i + 500), 0.75f, 1f) : rgb;
                            double sp = Fx.rnd(seed, i + 600) * 6.28 + t * 14;
                            int hw = (int) Math.max(1, Math.min(7, w.ppb(p[2]) * 0.05 * sz));
                            int hh = Math.max(1, (int) (hw * 0.55 * Math.abs(Math.cos(sp))) + 1);
                            c.fill((int) p[0] - hw, (int) p[1] - hh, (int) p[0] + hw, (int) p[1] + hh, (al << 24) | hc);
                        }
                        default -> {
                            if (st == 1) {
                                if (i >= n / 2) break;
                                double[] p = w.proj(bx[k] + dx * v * e, by[k] + dy * v * e, bz[k] + dz * v * e);
                                if (p == null) break;
                                int r = (int) Math.max(2, Math.min(10, w.ppb(p[2]) * 0.07 * sz * (1 - t * 0.5)));
                                Fx.sparkle(c, (int) p[0], (int) p[1], r, (al << 24) | Fx.mix(rgb, 0xFFFFFF, 0.4f));
                            }
                        }
                    }
                }
            }
        }
    }

    // ================= Ekran Filtresi =================
    static final class FilterMod extends Mod {
        private static final int[] TONES = {0xFF9A40, 0x4C8DFF, 0xFF6A3D, 0x101840, 0x3DDC84};
        private final Setting sTone, sStr, sVig;

        FilterMod(boolean en) {
            super("screenfilter", "Ekran Filtresi", Cat.VIS, Items.SPYGLASS, false, en);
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
