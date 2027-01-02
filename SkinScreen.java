package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Locker tarzı Skin & Pelerin ekranı: sol kategori, arama/sıralama, kart ızgarası, sağda dönen büyük önizleme. Sadece kendi ekranında uygulanır. */
public class SkinScreen extends Screen {
    private static final int TEXT = 0xFFE9EBF0, DIM = 0xFF858B99, HEAD = 30, FOOT = 28, CW = 54, CH = 72, GAP = 6;
    private static final String[] CATS = {"Skinler", "Pelerinler", "Başlık", "Sırt", "Çevre", "Favoriler", "Kombinler", "Petler", "Efektler", "Dönüşümler"};
    private static final String[] FILTERS = {"Hepsi", "Hazır", "Benim"};

    /** Izgaradaki bir kart. type 0 = skin, 1 = pelerin, 2 = kozmetik; idx 0 = "kapalı". */
    private record Row(int type, int idx, Extra4.Entry e, String label) {}

    /** Kayıtlı kombin: skin/pelerin dosya adı, kol modeli ve kozmetik değerleri. */
    private record Outfit(String name, String skin, String cape, int model, int[] cos) {}
    private static final List<Outfit> outfits = new ArrayList<>();
    private static boolean outfitsLoaded;

    private static Path outfitFile() { return Extra4.dir("").resolve("outfits.txt"); }

    private static void loadOutfits() {
        if (outfitsLoaded) return;
        outfitsLoaded = true;
        try {
            var f = outfitFile();
            if (!java.nio.file.Files.exists(f)) return;
            for (String ln : java.nio.file.Files.readAllLines(f)) {
                String[] p = ln.split("\t", -1);
                if (p.length < 5) continue;
                int[] cv = new int[Cosmetics.S.length];
                String[] vs = p[4].split(",");
                for (int i = 0; i < cv.length && i < vs.length; i++) {
                    try { cv[i] = Integer.parseInt(vs[i].trim()); } catch (Exception ignored) {}
                }
                outfits.add(new Outfit(p[0], p[1], p[2], Integer.parseInt(p[3].trim()), cv));
            }
        } catch (Throwable ignored) {
        }
    }

    private static void saveOutfits() {
        try {
            StringBuilder sb = new StringBuilder();
            for (Outfit o : outfits) {
                sb.append(o.name.replace('\t', ' ')).append('\t').append(o.skin).append('\t').append(o.cape).append('\t').append(o.model).append('\t');
                for (int i = 0; i < o.cos.length; i++) sb.append(i == 0 ? "" : ",").append(o.cos[i]);
                sb.append('\n');
            }
            java.nio.file.Files.writeString(outfitFile(), sb.toString());
        } catch (Throwable ignored) {
        }
    }

    private Outfit currentOutfit(String name) {
        var m = mod();
        var se = entry(0, m.sSkin.value);
        var ce = entry(1, m.sCape.value);
        int[] cv = new int[Cosmetics.S.length];
        for (int i = 0; i < cv.length; i++) cv[i] = Cosmetics.S[i].value;
        return new Outfit(name, se == null ? "" : se.label, ce == null ? "" : ce.label, m.sModel.value, cv);
    }

    private boolean outfitWorn(Outfit o) {
        var m = mod();
        var se = entry(0, m.sSkin.value);
        var ce = entry(1, m.sCape.value);
        if (!o.skin.equals(se == null ? "" : se.label) || !o.cape.equals(ce == null ? "" : ce.label)) return false;
        for (int i = 0; i < o.cos.length && i < Cosmetics.S.length; i++) if (Cosmetics.S[i].value != o.cos[i]) return false;
        return true;
    }

    private void applyOutfit(Outfit o) {
        var m = mod();
        int si = 0, ci = 0;
        for (int i = 0; i < m.files.size(); i++) if (m.files.get(i).label.equals(o.skin)) si = i + 1;
        for (int i = 0; i < m.capes.size(); i++) if (m.capes.get(i).label.equals(o.cape)) ci = i + 1;
        m.sSkin.value = si;
        m.sCape.value = ci;
        m.sModel.value = Math.max(0, Math.min(m.sModel.max, o.model));
        for (int i = 0; i < Cosmetics.S.length; i++) Cosmetics.S[i].value = i < o.cos.length ? o.cos[i] : 0;
        m.enabled = true;
        m.applyNow(MinecraftClient.getInstance());
        Profiles.save();
        note = "Kombin giyildi: " + o.name;
    }

    private final Screen parent;
    private TextFieldWidget search;
    private int px, py, pw, ph, sideW, prevW, gx, gy, gw, gh;
    private int cat, filter, scroll, focusType, focusIdx, colorSel = 1;
    private boolean sortAz;
    private String note = "", sig = "";
    private final List<Row> rows = new ArrayList<>();
    private static final Set<String> favs = new HashSet<>();
    private static boolean favsLoaded;
    /** Küçük resim önbelleği: en fazla 80 kayıt. */
    private final Map<String, BufferedImage> cache = new LinkedHashMap<>(96, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> e) { return size() > 80; }
    };

    public SkinScreen(Screen parent) {
        super(Text.literal("Skin"));
        this.parent = parent;
    }

    private Extra4.SkinChanger mod() { return Extra4.skin; }

    @Override
    protected void init() {
        var m = mod();
        loadFavs();
        loadOutfits();
        search = new TextFieldWidget(textRenderer, 0, 0, 92, 14, Text.literal(""));
        search.setMaxLength(16);
        addDrawableChild(search);
        if (m == null) return;
        m.rescan();
        focusType = m.sSkin.value == 0 && m.sCape.value > 0 ? 1 : 0;
        focusIdx = focusType == 0 ? m.sSkin.value : m.sCape.value;
        sig = "";
        openAt = System.currentTimeMillis();
    }

    // ---------- favoriler ----------
    private static Path favFile() { return Extra4.dir("").resolve("favs.txt"); }

    private static void loadFavs() {
        if (favsLoaded) return;
        favsLoaded = true;
        try {
            Path p = favFile();
            if (Files.exists(p)) for (String l : Files.readAllLines(p)) if (!l.isBlank()) favs.add(l.trim());
        } catch (Throwable ignored) {}
    }

    private static void saveFavs() {
        try {
            Files.createDirectories(favFile().getParent());
            Files.write(favFile(), new ArrayList<>(favs));
        } catch (Throwable ignored) {}
    }

    private static String favKey(Row r) { return (r.type == 0 ? "s:" : r.type == 1 ? "c:" : "k:") + r.label; }

    // ---------- veri ----------
    private void rebuild() {
        var m = mod();
        String q = search == null ? "" : search.getText().trim().toLowerCase();
        String s = cat + "|" + Cosmetics.sig() + "|" + q + "|" + sortAz + "|" + filter + "|" + m.files.size() + "|" + m.capes.size() + "|" + favs.size() + "|" + outfits.size();
        if (s.equals(sig)) return;
        sig = s;
        scroll = 0;
        if (cat != lastCat) { lastCat = cat; openAt = System.currentTimeMillis(); }
        rows.clear();
        List<Row> all = new ArrayList<>();
        if (cat == 0 || cat == 5) for (int i = 0; i < m.files.size(); i++) all.add(new Row(0, i + 1, m.files.get(i), m.files.get(i).label));
        if (cat == 1 || cat == 5) for (int i = 0; i < m.capes.size(); i++) all.add(new Row(1, i + 1, m.capes.get(i), m.capes.get(i).label));
        if (cat == 6) {
            rows.add(new Row(4, 0, null, "Kaydet"));
            for (int i = 0; i < outfits.size(); i++) rows.add(new Row(3, i + 1, null, outfits.get(i).name));
            return;
        }
        if (cat == 8 || cat == 9) {
            if (cat == 8) {
                for (int k = 0; k < 3; k++)
                    for (int st = 0; st < Extra12.FX_STY[k].length; st++)
                        if (q.isEmpty() || Extra12.FX_STY[k][st].toLowerCase().contains(q) || Extra12.FX_KIND[k].toLowerCase().contains(q))
                            rows.add(new Row(5, k * 100 + st + 1, null, Extra12.FX_STY[k][st]));
            } else {
                for (int i = 0; i < Cosmetics.TFN.length; i++)
                    if (q.isEmpty() || Cosmetics.TFN[i].toLowerCase().contains(q)) rows.add(new Row(6, i, null, Cosmetics.TFN[i]));
            }
            return;
        }
        if (cat == 7) for (int i = 0; i < Cosmetics.ALL.length; i++) if (Cosmetics.ALL[i].cat() == 3) all.add(new Row(2, i + 1, null, Cosmetics.ALL[i].name()));
        if (cat >= 2 && cat <= 5) for (int i = 0; i < Cosmetics.ALL.length; i++) if (cat == 5 || Cosmetics.ALL[i].cat() == cat - 2) all.add(new Row(2, i + 1, null, Cosmetics.ALL[i].name()));
        List<Row> out = new ArrayList<>();
        for (Row r : all) {
            if (!q.isEmpty() && !r.label.toLowerCase().contains(q)) continue;
            if (r.type != 2 && filter == 1 && !r.e.preset()) continue;
            if (r.type != 2 && filter == 2 && r.e.preset()) continue;
            if (cat == 5 && !favs.contains(favKey(r))) continue;
            out.add(r);
        }
        if (sortAz) out.sort((a, b) -> a.label.compareToIgnoreCase(b.label));
        if (cat == 0 && q.isEmpty() && filter == 0) rows.add(new Row(0, 0, null, "Kapalı"));
        if (cat == 1 && q.isEmpty() && filter == 0) rows.add(new Row(1, 0, null, "Kapalı"));
        rows.addAll(out);
    }

    private BufferedImage img(Extra4.Entry e, boolean cape) {
        if (e == null) return null;
        String k = e.key();
        if (cache.containsKey(k)) return cache.get(k);
        BufferedImage im = null;
        try { im = ImageIO.read(new ByteArrayInputStream(e.bytes())); } catch (Throwable ignored) {}
        if (im != null) {
            if (cape) {
                int w = im.getWidth();
                if (w >= 64 && w % 64 == 0 && im.getHeight() * 2 == w) {
                    int f = w / 64;
                    BufferedImage small = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
                    for (int yy = 0; yy < 32; yy++) for (int xx = 0; xx < 64; xx++) small.setRGB(xx, yy, im.getRGB(xx * f + f / 2, yy * f + f / 2));
                    im = small;
                } else im = null;
            } else if (im.getWidth() != 64 || im.getHeight() != 64) im = null;
        }
        cache.put(k, im);
        return im;
    }

    private Extra4.Entry entry(int type, int idx) {
        var m = mod();
        if (idx <= 0 || type == 2) return null;
        List<Extra4.Entry> l = type == 0 ? m.files : m.capes;
        return idx <= l.size() ? l.get(idx - 1) : null;
    }

    private boolean equipped(int type, int idx) {
        var m = mod();
        if (type == 4) return false;
        if (type == 5) return Extra12.fxOn(idx / 100, idx % 100 - 1);
        if (type == 6) return Cosmetics.TF.value == idx;
        if (type == 3) return idx > 0 && idx <= outfits.size() && outfitWorn(outfits.get(idx - 1));
        if (type == 2) return idx > 0 && Cosmetics.S[idx - 1].value > 0;
        return (type == 0 ? m.sSkin.value : m.sCape.value) == idx;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override
    public void removed() { Cosmetics.previewIdx = 0; }

    @Override
    public void close() {
        Cosmetics.previewIdx = 0;
        Profiles.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    private int catStep() { return ph >= 300 ? 26 : ph >= 260 ? 23 : 21; }

    private void layout() {
        pw = Math.min(width - 16, 520);
        ph = Math.min(height - 16, 300);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        sideW = pw < 400 ? 64 : 84;
        prevW = pw < 400 ? 100 : 132;
        gx = px + 8 + sideW + 6;
        gy = py + HEAD + 4;
        gw = pw - 16 - sideW - prevW - 12;
        gh = ph - HEAD - FOOT - 8;
    }

    private int cols() { return Math.max(1, (gw + GAP) / (CW + GAP)); }

    // ---------- çizim ----------
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        layout();
        var m = mod();
        c.fill(0, 0, width, height, MenuBg.own(c, width, height) ? 0x70000000 : 0xB0000000);
        int gacc = Mods.accent() & 0xFFFFFF;
        float pulse = 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 700.0);
        for (int k = 5; k >= 1; k--) Gfx.rrect(c, px - k * 2, py - k * 2, pw + k * 4, ph + k * 4, gacc | ((int) ((0x06 + (6 - k) * 0x02) * pulse) << 24), true);
        Gfx.rrect(c, px - 1, py - 1, pw + 2, ph + 3, 0x30000000, true);
        Gfx.rrect(c, px, py, pw, ph, 0xFF000000 | Theme.panel(), true);
        Gfx.vgrad(c, px + 1, py + 1, pw - 2, HEAD + 6, Anim.mix(0xFF000000 | Theme.panel(), 0xFFFFFFFF, 0.07f), 0xFF000000 | Theme.panel());
        Gfx.border(c, px, py, pw, ph, 0xFF000000 | Theme.line());
        int acc = 0xFF000000 | Mods.accent();
        Gfx.rrect(c, px + 12, py + 10, 2, 11, acc, false);
        Ui.bold(c, textRenderer, "Dolap", px + 19, py + 11, TEXT);
        c.fill(px + 8, py + HEAD - 3, px + pw - 8, py + HEAD - 2, (acc & 0xFFFFFF) | 0x55000000);
        if (m == null) return;
        rebuild();

        // üst çubuk: arama, sıralama, filtre
        int tx = px + pw - 8;
        tx -= 56;
        small(c, mx, my, tx, py + 8, 56, FILTERS[filter]);
        tx -= 34;
        small(c, mx, my, tx, py + 8, 30, sortAz ? "A-Z" : "Sıra");
        tx -= 98;
        search.setX(tx);
        search.setY(py + 8);
        search.render(c, mx, my, delta);
        if (search.getText().isEmpty() && !search.isFocused()) Ui.text(c, textRenderer, "Ara...", tx + 5, py + 11, DIM, false);

        // sol kategoriler
        int sy = gy;
        for (int i = 0; i < CATS.length; i++) {
            boolean sel = i == cat, hov = Gfx.in(mx, my, px + 8, sy, sideW, 22);
            int bg = sel ? Anim.mix(0xFF000000 | Theme.card(), acc, 0.30f) : hov ? Anim.mix(0xFF000000 | Theme.card(), 0xFFFFFFFF, 0.08f) : 0xFF000000 | Theme.card();
            Gfx.rrect(c, px + 8, sy, sideW, 22, bg, true);
            if (sel) Gfx.rrect(c, px + 8, sy + 4, 2, 14, acc, false);
            Ui.text(c, textRenderer, CATS[i], px + 15, sy + 7, sel ? TEXT : DIM, false);
            int worn = i == 0 ? (m.sSkin.value > 0 ? 1 : 0) : i == 1 ? (m.sCape.value > 0 ? 1 : 0) : 0;
            if (i >= 2 && i <= 4) for (int k = 0; k < Cosmetics.ALL.length; k++) if (Cosmetics.ALL[k].cat() == i - 2 && Cosmetics.S[k].value > 0) worn++;
            if (i == 7) for (int k = 0; k < Cosmetics.ALL.length; k++) if (Cosmetics.ALL[k].cat() == 3 && Cosmetics.S[k].value > 0) worn++;
            if (worn > 0) {
                Gfx.rrect(c, px + 8 + sideW - 14, sy + 7, 8, 8, 0xFF3DDC84, true);
                Ui.center(c, textRenderer, String.valueOf(worn), px + 8 + sideW - 10, sy + 7, 0xFF08210F, false);
            }
            sy += catStep();
        }
        if (ph >= 270) {
        Ui.text(c, textRenderer, m.files.size() + " skin", px + 10, py + ph - FOOT - 22, 0xFF5A6070, false);
        Ui.text(c, textRenderer, m.capes.size() + " pelerin", px + 10, py + ph - FOOT - 12, 0xFF5A6070, false);
        }

        // ızgara
        Gfx.rrect(c, gx - 2, gy - 2, gw + 4, gh + 4, Anim.mix(0xFF000000 | Theme.panel(), 0xFF000000, 0.25f), true);
        int cols = cols();
        int total = (rows.size() + cols - 1) / cols * (CH + GAP);
        scroll = Math.max(0, Math.min(Math.max(0, total - gh), scroll));
        c.enableScissor(gx, gy, gx + gw, gy + gh);
        for (int i = 0; i < rows.size(); i++) {
            int x = gx + (i % cols) * (CW + GAP), y = gy + (i / cols) * (CH + GAP) - scroll;
            if (y + CH < gy || y > gy + gh) continue;
            float e = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - openAt - i * 22L) / 200f));
            e = 1f - (1f - e) * (1f - e) * (1f - e);
            if (e <= 0f) continue;
            card(c, mx, my, rows.get(i), x, y + Math.round((1f - e) * 10f), acc, i);
        }
        if (rows.isEmpty()) Ui.center(c, textRenderer, cat == 5 ? "Henüz favori yok (kalbe tıkla)" : "Sonuç yok", gx + gw / 2, gy + gh / 2 - 4, DIM, false);
        c.disableScissor();
        if (total > gh) {
            int bh = Math.max(14, gh * gh / total);
            int by = gy + (gh - bh) * scroll / Math.max(1, total - gh);
            c.fill(gx + gw + 1, by, gx + gw + 3, by + bh, 0x60FFFFFF);
        }

        preview(c, mx, my, acc);

        // alt çubuk
        int fy = py + ph - FOOT + 4;
        String[] mt = {"Kol: Otomatik", "Kol: Slim", "Kol: Klasik"};
        btn(c, mx, my, px + 8, fy, 90, mt[m.sModel.value]);
        btn(c, mx, my, px + 102, fy, 56, "Yenile");
        btn(c, mx, my, px + 162, fy, 62, "Rastgele");
        btn(c, mx, my, px + 228, fy, 58, "Temizle");
        btn(c, mx, my, px + pw - 8 - 62, fy, 62, "Geri");
        String info = note.isEmpty() ? "sadece sen görürsün · klasör: gdfclient" : note;
        int ix = px + 292;
        Ui.text(c, textRenderer, Ui.fit(textRenderer, info, Math.max(30, pw - 292 - 78)), ix, fy + 5, DIM, false);
    }

    private long openAt = System.currentTimeMillis();
    private int lastCat = -1;
    private final float[] hv = new float[512];

    private void card(DrawContext c, int mx, int my, Row r, int x, int y, int acc, int ci) {
        boolean eq = equipped(r.type, r.idx), foc = r.type == focusType && r.idx == focusIdx;
        boolean hov = Gfx.in(mx, my, x, y, CW, CH) && Gfx.in(mx, my, gx, gy, gw, gh);
        int hi = Math.min(hv.length - 1, ci);
        hv[hi] += ((hov ? 1f : 0f) - hv[hi]) * 0.3f;
        y -= Math.round(hv[hi] * 2f);
        int base = 0xFF000000 | Theme.card();
        if (foc) {
            Gfx.rrect(c, x - 2, y - 2, CW + 4, CH + 4, (acc & 0xFFFFFF) | 0x30000000, true);
            Gfx.rrect(c, x - 1, y - 1, CW + 2, CH + 2, (acc & 0xFFFFFF) | 0x55000000, true);
        }
        Gfx.rrect(c, x, y, CW, CH, base, true);
        int topc = hov ? Anim.mix(base, 0xFFFFFFFF, 0.16f) : foc ? Anim.mix(base, acc, 0.30f) : Anim.mix(base, 0xFFFFFFFF, 0.05f);
        Gfx.vgrad(c, x + 1, y + 1, CW - 2, CH - 2, topc, Anim.mix(base, 0xFF000000, 0.28f));
        Gfx.border(c, x, y, CW, CH, foc ? acc : eq ? Anim.mix(base, acc, 0.6f) : 0xFF000000 | Theme.line());
        int tcx = x + CW / 2;
        if (r.type == 5) {
            int kind = r.idx / 100, st = r.idx % 100 - 1;
            int kc = kind == 0 ? 0x40D8FF : kind == 1 ? 0x5CFF7A : 0xFFA040;
            double ph = (System.currentTimeMillis() % 1600) / 1600.0;
            int cx = tcx, cy = y + 24;
            if (kind == 0) {
                for (int k = 0; k < 6; k++) Fx.disc(c, (int) (cx - 16 + k * 6 + ph * 6), cy + (int) (Math.sin(k + st) * 4), 1 + k / 2, Fx.col(Fx.mix(kc, 0xFFFFFF, k / 8f), 60 + k * 30));
            } else if (kind == 1) {
                for (int k = 0; k < 2; k++) {
                    double p = (ph + k * 0.5) % 1.0;
                    Fx.ring(c, cx, cy + 6, 4 + p * 13, 16, Fx.col(st == 3 ? Fx.hue((float) p, 0.8f, 1f) : kc, (int) (230 * (1 - p))), 1);
                }
            } else {
                for (int k = 0; k < 6; k++) {
                    double an = k * Math.PI / 3 + st;
                    double rr = 3 + ph * 13;
                    Fx.disc(c, (int) (cx + Math.cos(an) * rr), (int) (cy + Math.sin(an) * rr), 2, Fx.col(kc, (int) (240 * (1 - ph))));
                }
            }
            Ui.center(c, textRenderer, Extra12.FX_KIND[kind], tcx, y + 44, (kc & 0xFFFFFF) | 0xFF000000, false);
        } else if (r.type == 6) {
            float[] tf = Cosmetics.TFS[r.idx];
            int hw = Math.round(7 * Math.min(1.3f, tf[0])), hh = Math.round(7 * Math.min(1.3f, tf[1]));
            int bw = Math.round(11 * Math.min(1.4f, tf[0])), bh = Math.round(16 * Math.min(1.25f, tf[1]));
            if (r.idx == 7) { bw = 13; bh = 16; hw = 8; hh = 8; }
            int base = y + 46, pc = 0xFF000000 | (acc & 0xFFFFFF);
            c.fill(tcx - bw / 2, base - bh, tcx + bw / 2, base, Anim.mix(pc, 0xFF000000, 0.25f));
            c.fill(tcx - hw / 2, base - bh - hh, tcx + hw / 2, base - bh, pc);
        } else if (r.type == 4) {
            int pl = 0xFF000000 | (acc & 0xFFFFFF);
            c.fill(tcx - 1, y + 16, tcx + 2, y + 40, pl);
            c.fill(tcx - 12, y + 27, tcx + 13, y + 30, pl);
        } else if (r.type == 3) {
            Outfit o = outfits.get(r.idx - 1);
            Extra4.Entry se = null, ce = null;
            for (var e0 : mod().files) if (e0.label.equals(o.skin)) se = e0;
            for (var e0 : mod().capes) if (e0.label.equals(o.cape)) ce = e0;
            BufferedImage im = img(se, false);
            if (im != null) cubeHead(c, im, tcx - 18, y + 16, 3);
            else Ui.center(c, textRenderer, "?", tcx, y + 22, DIM, false);
            int nc = 0;
            for (int v : o.cos) if (v > 0) nc++;
            Ui.center(c, textRenderer, nc + " kozm." + (ce != null ? " + pelerin" : ""), tcx, y + CH - 21, DIM, false);
        } else if (r.idx == 0) {
            Ui.center(c, textRenderer, "—", tcx, y + 22, DIM, false);
        } else if (r.type == 2) {
            int cv = Cosmetics.S[r.idx - 1].value;
            int icol = cv > 0 ? cv : Cosmetics.DEF[r.idx - 1];
            if (!Cosmetics.icon3d(c, r.idx - 1, tcx - 24, y + 4, 48, icol)) Cosmetics.icon(c, r.idx - 1, tcx - 16, y + 8, 2, icol);
        } else if (r.type == 0) {
            BufferedImage im = img(r.e, false);
            if (im != null) cubeHead(c, im, tcx - 18, y + 16, 3);
            else Ui.center(c, textRenderer, "?", tcx, y + 22, DIM, false);
        } else {
            BufferedImage im = img(r.e, true);
            if (im != null) slab(c, im, tcx - 17, y + 8, 3);
            else Ui.center(c, textRenderer, "?", tcx, y + 22, DIM, false);
        }
        Ui.center(c, textRenderer, Ui.fit(textRenderer, r.label, CW - 4), tcx, y + CH - 11, eq || foc ? TEXT : DIM, false);
        if (eq) {
            Gfx.rrect(c, x + 3, y + 3, 11, 11, acc, true);
            int w = 0xFFFFFFFF;
            c.fill(x + 5, y + 8, x + 6, y + 9, w);
            c.fill(x + 6, y + 9, x + 7, y + 10, w);
            c.fill(x + 7, y + 8, x + 8, y + 9, w);
            c.fill(x + 8, y + 7, x + 9, y + 8, w);
            c.fill(x + 9, y + 6, x + 10, y + 7, w);
        }
        if (r.type == 3) {
            boolean xh = hov && Gfx.in(mx, my, x + CW - 12, y + 1, 12, 11);
            Ui.text(c, textRenderer, "×", x + CW - 9, y + 3, xh ? 0xFFFF5470 : 0x99FFFFFF, false);
        } else if (r.idx > 0 && r.type <= 2) {
            boolean fav = favs.contains(favKey(r));
            if (fav || hov) Gfx.heart(c, x + CW - 10, y + 3, fav ? 0xFFFF5470 : 0x80FFFFFF);
        }
    }

    private float rot;
    private long lastDrag;
    private boolean dragging;

    /** Gerçek oyuncu modelini (skin, pelerin, kozmetikler dahil) 3B olarak çizer. */
    private void draw3d(DrawContext c, int x1, int y1, int x2, int y2) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null) {
            drawNoWorld(c, x1, y1, x2, y2);
            return;
        }
        if (System.currentTimeMillis() - lastDrag > 2000) rot = (System.currentTimeMillis() % 7200) / 7200f * 360f;
        try {
            var r = mc.getEntityRenderDispatcher().getRenderer(p);
            var st = r.getAndUpdateRenderState(p, 1.0f);
            if (st instanceof net.minecraft.client.render.entity.state.LivingEntityRenderState ls) {
                ls.bodyYaw = 180f + rot;
                ls.relativeHeadYaw = 0f;
                ls.pitch = 0f;
                ls.deathTime = 0f;
            }
            float size = (y2 - y1) * 0.43f;
            org.joml.Quaternionf cam = new org.joml.Quaternionf();
            org.joml.Quaternionf q = new org.joml.Quaternionf().rotateZ((float) Math.PI);
            org.joml.Vector3f t = new org.joml.Vector3f(0f, p.getHeight() / 2f + 0.0625f, 0f);
            c.addEntity(st, size / p.getScale(), t, q, cam, x1, y1, x2, y2);
            err = "";
        } catch (Throwable ex) {
            err = ex.getClass().getSimpleName();
            try {
                float cx = (x1 + x2) / 2f;
                net.minecraft.client.gui.screen.ingame.InventoryScreen.drawEntity(c, x1, y1, x2, y2, (int) ((y2 - y1) * 0.43f), 0.0625f,
                        cx + (float) Math.sin(Math.toRadians(rot)) * 50f, (y1 + y2) / 2f - 20f, p);
            } catch (Throwable ignored) {}
        }
    }

    private String err = "";

    /** Dünya yokken (ana menü): oyuncu nesnesi olmadan, elle kurulan render durumuyla çizer. */
    private void drawNoWorld(DrawContext c, int x1, int y1, int x2, int y2) {
        var mc = MinecraftClient.getInstance();
        if (System.currentTimeMillis() - lastDrag > 2000) rot = (System.currentTimeMillis() % 7200) / 7200f * 360f;
        try {
            java.util.UUID id = java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + mc.getSession().getUsername()).getBytes());
            Object tex = Extra4.override(Extra4.PREVIEW, net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(id));
            var ps = new net.minecraft.client.render.entity.state.PlayerEntityRenderState();
            ps.entityType = net.minecraft.entity.EntityType.PLAYER;
            ps.id = Cosmetics.PREVIEW_ID;
            ps.skinTextures = (net.minecraft.entity.player.SkinTextures) tex;
            ps.bodyYaw = 180f + rot;
            ps.relativeHeadYaw = 0f;
            ps.pitch = 0f;
            ps.light = 15728880;
            ps.width = 0.6f;
            ps.height = 1.8f;
            ps.standingEyeHeight = 1.62f;
            ps.age = System.currentTimeMillis() / 50f;
            ps.hatVisible = true;
            ps.jacketVisible = true;
            ps.leftSleeveVisible = true;
            ps.rightSleeveVisible = true;
            ps.leftPantsLegVisible = true;
            ps.rightPantsLegVisible = true;
            ps.capeVisible = true;
            float size = (y2 - y1) * 0.43f;
            org.joml.Quaternionf cam = new org.joml.Quaternionf();
            org.joml.Quaternionf q = new org.joml.Quaternionf().rotateZ((float) Math.PI);
            org.joml.Vector3f t = new org.joml.Vector3f(0f, 0.9f + 0.0625f, 0f);
            c.addEntity(ps, size, t, q, cam, x1, y1, x2, y2);
            err = "";
        } catch (Throwable ex) {
            err = ex.getClass().getSimpleName();
        }
    }

    private void preview(DrawContext c, int mx, int my, int acc) {
        var m = mod();
        int x = px + pw - 8 - prevW, y = gy - 2, h = gh + 4;
        Gfx.rrect(c, x, y, prevW, h, 0xFF000000 | Theme.card(), true);
        Gfx.border(c, x, y, prevW, h, 0xFF000000 | Theme.line());

        Extra4.Entry fe = entry(focusType, focusIdx);
        Extra4.Entry se = focusType == 0 ? fe : entry(0, m.sSkin.value);
        Extra4.Entry ce = focusType == 1 ? fe : entry(1, m.sCape.value);
        boolean cos = focusType == 2;
        Cosmetics.previewIdx = cos ? focusIdx : 0;
        Cosmetics.previewCol = colorSel;

        int btnH = 18;
        int areaH = h - (cos ? 84 : 66);
        for (int k = 0; k < 4; k++) {
            int in = 4 + k * 9;
            Gfx.rrect(c, x + in, y + in, prevW - in * 2, Math.max(8, areaH - in), (acc & 0xFFFFFF) | ((0x10 + k * 0x09) << 24), true);
        }
        int pcx = x + prevW / 2, pfy = y + 3 + areaH * 55 / 100 + areaH * 39 / 100;
        Gfx.rrect(c, pcx - 36, pfy - 1, 72, 8, 0x55000000, true);
        Gfx.rrect(c, pcx - 28, pfy + 1, 56, 4, (acc & 0xFFFFFF) | 0x66000000, true);
        draw3d(c, x + 3, y + 3, x + prevW - 3, y + 3 + areaH);
        if (!err.isEmpty()) Ui.center(c, textRenderer, Ui.fit(textRenderer, "3B: " + err, prevW - 6), x + prevW / 2, y + areaH - 8, 0xFFE05050, false);

        String name = cos ? (focusIdx > 0 ? Cosmetics.ALL[focusIdx - 1].name() : "") : fe == null ? (focusType == 0 ? "Kendi skinim" : "Pelerin yok") : fe.label;
        Ui.center(c, textRenderer, Ui.fit(textRenderer, name, prevW - 10), x + prevW / 2, y + h - (cos ? 66 : btnH * 2 + 20), TEXT, false);
        if (cos && m.sSkin.value == 0) Ui.center(c, textRenderer, Ui.fit(textRenderer, "Önce bir skin giy", prevW - 8), x + prevW / 2, y + 5, 0xFFE0A040, false);
        boolean eq = equipped(focusType, focusIdx);
        String lbl = focusIdx == 0 ? "Çıkar" : eq ? "Çıkar" : "Giy";
        int by = y + h - btnH - 5;
        int bg = eq || focusIdx == 0 ? 0xFF000000 | Theme.btn() : acc;
        boolean hov = Gfx.in(mx, my, x + 6, by, prevW - 12, btnH);
        Gfx.rrect(c, x + 6, by, prevW - 12, btnH, Anim.mix(bg, 0xFFFFFFFF, hov ? 0.15f : 0f), true);
        Ui.center(c, textRenderer, lbl, x + prevW / 2, by + 5, TEXT, false);
        if (cos && focusIdx > 0) {
            int cw = (prevW - 12) / 4, sy0 = by - 29;
            int cur = Cosmetics.S[focusIdx - 1].value;
            for (int i = 0; i < 8; i++) {
                int sx = x + 6 + (i % 4) * cw, sy = sy0 + (i / 4) * 14;
                boolean sel = cur > 0 ? cur == i + 1 : colorSel == i + 1;
                Gfx.rrect(c, sx + 1, sy, cw - 2, 12, 0xFF000000 | Cosmetics.COL[i], true);
                if (sel) Gfx.border(c, sx, sy - 1, cw, 14, 0xFFFFFFFF);
            }
        } else if (focusIdx > 0) {
            boolean fav = favs.contains(favKey(new Row(focusType, focusIdx, fe, fe == null ? "" : fe.label)));
            String fl = fav ? "Favoride" : "Favori";
            int fy = by - btnH - 3;
            boolean fh = Gfx.in(mx, my, x + 6, fy, prevW - 12, btnH);
            Gfx.rrect(c, x + 6, fy, prevW - 12, btnH, Anim.mix(0xFF000000 | Theme.btn(), 0xFFFFFFFF, fh ? 0.12f : 0f), true);
            int tw = Ui.sw(textRenderer, fl), hx = x + prevW / 2 - (tw + 11) / 2;
            Gfx.heart(c, hx, fy + 6, fav ? 0xFFFF5470 : 0x99FFFFFF);
            Ui.text(c, textRenderer, fl, hx + 11, fy + 5, fav ? 0xFFFF5470 : TEXT, false);
        }
    }

    private void small(DrawContext c, int mx, int my, int x, int y, int w, String s) {
        boolean h = Gfx.in(mx, my, x, y, w, 14);
        Gfx.rrect(c, x, y, w, 14, Anim.mix(0xFF000000 | Theme.btn(), 0xFFFFFFFF, h ? 0.12f : 0f), true);
        Ui.center(c, textRenderer, s, x + w / 2, y + 3, TEXT, false);
    }

    private void btn(DrawContext c, int mx, int my, int x, int y, int w, String s) {
        boolean h = Gfx.in(mx, my, x, y, w, 18);
        Gfx.rrect(c, x, y, w, 18, Anim.mix(0xFF000000 | Theme.btn(), 0xFFFFFFFF, h ? 0.12f : 0f), true);
        Ui.center(c, textRenderer, s, x + w / 2, y + 5, TEXT, false);
    }

    // ---------- piksel figürü ----------
    private void part(DrawContext c, BufferedImage im, int sx, int sy, int w, int h, int dx, int dy, int s, int ox, int oy) {
        for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
                int p = im.getRGB(sx + xx, sy + yy);
                if ((p >>> 24) < 10) continue;
                int x = ox + (dx + xx) * s, y = oy + (dy + yy) * s;
                c.fill(x, y, x + s, y + s, 0xFF000000 | (p & 0xFFFFFF));
            }
        }
    }

    private static int shade(int p, float k) {
        int r = Math.min(255, (int) (((p >> 16) & 255) * k)), g = Math.min(255, (int) (((p >> 8) & 255) * k)), b = Math.min(255, (int) ((p & 255) * k));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Baş küpü: ön, üst ve yan yüz (eğik izdüşüm), şapka katmanı dahil. */
    private void cubeHead(DrawContext c, BufferedImage im, int fx, int fy, int s) {
        for (int layer = 0; layer < 2; layer++) {
            int o = layer == 0 ? 0 : 32;
            // yan yüz (karakterin solu): u ön kenardan arkaya
            for (int u = 0; u < 8; u++) {
                for (int v = 0; v < 8; v++) {
                    int p = im.getRGB(16 + o + u, 8 + v);
                    if ((p >>> 24) < 10) continue;
                    int x = fx + 8 * s + u, y = fy - u + v * s;
                    c.fill(x, y, x + 1, y + s, shade(p, 0.70f));
                }
            }
            // üst yüz: v = 0 arka, 7 ön
            for (int v = 0; v < 8; v++) {
                for (int u = 0; u < 8; u++) {
                    int p = im.getRGB(8 + o + u, v);
                    if ((p >>> 24) < 10) continue;
                    int x = fx + u * s + (7 - v) + 1, y = fy - (8 - v);
                    c.fill(x, y, x + s, y + 1, shade(p, 1.12f));
                }
            }
            // ön yüz
            part(c, im, 8 + o, 8, 8, 8, 0, 0, s, fx, fy);
        }
    }

    /** Pelerin: ön yüz + kalınlık gösteren yan şerit. */
    private void slab(DrawContext c, BufferedImage im, int fx, int fy, int s) {
        part(c, im, 1, 1, 10, 16, 0, 0, s, fx, fy);
        for (int v = 0; v < 16; v++) {
            int p = im.getRGB(10, 1 + v);
            if ((p >>> 24) < 10) continue;
            for (int k = 0; k < 3; k++) c.fill(fx + 10 * s + k, fy + v * s - k, fx + 10 * s + k + 1, fy + (v + 1) * s - k, shade(p, 0.62f));
        }
    }

    private void figure(DrawContext c, BufferedImage im, BufferedImage cape, int ox, int oy, int s, boolean back) {
        if (im != null) {
            int[][] f = {
                    {8, 8, 40, 8, 8, 8, 4, 0}, {20, 20, 20, 36, 8, 12, 4, 8},
                    {44, 20, 44, 36, 4, 12, 0, 8}, {36, 52, 52, 52, 4, 12, 12, 8},
                    {4, 20, 4, 36, 4, 12, 4, 20}, {20, 52, 4, 52, 4, 12, 8, 20}};
            int[][] b = {
                    {24, 8, 56, 8, 8, 8, 4, 0}, {32, 20, 32, 36, 8, 12, 4, 8},
                    {44, 52, 60, 52, 4, 12, 0, 8}, {52, 20, 52, 36, 4, 12, 12, 8},
                    {28, 52, 12, 52, 4, 12, 4, 20}, {12, 20, 12, 36, 4, 12, 8, 20}};
            for (int[] a : back ? b : f) {
                part(c, im, a[0], a[1], a[4], a[5], a[6], a[7], s, ox, oy);
                part(c, im, a[2], a[3], a[4], a[5], a[6], a[7], s, ox, oy);
            }
        }
        if (back && cape != null) part(c, cape, 1, 1, 10, 16, 3, 8, s, ox, oy);
    }

    // ---------- giriş ----------
    private void equip(int type, int idx) {
        var m = mod();
        var mc = MinecraftClient.getInstance();
        if (type == 2) {
            if (idx > 0) Cosmetics.S[idx - 1].value = idx0Value(idx);
            m.enabled = true;
            m.applyNow(mc);
            note = m.sSkin.value == 0 ? "Kozmetikler için önce bir skin giy" : "";
            Profiles.save();
            return;
        }
        if (type == 0) m.sSkin.value = idx; else m.sCape.value = idx;
        if (m.sSkin.value > 0 || m.sCape.value > 0) m.enabled = true;
        m.applyNow(mc);
        note = "";
        Profiles.save();
    }

    private int idx0Value(int idx) { return Cosmetics.S[idx - 1].value > 0 ? 0 : colorSel; }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        var m = mod();
        double mx = click.x(), my = click.y();
        if (m == null) return true;
        rebuild();

        if (search != null) {
            boolean on = Gfx.in(mx, my, search.getX(), search.getY(), 92, 14);
            if (on) {
                search.mouseClicked(click, doubled);
                setFocused(search);
                search.setFocused(true);
                return true;
            }
            search.setFocused(false);
        }

        // üst: sıralama / filtre
        int tx = px + pw - 8 - 56;
        if (Gfx.in(mx, my, tx, py + 8, 56, 14)) { filter = (filter + 1) % FILTERS.length; return true; }
        if (Gfx.in(mx, my, tx - 34, py + 8, 30, 14)) { sortAz = !sortAz; return true; }

        // kategoriler
        int sy = gy;
        for (int i = 0; i < CATS.length; i++) {
            if (Gfx.in(mx, my, px + 8, sy, sideW, 22)) { cat = i; return true; }
            sy += catStep();
        }

        // kartlar: tıklama bırakınca işlenir (sürükleyerek kaydırmak için)
        if (Gfx.in(mx, my, gx, gy, gw, gh)) {
            pressGrid = true;
            dragMoved = false;
            pressX = mx;
            pressY = my;
            pressDoubled = doubled;
            return true;
        }

        // önizleme paneli
        int x = px + pw - 8 - prevW, y = gy - 2, h = gh + 4, btnH = 18;
        int by = y + h - btnH - 5;
        if (focusType == 2 && focusIdx > 0) {
            int cw = (prevW - 12) / 4, sy0 = by - 29;
            for (int i = 0; i < 8; i++) {
                int sx = x + 6 + (i % 4) * cw, syy = sy0 + (i / 4) * 14;
                if (Gfx.in(mx, my, sx, syy - 1, cw, 14)) {
                    colorSel = i + 1;
                    if (Cosmetics.S[focusIdx - 1].value > 0) {
                        Cosmetics.S[focusIdx - 1].value = colorSel;
                        m.applyNow(MinecraftClient.getInstance());
                        Profiles.save();
                    }
                    return true;
                }
            }
        }
        if (Gfx.in(mx, my, x + 6, by, prevW - 12, btnH)) {
            boolean eq = equipped(focusType, focusIdx);
            if (focusType == 2) {
                if (focusIdx > 0) equip(2, focusIdx);
                return true;
            }
            equip(focusType, focusIdx == 0 || eq ? 0 : focusIdx);
            if (focusIdx == 0 || eq) focusIdx = 0;
            return true;
        }
        if (focusIdx > 0 && Gfx.in(mx, my, x + 6, by - btnH - 3, prevW - 12, btnH)) {
            Extra4.Entry fe = entry(focusType, focusIdx);
            if (fe != null) {
                String k = (focusType == 0 ? "s:" : "c:") + fe.label;
                if (!favs.remove(k)) favs.add(k);
                saveFavs();
            }
            return true;
        }

        int fy = py + ph - FOOT + 4;
        if (Gfx.in(mx, my, px + 8, fy, 90, 18)) { m.sModel.click(click.button() == 1); return true; }
        if (Gfx.in(mx, my, px + 102, fy, 56, 18)) {
            m.rescan();
            sig = "";
            note = m.files.size() + " skin, " + m.capes.size() + " pelerin bulundu";
            return true;
        }
        if (Gfx.in(mx, my, px + 162, fy, 62, 18)) {
            java.util.Random rnd = new java.util.Random();
            if (!m.files.isEmpty()) m.sSkin.value = 1 + rnd.nextInt(m.files.size());
            if (!m.capes.isEmpty()) m.sCape.value = 1 + rnd.nextInt(m.capes.size());
            focusType = 0;
            focusIdx = m.sSkin.value;
            equip(0, m.sSkin.value);
            return true;
        }
        if (Gfx.in(mx, my, px + 228, fy, 58, 18)) {
            for (Setting cs : Cosmetics.S) cs.value = 0;
            m.applyNow(MinecraftClient.getInstance());
            Profiles.save();
            note = "Kozmetikler çıkarıldı";
            return true;
        }
        if (Gfx.in(mx, my, px + pw - 8 - 62, fy, 62, 18)) { close(); return true; }
        return true;
    }

    private boolean pressGrid, dragMoved, pressDoubled;
    private double pressX, pressY;

    private void cardClick(double mx, double my, boolean doubled) {
        int cols = cols();
        for (int i = 0; i < rows.size(); i++) {
            int x = gx + (i % cols) * (CW + GAP), y = gy + (i / cols) * (CH + GAP) - scroll;
            if (!Gfx.in(mx, my, x, y, CW, CH)) continue;
            Row r = rows.get(i);
            if (r.type == 4) {
                String nm = "Kombin " + (outfits.size() + 1);
                outfits.add(currentOutfit(nm));
                saveOutfits();
                note = "Kombin kaydedildi: " + nm;
                sig = "";
                return;
            }
            if (r.type == 3) {
                if (Gfx.in(mx, my, x + CW - 12, y + 1, 12, 11)) {
                    outfits.remove(r.idx - 1);
                    saveOutfits();
                    sig = "";
                    note = "Kombin silindi";
                } else applyOutfit(outfits.get(r.idx - 1));
                return;
            }
            if (r.type == 5) { Extra12.fxPick(r.idx / 100, r.idx % 100 - 1); Profiles.save(); sig = ""; return; }
            if (r.type == 6) { Cosmetics.TF.value = r.idx; Profiles.save(); sig = ""; return; }
            if (r.idx > 0 && Gfx.in(mx, my, x + CW - 12, y + 1, 12, 11)) {
                String k = favKey(r);
                if (!favs.remove(k)) favs.add(k);
                saveFavs();
                return;
            }
            focusType = r.type;
            focusIdx = r.idx;
            if (r.type == 2 && r.idx > 0) colorSel = Cosmetics.S[r.idx - 1].value > 0 ? Cosmetics.S[r.idx - 1].value : Cosmetics.DEF[r.idx - 1];
            if (r.type != 2 || doubled) equip(r.type, r.idx);
            return;
        }
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (pressGrid) {
            pressGrid = false;
            if (!dragMoved) { layout(); rebuild(); cardClick(click.x(), click.y(), pressDoubled); }
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        layout();
        if (pressGrid) {
            scroll -= (int) dy;
            if (scroll < 0) scroll = 0;
            if (Math.abs(click.x() - pressX) + Math.abs(click.y() - pressY) > 5) dragMoved = true;
            return true;
        }
        if (Gfx.in(click.x(), click.y(), px + pw - 8 - prevW, gy - 2, prevW, gh + 4)) {
            rot += (float) dx * 1.4f;
            lastDrag = System.currentTimeMillis();
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        scroll -= (int) (vAmount * 24);
        if (scroll < 0) scroll = 0;
        return true;
    }
}
