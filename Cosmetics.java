package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * Gerçek 3B kozmetikler (şapka, boynuz, halo, kanat, çanta). Modeller kodla kurulur, doku renk seçimine göre üretilir.
 * Sadece kendi oyuncunda ve Dolap önizlemesinde çizilir; sunucuya hiçbir şey gönderilmez.
 */
final class Cosmetics {
    private Cosmetics() {}

    static final String[] COLN = {"Kırmızı", "Mavi", "Yeşil", "Altın", "Mor", "Siyah", "Beyaz", "Turuncu"};
    static final int[] COL = {0xD8344A, 0x2F7BE0, 0x2FB45A, 0xF2C230, 0x8E4FE0, 0x2A2A33, 0xF2F2F2, 0xF28A2A};
    private static final int GOLD = 0xF2C230;
    /** Üçüncü renk bölgesi (aksan); belirtilmeyenlerde altın. */
    private static final java.util.Map<String, Integer> ACC = java.util.Map.of(
            "xmas", 0xF4F4F4, "flowers", 0x2FB45A, "foxtail", 0xF4F4F4, "jetpack", 0xFF8A20, "bunny", 0xF4A6C0, "phones", 0xBFC5D0);

    /** Dolap ekranındaki önizleme oyuncusunun sahte kimliği (dünya yokken). */
    static final int PREVIEW_ID = -7771;

    /** cat 0 = başlık, 1 = sırt, 2 = çevre (etrafında süzülenler). */
    record C(String id, String name, int cat) {}

    static final C[] ALL = {
            new C("witch", "Cadı Şapkası", 0), new C("topper", "Silindir Şapka", 0),
            new C("crown", "Taç", 0), new C("horns", "Boynuzlar", 0),
            new C("halo", "Halo", 0), new C("catears", "Kedi Kulakları", 0),
            new C("angel", "Melek Kanadı", 1), new C("dragon", "Ejderha Kanadı", 1),
            new C("backpack", "Sırt Çantası", 1),
            new C("bunny", "Tavşan Kulakları", 0), new C("xmas", "Noel Şapkası", 0),
            new C("phones", "Kulaklık", 0), new C("shades", "Güneş Gözlüğü", 0),
            new C("cowboy", "Kovboy Şapkası", 0), new C("flowers", "Çiçek Tacı", 0),
            new C("antenna", "Anten", 0),
            new C("foxtail", "Tilki Kuyruğu", 1), new C("jetpack", "Jetpack", 1),
            new C("sword", "Sırt Kılıcı", 1),
            new C("orbs", "Süzülen Kristaller", 2), new C("cubes", "Süzülen Küpler", 2),
            new C("runes", "Süzülen Rünler", 2)};

    /** Her kozmetiğin varsayılan rengi (1 tabanlı palet indeksi). */
    private static final int RELICS = 5;

    static final int[] DEF = {5, 6, 4, 1, 4, 7, 7, 1, 3, 7, 1, 1, 6, 8, 5, 3, 8, 6, 2, 2, 5, 4};

    static final Setting[] S = new Setting[ALL.length];
    private static final Identifier[] ID = new Identifier[ALL.length];
    private static final ModelPart[] PARTS = new ModelPart[ALL.length];
    private static final int[] texCol = new int[ALL.length];

    /** Dolap ekranı açıkken henüz giyilmemiş bir kozmetiği önizlemek için (1 tabanlı, 0 = yok). */
    static int previewIdx, previewCol = 1;

    static {
        String[] o = new String[COLN.length + 1];
        o[0] = "Kapalı";
        System.arraycopy(COLN, 0, o, 1, COLN.length);
        for (int i = 0; i < ALL.length; i++) {
            S[i] = Setting.choice("cos_" + ALL[i].id, ALL[i].name, 0, o).grp("KOZMETİK");
            ID[i] = Identifier.of("hudmod", "cos_" + ALL[i].id);
        }
    }

    static boolean any() {
        for (Setting s : S) if (s.value > 0) return true;
        return false;
    }

    static String sig() {
        StringBuilder b = new StringBuilder();
        for (Setting s : S) b.append(s.value);
        return b.toString();
    }

    // ================= Model =================
    private static ModelPartData box(ModelPartData p, String n, int zone, float x, float y, float z, float w, float h, float d,
                                     float px, float py, float pz, float rx, float ry, float rz) {
        int u = (zone & 1) * 64, v = (zone >> 1) * 64;
        return p.addChild(n, ModelPartBuilder.create().uv(u, v).cuboid(x, y, z, w, h, d), ModelTransform.of(px, py, pz, rx, ry, rz));
    }

    private static void b(ModelPartData p, String n, int zone, float x, float y, float z, float w, float h, float d) {
        box(p, n, zone, x, y, z, w, h, d, 0, 0, 0, 0, 0, 0);
    }

    // bölgeler: 0 ana renk, 1 koyu, 2 açık, 3 altın
    private static ModelPart build(int i) {
        ModelData md = new ModelData();
        ModelPartData r = md.getRoot();
        switch (ALL[i].id) {
            case "witch" -> {
                b(r, "brim", 1, -7, -9, -7, 14, 1, 14);
                b(r, "c1", 0, -4, -12, -4, 8, 3, 8);
                b(r, "band", 3, -4.5f, -10.5f, -4.5f, 9, 1.5f, 9);
                b(r, "c2", 0, -3, -15, -3, 6, 3, 6);
                ModelPartData c3 = box(r, "c3", 0, -2, -3, -2, 4, 3, 4, 0, -15, 0, 0, 0, 0.25f);
                box(c3, "tip", 0, -1, -3, -1, 2, 3, 2, 0, -3, 0, 0, 0, 0.35f);
            }
            case "topper" -> {
                b(r, "brim", 1, -6, -9, -6, 12, 1, 12);
                b(r, "body", 1, -4, -16, -4, 8, 7, 8);
                b(r, "band", 0, -4.5f, -11, -4.5f, 9, 2, 9);
            }
            case "crown" -> {
                b(r, "f", 0, -4.5f, -11, -4.5f, 9, 3, 1);
                b(r, "bk", 0, -4.5f, -11, 3.5f, 9, 3, 1);
                b(r, "l", 0, -4.5f, -11, -3.5f, 1, 3, 7);
                b(r, "rr", 0, 3.5f, -11, -3.5f, 1, 3, 7);
                for (int k = 0; k < 3; k++) {
                    b(r, "sf" + k, 0, -4.5f + k * 4f, -13.5f, -4.5f, 1, 2.5f, 1);
                    b(r, "sb" + k, 0, -4.5f + k * 4f, -13.5f, 3.5f, 1, 2.5f, 1);
                }
                b(r, "sl", 0, -4.5f, -13.5f, -0.5f, 1, 2.5f, 1);
                b(r, "sr", 0, 3.5f, -13.5f, -0.5f, 1, 2.5f, 1);
                b(r, "gem", 2, -1, -10.5f, -4.9f, 2, 2, 0.5f);
            }
            case "horns" -> {
                for (int s = -1; s <= 1; s += 2) {
                    String n = s < 0 ? "l" : "r";
                    b(r, "b" + n, 1, s * 3.2f - 1, -11, -1, 2, 3.5f, 2);
                    b(r, "m" + n, 1, s * 4.0f - 0.9f, -14, -0.9f, 1.8f, 3.2f, 1.8f);
                    b(r, "t" + n, 2, s * 4.9f - 0.5f, -16.5f, -0.5f, 1, 2.8f, 1);
                }
            }
            case "halo" -> {
                b(r, "f", 0, -5, -12, -5, 10, 1, 1);
                b(r, "bk", 0, -5, -12, 4, 10, 1, 1);
                b(r, "l", 0, -5, -12, -4, 1, 1, 8);
                b(r, "rr", 0, 4, -12, -4, 1, 1, 8);
            }
            case "catears" -> {
                for (int s = -1; s <= 1; s += 2) {
                    String n = s < 0 ? "l" : "r";
                    b(r, "e" + n, 0, s > 0 ? 1 : -4, -11, -3, 3, 3, 2);
                    b(r, "t" + n, 0, s > 0 ? 2 : -3, -12, -2.5f, 1, 1, 1);
                    b(r, "i" + n, 2, s > 0 ? 1.5f : -3.5f, -10.5f, -3.2f, 2, 2, 0.3f);
                }
            }
            case "angel" -> {
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData w = box(r, s < 0 ? "wl" : "wr", 0, 0, 0, 0, 0, 0, 0, s * 1.5f, 0.5f, 2.5f, 0, 0, 0);
                    b(w, "sp", 1, s > 0 ? 0 : -13, -1, 0, 13, 1.6f, 1.2f);
                    float[] len = {13, 12.5f, 11, 9, 7, 5};
                    for (int k = 0; k < len.length; k++) {
                        float y = 0.4f + k * 2.0f;
                        b(w, "f" + k, k % 2 == 1 ? 2 : 0, s > 0 ? 0 : -len[k], y, 0.1f, len[k], 2.2f, 0.9f);
                        b(w, "t" + k, 3, s > 0 ? len[k] - 1 : -len[k], y, 0.05f, 1, 2.2f, 1.0f);
                    }
                }
            }
            case "dragon" -> {
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData w = box(r, s < 0 ? "wl" : "wr", 0, 0, 0, 0, 0, 0, 0, s * 1.5f, 0.5f, 2.5f, 0, 0, 0);
                    b(w, "arm", 0, s > 0 ? 0 : -9, -1, 0, 9, 1.6f, 1.3f);
                    float[] ang = {0.3f, 0.85f, 1.35f};
                    float[] fl = {12, 10.5f, 8.5f};
                    for (int k = 0; k < 3; k++) {
                        ModelPartData f = box(w, "fg" + k, 0, 0, 0, 0, 0, 0, 0, s * 9f, -0.2f, 0.4f, 0, 0, s * ang[k]);
                        b(f, "b", 0, s > 0 ? 0 : -fl[k], -0.5f, 0, fl[k], 1.1f, 0.9f);
                    }
                    float[] mx = {0.5f, 1.5f, 2.5f};
                    float[] mw = {9, 7.5f, 5.5f};
                    for (int k = 0; k < 3; k++)
                        b(w, "m" + k, 1, s > 0 ? mx[k] : -(mx[k] + mw[k]), 0.6f + k * 3f, 0.45f, mw[k], 3, 0.3f);
                }
            }
            case "backpack" -> {
                b(r, "body", 0, -4, 1, 2, 8, 10, 4);
                b(r, "flap", 1, -4.3f, 0.7f, 2, 8.6f, 3, 4.4f);
                b(r, "lock", 3, -1, 3.5f, 6.2f, 2, 2, 0.4f);
                b(r, "s1", 3, -3, 0, -2.4f, 1, 9, 0.4f);
                b(r, "s2", 3, 2, 0, -2.4f, 1, 9, 0.4f);
                b(r, "s3", 3, -3, -0.4f, -2.4f, 1, 0.4f, 4.8f);
                b(r, "s4", 3, 2, -0.4f, -2.4f, 1, 0.4f, 4.8f);
            }
            case "bunny" -> {
                for (int s = -1; s <= 1; s += 2) {
                    String n = s < 0 ? "l" : "r";
                    ModelPartData e = box(r, "e" + n, 0, 0, 0, 0, 0, 0, 0, s * 2f, -8, 0, 0, 0, s * 0.18f);
                    b(e, "o", 0, -1, -9, -0.5f, 2, 9, 1);
                    b(e, "i", 3, -0.5f, -8, -0.9f, 1, 7, 0.4f);
                    b(e, "t", 2, -1, -10.5f, -0.5f, 2, 1.5f, 1);
                }
            }
            case "xmas" -> {
                b(r, "fl", 3, -5, -10, -5, 10, 2, 10);
                b(r, "c1", 0, -4, -13, -4, 8, 3, 8);
                b(r, "c2", 0, -3, -16, -3, 6, 3, 6);
                ModelPartData t = box(r, "t", 0, -2, -3, -2, 4, 3, 4, 0, -16, 0, 0, 0, 0.45f);
                box(t, "pom", 3, -1.5f, -3, -1.5f, 3, 3, 3, 0.3f, -2.5f, 0, 0, 0, 0.3f);
            }
            case "phones" -> {
                b(r, "band", 1, -4.5f, -9.6f, -1, 9, 1.1f, 2);
                for (int s = -1; s <= 1; s += 2) {
                    String n = s < 0 ? "l" : "r";
                    b(r, "bar" + n, 1, s * 5f - 0.5f, -9.6f, -1, 1, 4.2f, 2);
                    b(r, "cup" + n, 0, s * 5.8f - 1.2f, -6, -2.2f, 2.4f, 4.5f, 4.4f);
                    b(r, "pad" + n, 3, s * 4.7f - 0.4f, -5.6f, -1.8f, 0.8f, 3.7f, 3.6f);
                }
            }
            case "shades" -> {
                b(r, "fr", 1, -4.6f, -4.9f, -4.7f, 9.2f, 0.6f, 0.6f);
                b(r, "bridge", 1, -0.7f, -4.4f, -4.7f, 1.4f, 0.6f, 0.6f);
                b(r, "ll", 0, -4.2f, -4.4f, -4.75f, 3.4f, 1.8f, 0.4f);
                b(r, "lr", 0, 0.8f, -4.4f, -4.75f, 3.4f, 1.8f, 0.4f);
                b(r, "hl", 2, -3.8f, -4.3f, -4.9f, 1, 0.6f, 0.2f);
                b(r, "hr", 2, 1.2f, -4.3f, -4.9f, 1, 0.6f, 0.2f);
                b(r, "al", 1, -4.8f, -4.9f, -4.1f, 0.6f, 0.8f, 8.2f);
                b(r, "ar", 1, 4.2f, -4.9f, -4.1f, 0.6f, 0.8f, 8.2f);
            }
            case "cowboy" -> {
                b(r, "brim", 1, -8, -9, -7, 16, 1, 14);
                b(r, "cl", 1, -8.8f, -10.4f, -6.5f, 1.2f, 1.4f, 13);
                b(r, "cr", 1, 7.6f, -10.4f, -6.5f, 1.2f, 1.4f, 13);
                b(r, "crown", 0, -4, -13, -4, 8, 4, 8);
                b(r, "dent", 1, -3, -14, -3, 6, 1, 6);
                b(r, "band", 3, -4.3f, -10.8f, -4.3f, 8.6f, 1.3f, 8.6f);
            }
            case "flowers" -> {
                b(r, "rf", 3, -4.6f, -9.6f, -4.6f, 9.2f, 1.2f, 1);
                b(r, "rb", 3, -4.6f, -9.6f, 3.6f, 9.2f, 1.2f, 1);
                b(r, "rl", 3, -4.6f, -9.6f, -3.6f, 1, 1.2f, 7.2f);
                b(r, "rr", 3, 3.6f, -9.6f, -3.6f, 1, 1.2f, 7.2f);
                b(r, "f1", 0, -3.5f, -10.6f, -5.2f, 2, 2, 1);
                b(r, "f2", 2, -1, -10.8f, -5.3f, 2, 2, 1);
                b(r, "f3", 0, 1.5f, -10.6f, -5.2f, 2, 2, 1);
                b(r, "f4", 2, -5.3f, -10.6f, -1, 1, 2, 2);
                b(r, "f5", 0, 4.3f, -10.6f, -1, 1, 2, 2);
                b(r, "f6", 0, -2, -10.7f, 4.2f, 2, 2, 1);
                b(r, "f7", 2, 1, -10.7f, 4.2f, 2, 2, 1);
            }
            case "antenna" -> {
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData a1 = box(r, s < 0 ? "al" : "ar", 0, 0, 0, 0, 0, 0, 0, s * 2f, -8, 0, 0, 0, s * 0.28f);
                    b(a1, "st", 1, -0.25f, -6, -0.25f, 0.5f, 6, 0.5f);
                    b(a1, "ball", 0, -1, -8, -1, 2, 2, 2);
                    b(a1, "hl", 2, -0.6f, -7.6f, -1.1f, 0.8f, 0.8f, 0.3f);
                }
            }
            case "foxtail" -> {
                ModelPartData tail = box(r, "tail", 0, -1.5f, -1, 0, 3, 3, 4, 0, 10, 2, 0, 0, 0);
                ModelPartData t2 = box(tail, "t2", 0, -2, -2, 0, 4, 4, 4, 0, 0.5f, 4, 0.35f, 0, 0);
                ModelPartData t3 = box(t2, "t3", 0, -2.2f, -2.2f, 0, 4.4f, 4.4f, 4, 0, 0, 4, 0.3f, 0, 0);
                b(t3, "tip", 3, -1.7f, -1.7f, 4, 3.4f, 3.4f, 3);
            }
            case "jetpack" -> {
                b(r, "mid", 1, -1.5f, 2, 2, 3, 4, 2.2f);
                for (int s = -1; s <= 1; s += 2) {
                    String n = s < 0 ? "l" : "r";
                    b(r, "tk" + n, 0, s * 2.8f - 1.6f, 0.5f, 2, 3.2f, 8, 3.4f);
                    b(r, "cp" + n, 3, s * 2.8f - 1.7f, 0.2f, 1.9f, 3.4f, 0.8f, 3.6f);
                    b(r, "nz" + n, 1, s * 2.8f - 1.2f, 8.5f, 2.3f, 2.4f, 1, 2.8f);
                    ModelPartData f = box(r, "f" + n, 3, 0, 0, 0, 0, 0, 0, s * 2.8f, 9.5f, 3.7f, 0, 0, 0);
                    b(f, "fl", 3, -0.8f, 0, -0.8f, 1.6f, 3.5f, 1.6f);
                }
                b(r, "s1", 1, -3.2f, 0, -2.4f, 1, 0.6f, 4.8f);
                b(r, "s2", 1, 2.2f, 0, -2.4f, 1, 0.6f, 4.8f);
            }
            case "sword" -> {
                ModelPartData g = box(r, "g", 0, 0, 0, 0, 0, 0, 0, 0, 6, 2.8f, 0, 0, 0.75f);
                b(g, "bl", 2, -0.8f, -10, 0, 1.6f, 14, 0.6f);
                b(g, "tp", 2, -0.5f, -11.5f, 0.05f, 1, 1.5f, 0.5f);
                b(g, "gd", 3, -2.5f, 4, -0.3f, 5, 1, 1.2f);
                b(g, "gr", 1, -0.5f, 5, -0.1f, 1, 3, 0.8f);
                b(g, "pm", 3, -0.8f, 8, -0.2f, 1.6f, 1, 1.2f);
            }
            case "orbs" -> {
                for (int k = 0; k < RELICS; k++) {
                    ModelPartData o = box(r, "o" + k, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
                    b(o, "c", 0, -1.5f, -3.5f, -1.5f, 3, 7, 3);
                    box(o, "d", 2, -1.5f, -3, -1.5f, 3, 6, 3, 0, 0, 0, 0, 0.785f, 0);
                    b(o, "t", 3, -1, -5.2f, -1, 2, 1.7f, 2);
                    b(o, "u", 3, -1, 3.5f, -1, 2, 1.7f, 2);
                }
            }
            case "cubes" -> {
                for (int k = 0; k < RELICS; k++) {
                    ModelPartData o = box(r, "o" + k, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
                    b(o, "c", 0, -2, -2, -2, 4, 4, 4);
                    box(o, "i", 2, -1.5f, -1.5f, -1.5f, 3, 3, 3, 0, 0, 0, 0.785f, 0.785f, 0);
                    b(o, "k", 3, -0.7f, -0.7f, -2.3f, 1.4f, 1.4f, 0.4f);
                }
            }
            case "runes" -> {
                for (int k = 0; k < RELICS; k++) {
                    ModelPartData o = box(r, "o" + k, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
                    b(o, "s", 1, -1.8f, -3, -0.6f, 3.6f, 6, 1.2f);
                    b(o, "g1", 3, -0.5f, -2, -0.75f, 1, 4, 0.3f);
                    b(o, "g2", 3, -1.2f, -0.5f, -0.75f, 2.4f, 1, 0.3f);
                    b(o, "g3", 3, -0.5f, -2, 0.45f, 1, 4, 0.3f);
                    b(o, "e", 0, -2.2f, -3.4f, -0.3f, 4.4f, 0.6f, 0.6f);
                }
            }
            default -> {}
        }
        return TexturedModelData.of(md, 128, 128).createModel();
    }

    private static int shade(int rgb, int pct) {
        int r = Math.min(255, (rgb >> 16 & 255) * pct / 100), g = Math.min(255, (rgb >> 8 & 255) * pct / 100), bl = Math.min(255, (rgb & 255) * pct / 100);
        return (r << 16) | (g << 8) | bl;
    }

    private static void upload(int i, int colorIdx) {
        try {
            int main = COL[Math.max(1, colorIdx) - 1];
            int[] z = {main, shade(main, 62), shade(main, 150), ACC.getOrDefault(ALL[i].id, GOLD)};
            NativeImage img = new NativeImage(128, 128, true);
            for (int y = 0; y < 128; y++) {
                for (int x = 0; x < 128; x++) {
                    int zone = (x >= 64 ? 1 : 0) + (y >= 64 ? 2 : 0);
                    int n = 96 + ((x * 7 + y * 13) % 9) * 2 + ((x ^ y) & 1) * 3;
                    img.setColorArgb(x, y, 0xFF000000 | shade(z[zone], n));
                }
            }
            var tm = MinecraftClient.getInstance().getTextureManager();
            try { tm.destroyTexture(ID[i]); } catch (Throwable ignored) {}
            tm.registerTexture(ID[i], (AbstractTexture) Extra4.makeTexture(img));
        } catch (Throwable ignored) {}
    }

    private static void animate(int i, ModelPart root, double sec) {
        String id = ALL[i].id;
        if (ALL[i].cat == 2) {
            try {
                float spin = id.equals("runes") ? 0f : 1f;
                for (int k = 0; k < RELICS; k++) {
                    double a = sec * (id.equals("cubes") ? 1.5 : 1.1) + k * Math.PI * 2 / RELICS;
                    float rad = id.equals("runes") ? 15f : 13.5f;
                    ModelPart o = root.getChild("o" + k);
                    o.setOrigin((float) Math.cos(a) * rad, 5f + 2.4f * (float) Math.sin(sec * 2.0 + k * 1.3), (float) Math.sin(a) * rad);
                    o.yaw = (float) (sec * 2.2 * spin + k) + (spin == 0f ? (float) (-a + Math.PI / 2) : 0f);
                    if (id.equals("cubes")) o.pitch = (float) (sec * 1.3 + k);
                }
            } catch (Throwable ignored) {}
        }
        try {
            if (id.equals("foxtail")) root.getChild("tail").yaw = (float) Math.sin(sec * 2.6) * 0.2f;
            if (id.equals("jetpack")) {
                float k = 0.85f + 0.35f * (float) Math.sin(sec * 24) + 0.15f * (float) Math.sin(sec * 37);
                root.getChild("fl").yScale = k;
                root.getChild("fr").yScale = k;
            }
        } catch (Throwable ignored) {}
        if (id.equals("angel") || id.equals("dragon")) {
            float a = (id.equals("angel") ? 0.45f : 0.55f) + 0.13f * (float) Math.sin(sec * (id.equals("angel") ? 2.4 : 1.8));
            float lift = 0.28f + 0.06f * (float) Math.sin(sec * (id.equals("angel") ? 2.4 : 1.8) + 0.8);
            try {
                root.getChild("wr").yaw = -a;
                root.getChild("wl").yaw = a;
                root.getChild("wr").roll = -lift;
                root.getChild("wl").roll = lift;
            } catch (Throwable ignored) {}
        }
    }

    // ================= Çizim =================
    static void render(PlayerEntityModel pm, MatrixStack m, OrderedRenderCommandQueue q, int light) {
        double sec = System.nanoTime() / 1.0e9;
        for (int i = 0; i < ALL.length; i++) {
            int v = S[i].value;
            boolean prev = previewIdx == i + 1;
            if (v == 0 && !prev) continue;
            int col = v > 0 ? v : Math.max(1, previewCol);
            if (texCol[i] != col) {
                upload(i, col);
                texCol[i] = col;
            }
            if (PARTS[i] == null) {
                try { PARTS[i] = build(i); } catch (Throwable t) { continue; }
            }
            ModelPart root = PARTS[i];
            animate(i, root, sec);
            m.push();
            (ALL[i].cat == 0 ? pm.head : pm.body).applyTransform(m);
            if (ALL[i].id.equals("halo")) m.translate(0f, (float) Math.sin(sec * 2.0) * 0.5f / 16f, 0f);
            q.getBatchingQueue(0).submitModelPart(root, m, RenderLayers.entityCutoutNoCull(ID[i]), light, OverlayTexture.DEFAULT_UV, null);
            m.pop();
        }
    }

    // ================= Kart ikonları (2B) =================
    /** 16x16 ızgarada basit ikon; x,y sol üst, s piksel ölçeği. */
    static void icon(DrawContext c, int idx, int x, int y, int s, int colorIdx) {
        int base = COL[Math.max(1, colorIdx) - 1];
        int[] pal = {0xFF000000 | base, 0xFF000000 | shade(base, 62), 0xFF000000 | shade(base, 150), 0xFF000000 | GOLD};
        int[][] r;
        switch (ALL[idx].id) {
            case "witch" -> r = new int[][]{{1, 11, 14, 2, 1}, {4, 7, 8, 4, 0}, {4, 9, 8, 1, 3}, {5, 4, 6, 3, 0}, {7, 1, 3, 3, 0}, {9, 1, 2, 2, 0}};
            case "topper" -> r = new int[][]{{2, 12, 12, 2, 1}, {4, 3, 8, 9, 1}, {4, 9, 8, 2, 0}};
            case "crown" -> r = new int[][]{{3, 9, 10, 3, 0}, {3, 6, 2, 3, 0}, {7, 5, 2, 4, 0}, {11, 6, 2, 3, 0}, {7, 10, 2, 1, 2}};
            case "horns" -> r = new int[][]{{3, 8, 2, 4, 1}, {2, 5, 2, 3, 1}, {1, 3, 1, 2, 2}, {11, 8, 2, 4, 1}, {12, 5, 2, 3, 1}, {14, 3, 1, 2, 2}, {5, 10, 6, 3, 0}};
            case "halo" -> r = new int[][]{{3, 5, 10, 1, 0}, {3, 10, 10, 1, 0}, {2, 6, 1, 4, 0}, {13, 6, 1, 4, 0}, {6, 12, 4, 3, 1}};
            case "catears" -> r = new int[][]{{2, 5, 4, 6, 0}, {3, 3, 2, 2, 0}, {3, 7, 2, 3, 2}, {10, 5, 4, 6, 0}, {11, 3, 2, 2, 0}, {11, 7, 2, 3, 2}, {4, 11, 8, 3, 0}};
            case "angel" -> r = new int[][]{{1, 4, 6, 2, 2}, {2, 7, 5, 2, 0}, {3, 10, 4, 2, 2}, {9, 4, 6, 2, 2}, {9, 7, 5, 2, 0}, {9, 10, 4, 2, 2}, {7, 4, 2, 8, 1}};
            case "dragon" -> r = new int[][]{{1, 3, 6, 1, 0}, {3, 4, 3, 6, 1}, {6, 3, 1, 2, 0}, {5, 5, 1, 2, 0}, {4, 7, 1, 2, 0}, {3, 9, 1, 2, 0}, {9, 3, 6, 1, 0}, {10, 4, 3, 6, 1}, {9, 3, 1, 2, 0}, {10, 5, 1, 2, 0}, {11, 7, 1, 2, 0}, {12, 9, 1, 2, 0}};
            case "bunny" -> r = new int[][]{{4, 1, 3, 9, 0}, {9, 1, 3, 9, 0}, {5, 2, 1, 6, 3}, {10, 2, 1, 6, 3}, {4, 11, 8, 3, 1}};
            case "xmas" -> r = new int[][]{{3, 11, 10, 2, 3}, {4, 7, 8, 4, 0}, {5, 4, 6, 3, 0}, {8, 2, 3, 3, 0}, {10, 1, 3, 3, 3}};
            case "phones" -> r = new int[][]{{3, 3, 10, 1, 1}, {2, 4, 1, 5, 1}, {13, 4, 1, 5, 1}, {1, 8, 3, 5, 0}, {12, 8, 3, 5, 0}, {3, 9, 1, 3, 3}, {12, 9, 1, 3, 3}};
            case "shades" -> r = new int[][]{{2, 6, 12, 1, 1}, {3, 7, 4, 3, 0}, {9, 7, 4, 3, 0}, {7, 7, 2, 1, 1}, {1, 7, 1, 2, 1}, {14, 7, 1, 2, 1}, {4, 7, 1, 1, 2}, {10, 7, 1, 1, 2}};
            case "cowboy" -> r = new int[][]{{1, 10, 14, 2, 1}, {0, 8, 2, 3, 1}, {14, 8, 2, 3, 1}, {4, 4, 8, 6, 0}, {5, 3, 6, 1, 1}, {4, 9, 8, 1, 3}};
            case "flowers" -> r = new int[][]{{2, 9, 12, 2, 3}, {3, 7, 3, 3, 0}, {7, 6, 3, 3, 2}, {11, 7, 3, 3, 0}};
            case "antenna" -> r = new int[][]{{4, 4, 1, 8, 1}, {11, 4, 1, 8, 1}, {3, 2, 3, 3, 0}, {10, 2, 3, 3, 0}};
            case "foxtail" -> r = new int[][]{{3, 10, 4, 3, 0}, {6, 7, 4, 4, 0}, {9, 3, 4, 5, 0}, {10, 1, 3, 3, 3}};
            case "jetpack" -> r = new int[][]{{3, 3, 4, 9, 0}, {9, 3, 4, 9, 0}, {3, 3, 4, 1, 3}, {9, 3, 4, 1, 3}, {3, 12, 4, 1, 1}, {9, 12, 4, 1, 1}, {4, 13, 2, 2, 3}, {10, 13, 2, 2, 3}, {7, 5, 2, 3, 1}};
            case "sword" -> r = new int[][]{{10, 1, 2, 2, 2}, {9, 3, 2, 2, 2}, {8, 5, 2, 2, 2}, {7, 7, 2, 2, 2}, {4, 9, 5, 1, 3}, {5, 10, 2, 2, 1}, {4, 12, 2, 1, 3}};
            case "orbs" -> r = new int[][]{{7, 1, 2, 2, 3}, {6, 3, 4, 2, 0}, {5, 5, 6, 3, 0}, {6, 8, 4, 2, 0}, {7, 10, 2, 2, 3}, {7, 3, 2, 7, 2}, {1, 8, 2, 2, 0}, {13, 4, 2, 2, 0}};
            case "cubes" -> r = new int[][]{{4, 4, 5, 5, 0}, {5, 5, 3, 3, 2}, {10, 8, 4, 4, 0}, {11, 9, 2, 2, 2}, {2, 10, 3, 3, 0}};
            case "runes" -> r = new int[][]{{3, 3, 4, 8, 1}, {4, 5, 2, 1, 3}, {5, 4, 0, 0, 3}, {10, 5, 4, 8, 1}, {11, 7, 2, 1, 3}, {5, 7, 1, 3, 3}, {12, 6, 1, 3, 3}};
            default -> r = new int[][]{{4, 3, 8, 10, 0}, {4, 3, 8, 3, 1}, {5, 3, 1, 10, 3}, {10, 3, 1, 10, 3}, {7, 7, 2, 2, 3}};
        }
        for (int[] q : r) c.fill(x + q[0] * s, y + q[1] * s, x + (q[0] + q[2]) * s, y + (q[1] + q[3]) * s, pal[q[4]]);
    }
}
