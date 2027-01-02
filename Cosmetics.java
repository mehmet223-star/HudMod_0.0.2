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
    private static final java.util.Map<String, Integer> ACC = new java.util.HashMap<>(java.util.Map.of(
            "xmas", 0xF4F4F4, "flowers", 0x2FB45A, "foxtail", 0xF4F4F4, "jetpack", 0xFF8A20, "bunny", 0xF4A6C0, "phones", 0xBFC5D0));

    static {
        ACC.put("beanie", 0xF4F4F4);
        ACC.put("viking", 0xC8A040);
        ACC.put("butterfly", 0xFFE08A);
        ACC.put("quiver", 0xD8D0C0);
        ACC.put("shell", 0xE8D8A0);
        ACC.put("petender", 0xC850FF);
        ACC.put("petdragon", 0xF2C230);
        ACC.put("petbee", 0x2A2A33);
        ACC.put("bandana", 0xF4F4F4);
        ACC.put("gradcap", 0xF2C230);
        ACC.put("pot", 0xC8CCD4);
        ACC.put("pipe", 0xF2C230);
        ACC.put("hardhat", 0xFFE060);
        ACC.put("lemon", 0xF4F0C0);
        ACC.put("demon", 0xFF5030);
        ACC.put("glass", 0xFFFFFF);
        ACC.put("angel", 0xFFF2B0);
        ACC.put("butterfly", 0xFFE08A);
    }

    static final String[] TFN = {"Normal", "Minik", "Dev", "Balon", "Ezik", "Uzun ince", "Kağıt", "Nabız"};
    static final float[][] TFS = {{1, 1, 1}, {.55f, .55f, .55f}, {1.6f, 1.6f, 1.6f}, {1.55f, 1.15f, 1.55f},
            {1.35f, .6f, 1.35f}, {.7f, 1.3f, .7f}, {1.1f, 1f, .2f}, {1, 1, 1}};
    static final Setting TF = Setting.choice("cos_tf", "Dönüşüm", 0, TFN).grp("KOZMETİK");

    /** Dönüşüm: sadece yerel oyuncunun (ve Dolap önizlemesinin) model ölçeği. */
    static void transform(Object state, MatrixStack m) {
        try {
            if (TF.value == 0 || !(state instanceof net.minecraft.client.render.entity.state.PlayerEntityRenderState ps)) return;
            var mc = MinecraftClient.getInstance();
            if (!(ps.id == PREVIEW_ID || (mc.player != null && ps.id == mc.player.getId()))) return;
            float[] t = TFS[Math.min(TF.value, TFS.length - 1)];
            if (TF.value == TFS.length - 1) {
                float k = 1f + 0.12f * (float) Math.sin(System.nanoTime() / 1.0e9 * 3.0);
                m.scale(k, k, k);
            } else m.scale(t[0], t[1], t[2]);
        } catch (Throwable ignored) {}
    }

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
            new C("runes", "Süzülen Rünler", 2),
            new C("beanie", "Bere", 0), new C("pirate", "Korsan Şapkası", 0),
            new C("viking", "Viking Miğferi", 0), new C("mushroom", "Mantar Şapka", 0),
            new C("shell", "Kaplumbağa Kabuğu", 1), new C("butterfly", "Kelebek Kanadı", 1),
            new C("quiver", "Okçu Sadağı", 1),
            new C("stars", "Süzülen Yıldızlar", 2), new C("hearts", "Süzülen Kalpler", 2),
            new C("petcreeper", "Minik Creeper", 3), new C("petghast", "Minik Ghast", 3),
            new C("petdragon", "Minik Ejderha", 3), new C("petender", "Minik Enderman", 3),
            new C("petslime", "Minik Slime", 3), new C("petbee", "Minik Arı", 3),
            new C("bandana", "Bandana", 0), new C("gradcap", "Mezuniyet Kepi", 0), new C("pot", "Tencere", 0),
            new C("pipe", "Pipo", 0), new C("hardhat", "Baret", 0), new C("lemon", "Limon Dilimi", 0),
            new C("demon", "İblis Kanadı", 1), new C("glass", "Cam Kanat", 1)};

    /** Her kozmetiğin varsayılan rengi (1 tabanlı palet indeksi). */
    private static final int RELICS = 5;

    static final int[] DEF = {5, 6, 4, 1, 4, 7, 7, 1, 3, 7, 1, 1, 6, 8, 5, 3, 8, 6, 2, 2, 5, 4, 1, 6, 6, 1, 3, 5, 8, 4, 1, 3, 7, 1, 6, 3, 4, 1, 6, 6, 6, 4, 4, 1, 2};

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
        b.append(TF.value).append('|');
        try { for (int k = 0; k < 3; k++) b.append(Extra12.fxMod(k).enabled ? Extra12.fxStyle(k).value : -1).append(','); } catch (Throwable ignored) {}
        for (Setting s : S) b.append(s.value);
        return b.toString();
    }

    // ================= Model =================
    private static java.util.Map<String, Integer> zmap;
    private static final java.util.Map<Integer, java.util.Map<String, Integer>> ZM = new java.util.HashMap<>();

    private static ModelPartData box(ModelPartData p, String n, int zone, float x, float y, float z, float w, float h, float d,
                                     float px, float py, float pz, float rx, float ry, float rz) {
        if (zmap != null) zmap.put(n, zone);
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
        zmap = new java.util.HashMap<>();
        ZM.put(i, zmap);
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
            case "angel", "glass" -> {
                boolean gl = ALL[i].id.equals("glass");
                float[] len = {7.5f, 10.5f, 12.5f, 13f, 12f, 10f, 7.5f};
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData w = box(r, s < 0 ? "wl" : "wr", 0, 0, 0, 0, 0, 0, 0, s * 1.5f, 0.5f, 2.3f, 0, 0, 0);
                    b(w, "sp", 1, s > 0 ? 0 : -9, -0.7f, 0, 9, 0.9f, 0.45f);
                    for (int k = 0; k < len.length; k++) {
                        float ang = -0.85f + k * 0.24f;
                        float wd = gl ? 2.6f : 1.7f;
                        ModelPartData f = box(w, "f" + k, gl ? (k % 2 == 0 ? 0 : 2) : 0, 0, 0, 0, 0, 0, 0, s * 0.6f, 0, 0.1f * k, 0, 0, s * ang);
                        b(f, "b", gl ? (k % 2 == 0 ? 0 : 2) : 0, s > 0 ? 0 : -len[k], -wd / 2, 0, len[k], wd, 0.35f);
                        b(f, "c", 2, s > 0 ? 0 : -len[k] * 0.55f, -wd / 2 + 0.1f, -0.3f, len[k] * 0.55f, wd - 0.2f, 0.3f);
                        b(f, "t", 3, s > 0 ? len[k] - 1.2f : -len[k], -wd / 2, 0.02f, 1.2f, wd, 0.4f);
                    }
                }
            }
            case "dragon", "demon" -> {
                boolean dm = ALL[i].id.equals("demon");
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData w = box(r, s < 0 ? "wl" : "wr", 0, 0, 0, 0, 0, 0, 0, s * 1.5f, 0.5f, 2.3f, 0, 0, 0);
                    float al = dm ? 11 : 9;
                    b(w, "arm", 0, s > 0 ? 0 : -al, -0.7f, 0, al, 1.0f, 0.6f);
                    float[] ang = dm ? new float[]{-0.15f, 0.45f, 1.0f, 1.45f} : new float[]{0.3f, 0.85f, 1.35f};
                    float[] fl = dm ? new float[]{13, 12, 10, 8} : new float[]{12, 10.5f, 8.5f};
                    for (int k = 0; k < ang.length; k++) {
                        ModelPartData f = box(w, "fg" + k, 0, 0, 0, 0, 0, 0, 0, s * al, -0.2f, 0.2f, 0, 0, s * ang[k]);
                        b(f, "b", 0, s > 0 ? 0 : -fl[k], -0.35f, 0, fl[k], 0.7f, 0.5f);
                        if (dm) b(f, "sp", 3, s > 0 ? fl[k] - 1.5f : -fl[k] - 1f, -0.5f, 0, 2.5f, 1f, 0.5f);
                    }
                    float[] mx = dm ? new float[]{0.5f, 2f, 3.5f, 5f} : new float[]{0.5f, 1.5f, 2.5f};
                    float[] mw = dm ? new float[]{11, 9.5f, 7.5f, 5.5f} : new float[]{9, 7.5f, 5.5f};
                    for (int k = 0; k < mx.length; k++)
                        b(w, "m" + k, 1, s > 0 ? mx[k] : -(mx[k] + mw[k]), 0.4f + k * 2.8f, 0.2f, mw[k], 2.8f, 0.2f);
                }
            }
            case "bandana" -> {
                b(r, "band", 0, -4.5f, -7.8f, -4.5f, 9, 2, 9);
                b(r, "knot", 1, -1.6f, -7.6f, 4.4f, 3.2f, 2.4f, 1.4f);
                b(r, "t1", 0, -1.6f, -5.4f, 4.6f, 1.3f, 4, 0.5f);
                b(r, "t2", 0, 0.4f, -5.4f, 4.6f, 1.3f, 3.2f, 0.5f);
                b(r, "dots", 2, -3, -7.3f, -4.7f, 1, 1, 0.3f);
                b(r, "dots2", 2, 0.5f, -7.3f, -4.7f, 1, 1, 0.3f);
                b(r, "dots3", 2, 3, -7.3f, -4.7f, 1, 1, 0.3f);
            }
            case "gradcap" -> {
                b(r, "base", 1, -4.6f, -10f, -4.6f, 9.2f, 2.2f, 9.2f);
                b(r, "board", 1, -6.8f, -11.4f, -6.8f, 13.6f, 1.2f, 13.6f);
                b(r, "btn", 3, -0.8f, -12f, -0.8f, 1.6f, 0.7f, 1.6f);
                b(r, "cord", 3, -6.6f, -10.3f, -0.4f, 0.6f, 5.5f, 0.6f);
                b(r, "tas", 3, -7.1f, -5f, -0.9f, 1.6f, 2f, 1.6f);
            }
            case "pot" -> {
                b(r, "body", 1, -4.8f, -13.2f, -4.8f, 9.6f, 5.4f, 9.6f);
                b(r, "rim", 2, -5.4f, -13.9f, -5.4f, 10.8f, 1f, 10.8f);
                b(r, "hl", 0, -8.2f, -12f, -1.2f, 3.4f, 1.3f, 2.4f);
                b(r, "hr", 0, 4.8f, -12f, -1.2f, 3.4f, 1.3f, 2.4f);
                b(r, "knob", 3, -1, -15.2f, -1, 2, 1.4f, 2);
            }
            case "pipe" -> {
                b(r, "stem", 1, 0.4f, -2.2f, -6.4f, 1.1f, 1.1f, 3.6f);
                b(r, "bowl", 0, -0.2f, -5.4f, -7.6f, 2.6f, 3.4f, 2.6f);
                b(r, "rim", 3, -0.5f, -5.9f, -7.9f, 3.2f, 0.7f, 3.2f);
            }
            case "hardhat" -> {
                b(r, "dome", 0, -4.7f, -11.4f, -4.7f, 9.4f, 3.4f, 9.4f);
                b(r, "top", 0, -3.6f, -12.4f, -3.6f, 7.2f, 1.1f, 7.2f);
                b(r, "ridge", 2, -0.9f, -13.1f, -4.3f, 1.8f, 1f, 8.6f);
                b(r, "brim", 1, -4.7f, -8.7f, -7f, 9.4f, 0.9f, 2.6f);
                b(r, "lamp", 3, -1.4f, -10.4f, -5.3f, 2.8f, 1.8f, 0.7f);
            }
            case "lemon" -> {
                b(r, "o1", 3, -5f, -9.4f, -3f, 10, 1.2f, 6);
                b(r, "o2", 3, -3f, -9.4f, -5f, 6, 1.2f, 10);
                b(r, "i1", 0, -4.2f, -9.8f, -2.4f, 8.4f, 1.2f, 4.8f);
                b(r, "i2", 0, -2.4f, -9.8f, -4.2f, 4.8f, 1.2f, 8.4f);
                b(r, "l1", 2, -0.4f, -10.1f, -4f, 0.8f, 0.5f, 8);
                b(r, "l2", 2, -4f, -10.1f, -0.4f, 8, 0.5f, 0.8f);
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
            case "beanie" -> {
                b(r, "cap", 0, -4.6f, -9.8f, -4.6f, 9.2f, 3.4f, 9.2f);
                b(r, "rim", 1, -4.9f, -7.4f, -4.9f, 9.8f, 1.5f, 9.8f);
                b(r, "top", 0, -3.4f, -11.2f, -3.4f, 6.8f, 1.6f, 6.8f);
                b(r, "pom", 3, -1.6f, -13.8f, -1.6f, 3.2f, 3.2f, 3.2f);
            }
            case "pirate" -> {
                b(r, "base", 0, -4.8f, -9.6f, -4.8f, 9.6f, 2, 9.6f);
                b(r, "fr", 0, -5.2f, -12.4f, -5.4f, 10.4f, 3.2f, 1.4f);
                b(r, "bk", 0, -5.2f, -12.4f, 4, 10.4f, 3.2f, 1.4f);
                b(r, "l", 0, -5.6f, -12.4f, -4, 1.4f, 3.2f, 8);
                b(r, "rr", 0, 4.2f, -12.4f, -4, 1.4f, 3.2f, 8);
                b(r, "top", 1, -4, -13.2f, -4, 8, 1, 8);
                b(r, "sk", 2, -1.4f, -11.6f, -5.9f, 2.8f, 2.2f, 0.5f);
                b(r, "bn", 2, -2.4f, -10.6f, -5.85f, 4.8f, 0.6f, 0.4f);
            }
            case "viking" -> {
                b(r, "dome", 1, -4.6f, -10.4f, -4.6f, 9.2f, 3, 9.2f);
                b(r, "top", 1, -3.2f, -11.6f, -3.2f, 6.4f, 1.4f, 6.4f);
                b(r, "band", 3, -4.9f, -7.6f, -4.9f, 9.8f, 1.3f, 9.8f);
                b(r, "nose", 1, -0.6f, -7.6f, -5.1f, 1.2f, 4.2f, 0.7f);
                for (int s = -1; s <= 1; s += 2) {
                    String n = s < 0 ? "l" : "r";
                    b(r, "hb" + n, 2, s * 5.0f - 0.9f, -9.6f, -0.9f, 1.8f, 2.4f, 1.8f);
                    b(r, "hm" + n, 2, s * 5.9f - 0.8f, -12.2f, -0.8f, 1.6f, 3f, 1.6f);
                    b(r, "ht" + n, 2, s * 6.5f - 0.5f, -14.8f, -0.5f, 1f, 3f, 1f);
                }
            }
            case "mushroom" -> {
                b(r, "gill", 1, -6, -8.6f, -6, 12, 0.6f, 12);
                b(r, "cap", 0, -6.5f, -11.2f, -6.5f, 13, 2.8f, 13);
                b(r, "cap2", 0, -5, -13.4f, -5, 10, 2.4f, 10);
                b(r, "s1", 2, -3, -13.7f, -2.5f, 2, 0.5f, 2);
                b(r, "s2", 2, 1, -13.7f, 1, 2.6f, 0.5f, 2.6f);
                b(r, "s3", 2, 2, -13.7f, -3.5f, 1.6f, 0.5f, 1.6f);
                b(r, "s4", 2, -6.8f, -10.6f, -1.5f, 0.5f, 1.6f, 2);
                b(r, "s5", 2, -2, -10.6f, -6.8f, 2, 1.6f, 0.5f);
            }
            case "shell" -> {
                b(r, "rim", 1, -5, -0.2f, 1.9f, 10, 1.4f, 2.8f);
                b(r, "sh1", 0, -4.5f, 0.8f, 2.2f, 9, 10.4f, 2);
                b(r, "sh2", 1, -3.5f, 1.6f, 4.1f, 7, 8.6f, 1.3f);
                b(r, "sh3", 3, -0.5f, 1.6f, 5.3f, 1, 8.6f, 0.5f);
                b(r, "sh4", 3, -3.5f, 4.2f, 5.3f, 7, 1, 0.5f);
                b(r, "sh5", 3, -3.5f, 7.6f, 5.3f, 7, 1, 0.5f);
            }
            case "butterfly" -> {
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData w = box(r, s < 0 ? "wl" : "wr", 0, 0, 0, 0, 0, 0, 0, s * 1.5f, 1f, 2.5f, 0, 0, 0);
                    b(w, "u", 0, s > 0 ? 0 : -12, -10, 0.1f, 12, 9.5f, 0.6f);
                    b(w, "d", 2, s > 0 ? 0 : -8.5f, 0.5f, 0.1f, 8.5f, 7, 0.6f);
                    b(w, "pu", 3, s > 0 ? 4 : -8.5f, -7, -0.2f, 4.5f, 4.5f, 0.5f);
                    b(w, "pd", 1, s > 0 ? 3 : -6.5f, 2.5f, -0.2f, 3.5f, 3f, 0.5f);
                }
                b(r, "body", 1, -0.7f, -1, 2.2f, 1.4f, 9, 1.4f);
            }
            case "quiver" -> {
                ModelPartData q = box(r, "q", 1, -1.6f, -4, -1.6f, 3.2f, 13, 3.2f, 2.6f, 4, 3.8f, 0, 0, 0.38f);
                b(q, "band", 3, -1.9f, -1, -1.9f, 3.8f, 1.2f, 3.8f);
                b(q, "a1", 2, -1.1f, -8.2f, -0.6f, 0.8f, 4.4f, 0.8f);
                b(q, "a2", 2, 0.2f, -8.8f, 0.2f, 0.8f, 4.8f, 0.8f);
                b(q, "a3", 2, -0.5f, -8.0f, 0.5f, 0.8f, 4f, 0.8f);
                b(q, "f1", 3, -1.3f, -9.8f, -0.8f, 1.2f, 1.6f, 1.2f);
                b(q, "f2", 3, 0, -10.4f, 0, 1.2f, 1.6f, 1.2f);
                b(q, "f3", 3, -0.7f, -9.6f, 0.3f, 1.2f, 1.6f, 1.2f);
                b(r, "st", 0, -4.3f, 0.8f, 2.1f, 8.6f, 1.1f, 0.6f);
            }
            case "stars" -> {
                for (int k = 0; k < RELICS; k++) {
                    ModelPartData o = box(r, "o" + k, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
                    b(o, "a", 0, -3.2f, -0.6f, -0.6f, 6.4f, 1.2f, 1.2f);
                    b(o, "b", 0, -0.6f, -3.2f, -0.6f, 1.2f, 6.4f, 1.2f);
                    b(o, "c", 0, -0.6f, -0.6f, -3.2f, 1.2f, 1.2f, 6.4f);
                    b(o, "d", 2, -1.2f, -1.2f, -1.2f, 2.4f, 2.4f, 2.4f);
                    box(o, "e", 2, -0.5f, -0.5f, -0.5f, 1f, 1f, 1f, 0, 0, 0, 0.785f, 0.785f, 0);
                }
            }
            case "hearts" -> {
                for (int k = 0; k < RELICS; k++) {
                    ModelPartData o = box(r, "o" + k, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
                    b(o, "lb", 0, -3.5f, -3.4f, -1, 3, 1.4f, 2);
                    b(o, "rb", 0, 0.5f, -3.4f, -1, 3, 1.4f, 2);
                    b(o, "r2", 0, -3.8f, -2f, -1, 7.6f, 2.2f, 2);
                    b(o, "r3", 0, -2.6f, 0.2f, -1, 5.2f, 1.6f, 2);
                    b(o, "r4", 0, -1.5f, 1.8f, -1, 3f, 1.4f, 2);
                    b(o, "r5", 1, -0.7f, 3.2f, -1, 1.4f, 1f, 2);
                    b(o, "hl", 2, -3f, -3f, -1.2f, 1.2f, 1.2f, 0.4f);
                }
            }
            case "petcreeper" -> {
                b(r, "h", 0, -3, -9, -3, 6, 6, 6);
                b(r, "e1", 1, -2.2f, -7.2f, -3.2f, 1.6f, 1.6f, 0.4f);
                b(r, "e2", 1, 0.6f, -7.2f, -3.2f, 1.6f, 1.6f, 0.4f);
                b(r, "m1", 1, -1, -5.6f, -3.2f, 2, 2.4f, 0.4f);
                b(r, "m2", 1, -1.6f, -4.6f, -3.2f, 0.6f, 1.6f, 0.4f);
                b(r, "m3", 1, 1, -4.6f, -3.2f, 0.6f, 1.6f, 0.4f);
                b(r, "b", 0, -2.5f, -3, -2, 5, 7, 4);
                b(r, "f1", 1, -2.5f, 4, -2.5f, 2.4f, 3, 2.2f);
                b(r, "f2", 1, 0.1f, 4, -2.5f, 2.4f, 3, 2.2f);
                b(r, "f3", 1, -2.5f, 4, 0.3f, 2.4f, 3, 2.2f);
                b(r, "f4", 1, 0.1f, 4, 0.3f, 2.4f, 3, 2.2f);
            }
            case "petghast" -> {
                b(r, "b", 2, -5, -5, -5, 10, 10, 10);
                b(r, "e1", 1, -3.6f, -1, -5.2f, 2.6f, 3.2f, 0.4f);
                b(r, "e2", 1, 1, -1, -5.2f, 2.6f, 3.2f, 0.4f);
                b(r, "m", 1, -1, 2.6f, -5.2f, 2, 1.4f, 0.4f);
                b(r, "t1", 0, -4.2f, 5, -4.2f, 1.6f, 5, 1.6f);
                b(r, "t2", 0, 2.6f, 5, -4.2f, 1.6f, 5, 1.6f);
                b(r, "t3", 0, -4.2f, 5, 2.6f, 1.6f, 5, 1.6f);
                b(r, "t4", 0, 2.6f, 5, 2.6f, 1.6f, 5, 1.6f);
                b(r, "t5", 0, -0.8f, 5, -0.8f, 1.6f, 6, 1.6f);
            }
            case "petdragon" -> {
                b(r, "b", 0, -2.5f, -2, -4, 5, 4, 9);
                b(r, "h", 0, -2, -2.6f, -8.5f, 4, 3.6f, 4.5f);
                b(r, "sn", 1, -1.2f, -1.2f, -11, 2.4f, 1.6f, 2.6f);
                b(r, "hl", 3, -1.9f, -4.4f, -6.5f, 0.8f, 1.8f, 0.8f);
                b(r, "hr", 3, 1.1f, -4.4f, -6.5f, 0.8f, 1.8f, 0.8f);
                b(r, "ey", 3, -1.5f, -1.5f, -8.8f, 0.8f, 0.8f, 0.4f);
                b(r, "t1", 0, -1.2f, -1.2f, 5, 2.4f, 2.4f, 4);
                b(r, "t2", 1, -0.8f, -0.8f, 9, 1.6f, 1.6f, 3.5f);
                b(r, "sp", 3, -0.4f, -3.2f, -2, 0.8f, 1.2f, 6);
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData w = box(r, s < 0 ? "wl" : "wr", 0, 0, 0, 0, 0, 0, 0, s * 2.4f, -2f, -1f, 0, 0, 0);
                    b(w, "a", 0, s > 0 ? 0 : -9, -0.5f, 0, 9, 1, 1);
                    b(w, "m", 1, s > 0 ? 0.5f : -8.5f, -0.2f, 0.4f, 8, 0.4f, 5.5f);
                }
            }
            case "petender" -> {
                b(r, "l1", 1, -1.6f, -8, -0.6f, 1.2f, 8, 1.2f);
                b(r, "l2", 1, 0.4f, -8, -0.6f, 1.2f, 8, 1.2f);
                b(r, "t", 1, -2.2f, -13, -1.2f, 4.4f, 5, 2.4f);
                b(r, "a1", 1, -3.4f, -13, -0.6f, 1.2f, 8, 1.2f);
                b(r, "a2", 1, 2.2f, -13, -0.6f, 1.2f, 8, 1.2f);
                b(r, "h", 1, -2.4f, -17.6f, -2.4f, 4.8f, 4.8f, 4.8f);
                b(r, "e1", 3, -2f, -15.8f, -2.6f, 1.6f, 0.8f, 0.3f);
                b(r, "e2", 3, 0.4f, -15.8f, -2.6f, 1.6f, 0.8f, 0.3f);
            }
            case "petslime" -> {
                b(r, "b", 0, -3, -5, -3, 6, 5, 6);
                b(r, "i", 2, -1.8f, -4.2f, -1.8f, 3.6f, 3.6f, 3.6f);
                b(r, "e1", 1, -2.4f, -3.6f, -3.1f, 1.3f, 1.3f, 0.3f);
                b(r, "e2", 1, 1.1f, -3.6f, -3.1f, 1.3f, 1.3f, 0.3f);
                b(r, "m", 1, -0.5f, -1.8f, -3.1f, 1, 0.6f, 0.3f);
            }
            case "petbee" -> {
                b(r, "b", 0, -2.5f, -4, -3.5f, 5, 5, 7);
                b(r, "s1", 1, -2.7f, -4.1f, -1.8f, 5.4f, 5.2f, 1.3f);
                b(r, "s2", 1, -2.7f, -4.1f, 0.8f, 5.4f, 5.2f, 1.3f);
                b(r, "st", 1, -0.5f, -1.5f, 3.5f, 1, 1, 1.6f);
                b(r, "e1", 1, -2.7f, -3f, -3.7f, 1.4f, 1.6f, 0.4f);
                b(r, "e2", 1, 1.3f, -3f, -3.7f, 1.4f, 1.6f, 0.4f);
                b(r, "an1", 1, -1.6f, -5.5f, -3.4f, 0.5f, 1.8f, 0.5f);
                b(r, "an2", 1, 1.1f, -5.5f, -3.4f, 0.5f, 1.8f, 0.5f);
                for (int s = -1; s <= 1; s += 2) {
                    ModelPartData w = box(r, s < 0 ? "wl" : "wr", 0, 0, 0, 0, 0, 0, 0, s * 1.5f, -4f, -0.5f, 0, 0, 0);
                    b(w, "m", 2, s > 0 ? 0 : -5, -0.2f, 0, 5, 0.4f, 3);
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
                    int al = ALL[i].id.equals("glass") ? (zone == 0 || zone == 2 ? 120 : 230) : 255;
                    img.setColorArgb(x, y, (al << 24) | shade(z[zone], n));
                }
            }
            var tm = MinecraftClient.getInstance().getTextureManager();
            try { tm.destroyTexture(ID[i]); } catch (Throwable ignored) {}
            tm.registerTexture(ID[i], (AbstractTexture) Extra4.makeTexture(img));
        } catch (Throwable ignored) {}
    }

    /** Kanatlar: tam parlaklıkta çizilir (karanlıkta da parlar). */
    static final java.util.Set<String> WINGS = java.util.Set.of("angel", "dragon", "butterfly", "demon", "glass");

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
        if (ALL[i].cat == 3) {
            try {
                float bob = (float) Math.sin(sec * 2.2) * 1.6f;
                root.setOrigin(-11f + (float) Math.sin(sec * 0.8) * 1.2f, -1f + bob, (float) Math.sin(sec * 0.9) * 2f);
                root.yaw = (float) Math.sin(sec * 0.7) * 0.45f;
                float flap = (float) Math.sin(sec * 18);
                if (id.equals("petdragon")) {
                    root.getChild("wl").roll = 0.2f + flap * 0.5f;
                    root.getChild("wr").roll = -0.2f - flap * 0.5f;
                }
                if (id.equals("petbee")) {
                    root.getChild("wl").roll = 0.3f + flap * 0.6f;
                    root.getChild("wr").roll = -0.3f - flap * 0.6f;
                }
                if (id.equals("petslime")) root.yScale = 1f + 0.12f * (float) Math.sin(sec * 3.2);
                if (id.equals("petghast")) root.pitch = (float) Math.sin(sec * 1.3) * 0.08f;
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
        if (WINGS.contains(id)) {
            float a = (id.equals("angel") || id.equals("glass") ? 0.45f : 0.55f) + 0.13f * (float) Math.sin(sec * (id.equals("angel") || id.equals("glass") ? 2.4 : 1.8));
            float lift = 0.28f + 0.06f * (float) Math.sin(sec * (id.equals("angel") || id.equals("glass") ? 2.4 : 1.8) + 0.8);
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
            boolean glass = ALL[i].id.equals("glass");
            boolean glow = WINGS.contains(ALL[i].id);
            q.getBatchingQueue(0).submitModelPart(root, m, glass ? RenderLayers.entityTranslucentEmissive(ID[i]) : RenderLayers.entityCutoutNoCull(ID[i]),
                    glow ? 0xF000F0 : light, OverlayTexture.DEFAULT_UV, null);
            m.pop();
        }
    }


    // ================= Kart ikonları (3B, yazılımla çizilip dokuya önbelleğe alınır) =================
    private static final java.util.Map<Integer, Identifier> ICONS = new java.util.HashMap<>();
    private static final java.util.Set<Integer> BAD = new java.util.HashSet<>();

    /** Gerçek model küplerinden izometrik, gölgelendirmeli ikon çizer. Başarısızsa false döner (2B ikon kullanılır). */
    static boolean icon3d(DrawContext c, int idx, int x, int y, int size, int colorIdx) {
        try {
            int col = Math.max(1, colorIdx);
            int key = idx * 16 + col;
            if (BAD.contains(key)) return false;
            Identifier id = ICONS.get(key);
            if (id == null) {
                id = makeIcon(idx, col, key);
                if (id == null) { BAD.add(key); return false; }
                ICONS.put(key, id);
            }
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(x, y);
            float sc = size / 64f;
            m.scale(sc, sc);
            c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, 0, 0, 0f, 0f, 64, 64, 64, 64);
            m.popMatrix();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Identifier makeIcon(int idx, int col, int key) {
        try {
            if (PARTS[idx] == null) PARTS[idx] = build(idx);
            ModelPart root = PARTS[idx];
            animate(idx, root, 1.3);
            var zm = ZM.get(idx);
            int main = COL[col - 1];
            int[] zc = {main, shade(main, 62), shade(main, 150), ACC.getOrDefault(ALL[idx].id, GOLD)};
            final double yaw = -0.62, pit = 0.5;
            final double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pit), sp = Math.sin(pit);
            java.util.List<float[]> cubes = new java.util.ArrayList<>();
            root.forEachCuboid(new MatrixStack(), (entry, path, index, cb) -> {
                org.joml.Matrix4f mat = entry.getPositionMatrix();
                String nm = path.substring(path.lastIndexOf('/') + 1);
                Integer zn = zm == null ? null : zm.get(nm);
                float[] o = new float[25];
                o[24] = zn == null ? 0 : zn;
                for (int i = 0; i < 8; i++) {
                    float px = (i & 1) == 0 ? cb.minX : cb.maxX, py = (i & 2) == 0 ? cb.minY : cb.maxY, pz = (i & 4) == 0 ? cb.minZ : cb.maxZ;
                    var v = mat.transformPosition(new org.joml.Vector3f(px / 16f, py / 16f, pz / 16f));
                    double xr = v.x * cy - v.z * sy, zr = v.x * sy + v.z * cy;
                    o[i * 3] = (float) xr;
                    o[i * 3 + 1] = (float) (v.y * cp - zr * sp);
                    o[i * 3 + 2] = (float) (v.y * sp + zr * cp);
                }
                cubes.add(o);
            });
            if (cubes.isEmpty()) return null;
            float minx = 1e9f, maxx = -1e9f, miny = 1e9f, maxy = -1e9f;
            for (float[] o : cubes) for (int i = 0; i < 8; i++) {
                minx = Math.min(minx, o[i * 3]); maxx = Math.max(maxx, o[i * 3]);
                miny = Math.min(miny, o[i * 3 + 1]); maxy = Math.max(maxy, o[i * 3 + 1]);
            }
            float scale = 54f / Math.max(0.0001f, Math.max(maxx - minx, maxy - miny));
            float offx = 32 - (minx + maxx) / 2 * scale, offy = 32 - (miny + maxy) / 2 * scale;
            int[] px = new int[64 * 64];
            float[] zb = new float[64 * 64];
            java.util.Arrays.fill(zb, 1e9f);
            double[] L = {-0.35, -0.65, -0.68};
            double ln = Math.sqrt(L[0] * L[0] + L[1] * L[1] + L[2] * L[2]);
            for (float[] o : cubes) {
                float bcx = 0, bcy = 0, bcz = 0;
                for (int i = 0; i < 8; i++) { bcx += o[i * 3] / 8; bcy += o[i * 3 + 1] / 8; bcz += o[i * 3 + 2] / 8; }
                int base = zc[(int) o[24]];
                for (int a = 0; a < 3; a++) {
                    int b1 = (a + 1) % 3, b2 = (a + 2) % 3;
                    for (int sgn = 0; sgn < 2; sgn++) {
                        int[] q = new int[4];
                        int[][] pq = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
                        float fcx = 0, fcy = 0, fcz = 0;
                        for (int k = 0; k < 4; k++) {
                            q[k] = (sgn << a) | (pq[k][0] << b1) | (pq[k][1] << b2);
                            fcx += o[q[k] * 3] / 4; fcy += o[q[k] * 3 + 1] / 4; fcz += o[q[k] * 3 + 2] / 4;
                        }
                        double nx = fcx - bcx, ny = fcy - bcy, nz = fcz - bcz, nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
                        if (nl < 1e-6) continue;
                        nx /= nl; ny /= nl; nz /= nl;
                        if (nz >= -0.02) continue;
                        double lit = Math.max(0, (nx * L[0] + ny * L[1] + nz * L[2]) / ln);
                        int rgb = shade(base, (int) (52 + 62 * lit));
                        tri(px, zb, o, q[0], q[1], q[2], scale, offx, offy, rgb);
                        tri(px, zb, o, q[0], q[2], q[3], scale, offx, offy, rgb);
                    }
                }
            }
            int[] out = px.clone();
            for (int yy = 0; yy < 64; yy++) for (int xx = 0; xx < 64; xx++) {
                if (px[yy * 64 + xx] != 0) continue;
                boolean edge = false;
                for (int dy = -1; dy <= 1 && !edge; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int nx2 = xx + dx, ny2 = yy + dy;
                    if (nx2 >= 0 && ny2 >= 0 && nx2 < 64 && ny2 < 64 && px[ny2 * 64 + nx2] != 0) { edge = true; break; }
                }
                if (edge) out[yy * 64 + xx] = 0x88000000;
            }
            NativeImage img = new NativeImage(64, 64, true);
            for (int yy = 0; yy < 64; yy++) for (int xx = 0; xx < 64; xx++) img.setColorArgb(xx, yy, out[yy * 64 + xx]);
            Identifier id = Identifier.of("hudmod", "icon3d_" + key);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, (AbstractTexture) Extra4.makeTexture(img));
            return id;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void tri(int[] px, float[] zb, float[] o, int i0, int i1, int i2, float sc, float ox, float oy, int rgb) {
        float x0 = o[i0 * 3] * sc + ox, y0 = o[i0 * 3 + 1] * sc + oy, z0 = o[i0 * 3 + 2];
        float x1 = o[i1 * 3] * sc + ox, y1 = o[i1 * 3 + 1] * sc + oy, z1 = o[i1 * 3 + 2];
        float x2 = o[i2 * 3] * sc + ox, y2 = o[i2 * 3 + 1] * sc + oy, z2 = o[i2 * 3 + 2];
        int minx = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2)))), maxx = Math.min(63, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
        int miny = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2)))), maxy = Math.min(63, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));
        float den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2);
        if (Math.abs(den) < 1e-6f) return;
        for (int yy = miny; yy <= maxy; yy++) for (int xx = minx; xx <= maxx; xx++) {
            float fx = xx + 0.5f, fy = yy + 0.5f;
            float a = ((y1 - y2) * (fx - x2) + (x2 - x1) * (fy - y2)) / den;
            float b = ((y2 - y0) * (fx - x2) + (x0 - x2) * (fy - y2)) / den;
            float cc = 1 - a - b;
            if (a < -0.02f || b < -0.02f || cc < -0.02f) continue;
            float z = a * z0 + b * z1 + cc * z2;
            int k = yy * 64 + xx;
            if (z < zb[k]) { zb[k] = z; px[k] = 0xFF000000 | rgb; }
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
