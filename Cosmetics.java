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

    /** cat 0 = başlık, 1 = sırt. */
    record C(String id, String name, int cat) {}

    static final C[] ALL = {
            new C("witch", "Cadı Şapkası", 0), new C("topper", "Silindir Şapka", 0),
            new C("crown", "Taç", 0), new C("horns", "Boynuzlar", 0),
            new C("halo", "Halo", 0), new C("catears", "Kedi Kulakları", 0),
            new C("angel", "Melek Kanadı", 1), new C("dragon", "Ejderha Kanadı", 1),
            new C("backpack", "Sırt Çantası", 1)};

    /** Her kozmetiğin varsayılan rengi (1 tabanlı palet indeksi). */
    static final int[] DEF = {5, 6, 4, 1, 4, 7, 7, 1, 3};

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
                b(r, "f", 3, -5, -12, -5, 10, 1, 1);
                b(r, "bk", 3, -5, -12, 4, 10, 1, 1);
                b(r, "l", 3, -5, -12, -4, 1, 1, 8);
                b(r, "rr", 3, 4, -12, -4, 1, 1, 8);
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
            int[] z = {main, shade(main, 62), shade(main, 150), GOLD};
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
            case "halo" -> r = new int[][]{{3, 5, 10, 1, 3}, {3, 10, 10, 1, 3}, {2, 6, 1, 4, 3}, {13, 6, 1, 4, 3}, {6, 12, 4, 3, 0}};
            case "catears" -> r = new int[][]{{2, 5, 4, 6, 0}, {3, 3, 2, 2, 0}, {3, 7, 2, 3, 2}, {10, 5, 4, 6, 0}, {11, 3, 2, 2, 0}, {11, 7, 2, 3, 2}, {4, 11, 8, 3, 0}};
            case "angel" -> r = new int[][]{{1, 4, 6, 2, 2}, {2, 7, 5, 2, 0}, {3, 10, 4, 2, 2}, {9, 4, 6, 2, 2}, {9, 7, 5, 2, 0}, {9, 10, 4, 2, 2}, {7, 4, 2, 8, 1}};
            case "dragon" -> r = new int[][]{{1, 3, 6, 1, 0}, {3, 4, 3, 6, 1}, {6, 3, 1, 2, 0}, {5, 5, 1, 2, 0}, {4, 7, 1, 2, 0}, {3, 9, 1, 2, 0}, {9, 3, 6, 1, 0}, {10, 4, 3, 6, 1}, {9, 3, 1, 2, 0}, {10, 5, 1, 2, 0}, {11, 7, 1, 2, 0}, {12, 9, 1, 2, 0}};
            default -> r = new int[][]{{4, 3, 8, 10, 0}, {4, 3, 8, 3, 1}, {5, 3, 1, 10, 3}, {10, 3, 1, 10, 3}, {7, 7, 2, 2, 3}};
        }
        for (int[] q : r) c.fill(x + q[0] * s, y + q[1] * s, x + (q[0] + q[2]) * s, y + (q[1] + q[3]) * s, pal[q[4]]);
    }
}
