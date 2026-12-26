package com.example.hudmod;

import net.minecraft.client.texture.NativeImage;

import java.awt.image.BufferedImage;

/**
 * Başlık / vücut kozmetikleri: seçilen skinin "overlay" katmanlarına (şapka ve ceket) piksel çizer.
 * Render kancası yok, sadece doku üzerinde çalışır; sadece kendi ekranında görünür.
 */
final class Cosmetics {
    private Cosmetics() {}

    static final String[] COLN = {"Kırmızı", "Mavi", "Yeşil", "Altın", "Mor", "Siyah", "Beyaz", "Turuncu"};
    static final int[] COL = {0xD8344A, 0x2F7BE0, 0x2FB45A, 0xF2C230, 0x8E4FE0, 0x1B1B22, 0xF2F2F2, 0xF28A2A};

    /** cat 0 = başlık, 1 = vücut. */
    record C(String id, String name, int cat) {}

    static final C[] ALL = {
            new C("bandana", "Kafa Bandı", 0), new C("gozluk", "Gözlük", 0),
            new C("tac", "Taç", 0), new C("maske", "Maske", 0),
            new C("atki", "Atkı", 1), new C("kemer", "Kemer", 1), new C("yelek", "Yelek", 1)};

    static final Setting[] S = new Setting[ALL.length];

    static {
        String[] o = new String[COLN.length + 1];
        o[0] = "Kapalı";
        System.arraycopy(COLN, 0, o, 1, COLN.length);
        for (int i = 0; i < ALL.length; i++) S[i] = Setting.choice("cos_" + ALL[i].id, ALL[i].name, 0, o).grp("KOZMETİK");
    }

    /** Skini değiştiren herhangi bir kozmetik açık mı. */
    static boolean any() {
        for (Setting s : S) if (s.value > 0) return true;
        return false;
    }

    static String sig() {
        StringBuilder b = new StringBuilder("|");
        for (Setting s : S) b.append(s.value);
        return b.toString();
    }

    /** Pikseli yazma soyutlaması: hem NativeImage hem BufferedImage için. */
    private interface Px { void set(int x, int y, int argb); }

    static void apply(NativeImage img) {
        if (img.getWidth() != 64 || img.getHeight() != 64) return;
        Px p = (x, y, c) -> img.setColorArgb(x, y, c);
        for (int i = 0; i < ALL.length; i++) if (S[i].value > 0) paint(p, i, COL[S[i].value - 1]);
    }

    static void apply(BufferedImage img, int[] extra) {
        if (img.getWidth() != 64 || img.getHeight() != 64) return;
        Px p = (x, y, c) -> img.setRGB(x, y, c);
        for (int i = 0; i < ALL.length; i++) {
            int v = extra != null && extra[i] > 0 ? extra[i] : S[i].value;
            if (v > 0) paint(p, i, COL[v - 1]);
        }
    }

    /** Tek bir kozmetiği (verilen renkte) görüntüye çizer; küçük resim için. */
    static void applyOne(BufferedImage img, int idx, int colorIdx) {
        paint((x, y, c) -> img.setRGB(x, y, c), idx, COL[Math.max(0, colorIdx - 1)]);
    }

    private static void fill(Px p, int x, int y, int w, int h, int rgb) {
        int c = 0xFF000000 | rgb;
        for (int yy = 0; yy < h; yy++) for (int xx = 0; xx < w; xx++) p.set(x + xx, y + yy, c);
    }

    private static int shade(int rgb, int pct) {
        int r = (rgb >> 16 & 255) * pct / 100, g = (rgb >> 8 & 255) * pct / 100, b = (rgb & 255) * pct / 100;
        return (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    // şapka katmanı yüzleri (8x8): sağ, ön, sol, arka
    private static final int[] HEAD_X = {32, 40, 48, 56};
    // ceket katmanı: ön (20,36) 8 genişlik; arka (32,36); sağ (16,36) ve sol (28,36) 4 genişlik
    private static final int[] BODY_X = {20, 32, 16, 28};
    private static final int[] BODY_W = {8, 8, 4, 4};

    private static void paint(Px p, int idx, int rgb) {
        switch (ALL[idx].id) {
            case "bandana" -> {
                for (int x : HEAD_X) fill(p, x, 9, 8, 2, rgb);
                fill(p, 40, 9, 8, 1, shade(rgb, 120));
            }
            case "gozluk" -> {
                int dark = 0x15151C;
                fill(p, 41, 11, 2, 2, dark);
                fill(p, 45, 11, 2, 2, dark);
                fill(p, 43, 11, 2, 1, dark);
                fill(p, 41, 11, 2, 1, rgb);
                fill(p, 45, 11, 2, 1, rgb);
                fill(p, 32, 11, 8, 1, dark);
                fill(p, 48, 11, 8, 1, dark);
            }
            case "tac" -> {
                for (int x : HEAD_X) {
                    fill(p, x, 8, 8, 1, rgb);
                    for (int k = 0; k < 8; k += 2) fill(p, x + k, 9, 1, 1, shade(rgb, 90));
                    fill(p, x + 3, 8, 2, 1, 0xD8344A);
                }
                fill(p, 40, 0, 8, 8, shade(rgb, 85));
                fill(p, 42, 2, 4, 4, rgb);
            }
            case "maske" -> {
                fill(p, 40, 13, 8, 3, rgb);
                fill(p, 32, 13, 8, 3, shade(rgb, 90));
                fill(p, 48, 13, 8, 3, shade(rgb, 90));
                fill(p, 56, 13, 8, 3, shade(rgb, 80));
                fill(p, 40, 13, 8, 1, shade(rgb, 115));
            }
            case "atki" -> {
                for (int i = 0; i < 4; i++) fill(p, BODY_X[i], 36, BODY_W[i], 2, rgb);
                fill(p, 20, 36, 8, 1, shade(rgb, 118));
                fill(p, 25, 38, 2, 5, shade(rgb, 90));
                fill(p, 25, 42, 2, 1, shade(rgb, 130));
            }
            case "kemer" -> {
                for (int i = 0; i < 4; i++) fill(p, BODY_X[i], 45, BODY_W[i], 2, rgb);
                fill(p, 23, 45, 2, 2, 0xF2C230);
                fill(p, 24, 46, 1, 1, shade(0xF2C230, 80));
            }
            case "yelek" -> {
                fill(p, 21, 37, 6, 9, rgb);
                fill(p, 33, 37, 6, 9, shade(rgb, 90));
                fill(p, 23, 37, 2, 9, shade(rgb, 85));
                fill(p, 21, 37, 6, 1, shade(rgb, 120));
                fill(p, 22, 41, 1, 1, shade(rgb, 130));
                fill(p, 26, 41, 1, 1, shade(rgb, 130));
            }
            default -> {}
        }
    }
}
