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
        cover(c, i, 0, 0, w, h, 1.07f, dx, dy);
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
    public static boolean menu(DrawContext c, int w, int h, boolean title) {
        if (MinecraftClient.getInstance().world != null && !title) return false;
        Setting a = Mods.g("menubgall");
        if (!title && (a == null || !a.on())) return false;
        if (!title(c, w, h)) return false;
        if (!title) c.fill(0, 0, w, h, 0x55000000);
        return true;
    }

    /** Rift'in kendi ekranları (menü, skin, kit...) için; oyun içinde de arka planı çizer. */
    static boolean own(DrawContext c, int w, int h) {
        Setting a = Mods.g("menubgall");
        return a != null && a.on() && title(c, w, h);
    }
}
