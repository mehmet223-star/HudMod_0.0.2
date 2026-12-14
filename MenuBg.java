package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import java.io.InputStream;

/** Ana ekran arka plan temaları (0 = oyunun kendi arka planı). */
public final class MenuBg {
    private MenuBg() {}

    static final String[] IDS = {"", "sakura", "aurora", "nether", "end", "okyanus", "kis", "col", "siber"};
    static final String[] NAMES = {"Varsayılan", "Sakura Günbatımı", "Mor Gece", "Nether", "End", "Okyanus Şafağı", "Kış Ormanı", "Çöl Akşamı", "Siber Gece"};

    private static final Identifier[] TEX = new Identifier[IDS.length];
    private static final boolean[] FAIL = new boolean[IDS.length];
    private static final int[] TW = new int[IDS.length], TH = new int[IDS.length];
    private static int lastIdx = -1;
    private static long changeAt;

    static int index() {
        Setting s = Mods.g("menubg");
        return s == null ? 0 : Math.max(0, Math.min(IDS.length - 1, s.value));
    }

    static void select(int i) {
        Mods.g("menubg").value = i;
    }

    private static boolean load(int i) {
        if (i <= 0 || FAIL[i]) return false;
        if (TEX[i] != null) return true;
        try (InputStream in = MenuBg.class.getResourceAsStream("/assets/hudmod/presets/capes/mb_" + IDS[i] + ".png")) {
            if (in == null) { FAIL[i] = true; return false; }
            NativeImage img = NativeImage.read(in);
            TW[i] = img.getWidth();
            TH[i] = img.getHeight();
            Identifier id = Identifier.of("hudmod", "menubg/" + IDS[i]);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, (net.minecraft.client.texture.AbstractTexture) Extra4.makeTexture(img));
            TEX[i] = id;
            return true;
        } catch (Throwable t) {
            FAIL[i] = true;
            return false;
        }
    }

    /** Verilen dikdörtgeni kırparak (cover) doldurur. zoom > 1 ve kaydırma ile hafif hareket verir. */
    private static void cover(DrawContext c, int i, int x, int y, int w, int h, float zoom, float dx, float dy) {
        int tw = TW[i], th = TH[i];
        float s = Math.max(w / (float) tw, h / (float) th) * zoom;
        float ox = x + (w - tw * s) / 2f + dx, oy = y + (h - th * s) / 2f + dy;
        c.enableScissor(x, y, x + w, y + h);
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(ox, oy);
        m.scale(s, s);
        c.drawTexture(RenderPipelines.GUI_TEXTURED, TEX[i], 0, 0, 0f, 0f, tw, th, tw, th);
        m.popMatrix();
        c.disableScissor();
    }

    /** Küçük önizleme (seçim ekranı). Yüklenemezse false. */
    static boolean thumb(DrawContext c, int i, int x, int y, int w, int h) {
        if (!load(i)) return false;
        cover(c, i, x, y, w, h, 1f, 0f, 0f);
        return true;
    }

    /** Tam ekran arka plan; hafif yavaş kayma, geçişte yumuşak solma ve kenar karartması. */
    static boolean full(DrawContext c, int i, int w, int h) {
        if (i != lastIdx) { lastIdx = i; changeAt = System.currentTimeMillis(); }
        if (!load(i)) return false;
        long t = System.currentTimeMillis();
        float mx = w * 0.03f, my = h * 0.03f;
        boolean mv = Mods.g("menubgmove") == null || Mods.g("menubgmove").on();
        float dx = mv ? (float) Math.sin(t / 9000.0) * mx : 0f, dy = mv ? (float) Math.cos(t / 11000.0) * my * 0.6f : 0f;
        if (mv) {
            var mc = MinecraftClient.getInstance();
            double nx = mc.mouse.getX() / Math.max(1.0, mc.getWindow().getWidth()) - 0.5;
            double ny = mc.mouse.getY() / Math.max(1.0, mc.getWindow().getHeight()) - 0.5;
            dx -= (float) nx * w * 0.035f;
            dy -= (float) ny * h * 0.025f;
        }
        cover(c, i, 0, 0, w, h, 1.12f, dx, dy);
        Setting pp = Mods.g("menupart");
        if (pp == null || pp.on()) particles(c, i, w, h, t);
        c.fillGradient(0, 0, w, h / 3, 0x66000000, 0x00000000);
        c.fillGradient(0, h * 2 / 3, w, h, 0x00000000, 0x77000000);
        Setting dm = Mods.g("menubgdim");
        if (dm != null && dm.value > 0) c.fill(0, 0, w, h, ((dm.value * 255 / 100) << 24));
        float f = 1f - Math.min(1f, (t - changeAt) / 350f);
        if (f > 0.01f) c.fill(0, 0, w, h, ((int) (f * 200) << 24));
        return true;
    }

    private static final String[] TIPS = {
        "İpucu: Rift menüsünde kartın sağ üstündeki kalp ile favori modül seç",
        "İpucu: Ayarlar → Profil'den Güvenli Mod ile riskli modülleri kapat",
        "İpucu: HUD düzenleyicide ok tuşları parçayı 1 piksel oynatır",
        "İpucu: F7 ile Odak Modu, F8 ile klip işareti",
        "İpucu: U ile Kit Editörü, J ile seçili kiti uygula",
        "İpucu: Galeri sekmesinde ekran görüntülerini görüp silebilirsin",
        "İpucu: Menü Temaları'ndan ana ekran arka planını değiştir",
        "İpucu: Ayarlar'da arama kutusuyla istediğin ayarı hızlıca bul"};
    private static final java.time.format.DateTimeFormatter TF = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
    private static final java.time.format.DateTimeFormatter DF = java.time.format.DateTimeFormatter.ofPattern("d MMMM, EEEE", java.util.Locale.forLanguageTag("tr"));

    /** Ana ekran: sağ üstte saat ve tarih, altta dönen ipucu. */
    static void titleExtras(DrawContext c, net.minecraft.client.font.TextRenderer tr, int w, int h) {
        Setting s = Mods.g("titleinfo");
        if (s == null || !s.on()) return;
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        String tm = now.format(TF), dt = now.format(DF);
        var m = c.getMatrices();
        int tw = Math.round(Ui.swBold(tr, tm) * 2f);
        m.pushMatrix();
        m.translate(w - tw - 8, 8f);
        m.scale(2f, 2f);
        Ui.bold(c, tr, tm, 0, 0, 0xFFFFFFFF);
        m.popMatrix();
        Ui.text(c, tr, dt, w - Ui.w(tr, dt) - 8, 28, 0xCCFFFFFF, true);
        long t = System.currentTimeMillis();
        String tip = TIPS[(int) ((t / 8000) % TIPS.length)];
        float ph = (t % 8000) / 8000f;
        int a = (int) (255 * Math.min(1f, Math.min(ph * 8f, (1f - ph) * 8f)) * 0.8f);
        if (a > 8) Ui.center(c, tr, tip, w / 2, h - 18, (a << 24) | 0xFFFFFF, true);
    }

    /** Ana ekran mixin'i çağırır: arka planı biz çizdiysek true. */
    public static boolean title(DrawContext c, int w, int h) {
        int i = index();
        return i > 0 && full(c, i, w, h);
    }

    /** Dünyadaki olmayan (ana menü, tekli/çoklu oyuncu, ayarlar...) her ekran için. */
    public static boolean menu(DrawContext c, net.minecraft.client.gui.screen.Screen s, boolean title) {
        int w = s.width, h = s.height;
        if (MinecraftClient.getInstance().world != null && !title) return false;
        Setting a = Mods.g("menubgall");
        if (!title && (a == null || !a.on())) return false;
        if (!title(c, w, h)) return false;
        if (!title) c.fill(0, 0, w, h, 0x55000000);
        else titlePanels(c, s);
        return true;
    }

    static boolean glass() {
        Setting a = Mods.g("menubgall");
        return index() > 0 && a != null && a.on();
    }

    private static void glassPanel(DrawContext c, int x, int y, int w, int h, int acc) {
        Gfx.rrect(c, x, y, w, h, 0x70080A10, true);
        Gfx.vgrad(c, x + 1, y + 1, w - 2, Math.max(2, h / 3), 0x1CFFFFFF, 0x00FFFFFF);
        Gfx.border(c, x, y, w, h, 0x30FFFFFF);
        c.fill(x + 4, y, x + w - 4, y + 1, 0xFF000000 | acc);
    }

    /** Ana ekranda bağlı paneller: cam efektli, arka plan temasının üstünde. */
    private static void titlePanels(DrawContext c, net.minecraft.client.gui.screen.Screen s) {
        int acc = Mods.accent() & 0xFFFFFF, w = s.width, h = s.height;
        c.fillGradient(0, 0, w, 70, 0x88000000, 0x00000000);
        glassPanel(c, 1, 1, 90, 74, acc);
        glassPanel(c, 1, h - 80, 130, 62, acc);
        int x0 = Integer.MAX_VALUE, y0 = x0, x1 = -1, y1 = -1;
        for (var e : s.children()) {
            if (e instanceof net.minecraft.client.gui.widget.ClickableWidget cw && cw.getX() >= 100 && cw.getY() > 40) {
                x0 = Math.min(x0, cw.getX()); y0 = Math.min(y0, cw.getY());
                x1 = Math.max(x1, cw.getX() + cw.getWidth()); y1 = Math.max(y1, cw.getY() + cw.getHeight());
            }
        }
        if (x1 > x0) glassPanel(c, x0 - 12, y0 - 12, x1 - x0 + 24, y1 - y0 + 24, acc);
    }

    // ---------- parçacıklar ----------
    private static float hash(int k, int s) {
        double v = Math.sin(k * 12.9898 + s * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static float wrap(float v, float l) { return ((v % l) + l) % l; }

    /** Temaya göre: yaprak, ateş böceği, kıvılcım, yıldız tozu, kar, kum... Durum tutmaz, zamandan hesaplanır. */
    private static void particles(DrawContext c, int theme, int w, int h, long tm) {
        float t = tm / 1000f;
        int n = 48;
        for (int k = 0; k < n; k++) {
            float r1 = hash(k, 1), r2 = hash(k, 2), r3 = hash(k, 3);
            float x, y, a = 0.85f;
            int sz = 1 + (r1 > 0.72f ? 1 : 0);
            int col;
            boolean glow = false;
            switch (theme) {
                case 1 -> { // sakura yaprağı
                    y = wrap(r3 * h + t * (14 + 22 * r1), h + 20) - 10;
                    x = wrap(r2 * w + t * (10 + 10 * r1) + (float) Math.sin(t * 0.9 + r1 * 6.28) * 18, w);
                    sz = 2 + (r1 > 0.6f ? 1 : 0);
                    col = r2 > 0.5f ? 0xFFB8D0 : 0xFF8FB8;
                }
                case 2 -> { // ateş böceği
                    y = wrap(r3 * h - t * (3 + 5 * r1), h);
                    x = wrap(r2 * w + (float) Math.sin(t * 0.4 + r3 * 6.28) * 24, w);
                    a = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(t * (1.2 + r1) + r2 * 6.28));
                    col = r1 > 0.5f ? 0xFFE98A : 0xB48CFF; glow = true;
                }
                case 3 -> { // nether kıvılcımı
                    y = wrap(r3 * h - t * (20 + 36 * r1), h + 20) - 10;
                    x = wrap(r2 * w + (float) Math.sin(t * 1.4 + r1 * 6.28) * 12, w);
                    a = 0.5f + 0.5f * (float) Math.sin(t * 6 + r2 * 20);
                    col = r1 > 0.5f ? 0xFFB040 : 0xFF6A1A; glow = true;
                }
                case 4 -> { // end yıldız tozu
                    y = wrap(r3 * h - t * (2 + 5 * r1), h);
                    x = wrap(r2 * w + t * (2 + 3 * r1), w);
                    a = 0.2f + 0.8f * (0.5f + 0.5f * (float) Math.sin(t * (0.8 + r1 * 1.6) + r2 * 6.28));
                    col = r1 > 0.5f ? 0xE0B0FF : 0xFFFFFF;
                }
                case 5 -> { // okyanus ışıltısı
                    y = h * (0.52f + 0.48f * r3);
                    x = wrap(r2 * w + t * (1 + 2 * r1), w);
                    a = Math.max(0f, (float) Math.sin(t * (0.9 + r1) + r2 * 6.28)) * 0.9f;
                    col = 0xFFFFFF;
                }
                case 6 -> { // kar
                    y = wrap(r3 * h + t * (16 + 26 * r1), h + 20) - 10;
                    x = wrap(r2 * w + (float) Math.sin(t * 0.8 + r1 * 6.28) * 14, w);
                    sz = 1 + (r1 > 0.55f ? 1 : 0) + (r1 > 0.9f ? 1 : 0);
                    col = 0xFFFFFF;
                }
                case 7 -> { // kum tozu
                    y = wrap(r3 * h + (float) Math.sin(t * 0.5 + r2 * 6.28) * 10 + t * 2, h);
                    x = wrap(r2 * w + t * (30 + 40 * r1), w);
                    a = 0.35f + 0.3f * r1;
                    col = 0xFFD9A0;
                }
                default -> { // siber neon
                    y = wrap(r3 * h - t * (12 + 24 * r1), h + 20) - 10;
                    x = wrap(r2 * w + (float) Math.sin(t * 0.7 + r1 * 6.28) * 10, w);
                    a = 0.4f + 0.6f * (0.5f + 0.5f * (float) Math.sin(t * 2.2 + r2 * 6.28));
                    col = r1 > 0.5f ? 0xFF4FD8 : 0x4FF0FF; glow = true;
                }
            }
            int xi = (int) x, yi = (int) y, al = Math.max(0, Math.min(255, (int) (a * 255)));
            if (glow) c.fill(xi - 1, yi - 1, xi + sz + 1, yi + sz + 1, ((al / 5) << 24) | col);
            c.fill(xi, yi, xi + sz, yi + sz, (al << 24) | col);
        }
    }

    /** Rift'in kendi ekranları (menü, skin, kit...) için; oyun içinde de arka planı çizer. */
    static boolean own(DrawContext c, int w, int h) {
        Setting a = Mods.g("menubgall");
        return a != null && a.on() && title(c, w, h);
    }
}
