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
    private static final String[] CATS = {"Skinler", "Pelerinler", "Başlık", "Vücut", "Favoriler"};
    private static final String[] FILTERS = {"Hepsi", "Hazır", "Benim"};

    /** Izgaradaki bir kart. type 0 = skin, 1 = pelerin, 2 = kozmetik; idx 0 = "kapalı". */
    private record Row(int type, int idx, Extra4.Entry e, String label) {}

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
        search = new TextFieldWidget(textRenderer, 0, 0, 92, 14, Text.literal(""));
        search.setMaxLength(16);
        addDrawableChild(search);
        if (m == null) return;
        m.rescan();
        focusType = m.sSkin.value == 0 && m.sCape.value > 0 ? 1 : 0;
        focusIdx = focusType == 0 ? m.sSkin.value : m.sCape.value;
        sig = "";
    }

    private static BufferedImage dummy;

    /** Skin seçili değilken önizlemede kullanılan nötr gri figür. */
    private static BufferedImage dummy() {
        if (dummy != null) return dummy;
        BufferedImage d = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) d.setRGB(x, y, 0xFF5B6678);
        for (int y = 8; y < 16; y++) for (int x = 8; x < 16; x++) d.setRGB(x, y, 0xFF8A93A3);
        return dummy = d;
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
        String s = cat + "|" + Cosmetics.sig() + "|" + q + "|" + sortAz + "|" + filter + "|" + m.files.size() + "|" + m.capes.size() + "|" + favs.size();
        if (s.equals(sig)) return;
        sig = s;
        scroll = 0;
        rows.clear();
        List<Row> all = new ArrayList<>();
        if (cat == 0 || cat == 4) for (int i = 0; i < m.files.size(); i++) all.add(new Row(0, i + 1, m.files.get(i), m.files.get(i).label));
        if (cat == 1 || cat == 4) for (int i = 0; i < m.capes.size(); i++) all.add(new Row(1, i + 1, m.capes.get(i), m.capes.get(i).label));
        if (cat >= 2) for (int i = 0; i < Cosmetics.ALL.length; i++) if (cat == 4 || Cosmetics.ALL[i].cat() == cat - 2) all.add(new Row(2, i + 1, null, Cosmetics.ALL[i].name()));
        List<Row> out = new ArrayList<>();
        for (Row r : all) {
            if (!q.isEmpty() && !r.label.toLowerCase().contains(q)) continue;
            if (r.type != 2 && filter == 1 && !r.e.preset()) continue;
            if (r.type != 2 && filter == 2 && r.e.preset()) continue;
            if (cat == 4 && !favs.contains(favKey(r))) continue;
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
        if (type == 2) return idx > 0 && Cosmetics.S[idx - 1].value > 0;
        return (type == 0 ? m.sSkin.value : m.sCape.value) == idx;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override
    public void close() {
        Profiles.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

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
        Gfx.rrect(c, px - 1, py - 1, pw + 2, ph + 3, 0x30000000, true);
        Gfx.rrect(c, px, py, pw, ph, 0xFF000000 | Theme.panel(), true);
        Gfx.border(c, px, py, pw, ph, 0xFF000000 | Theme.line());
        int acc = 0xFF000000 | Mods.accent();
        Gfx.rrect(c, px + 12, py + 10, 2, 11, acc, false);
        Ui.bold(c, textRenderer, "Dolap", px + 19, py + 11, TEXT);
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
            sy += 26;
        }
        Ui.text(c, textRenderer, m.files.size() + " skin", px + 10, py + ph - FOOT - 22, 0xFF5A6070, false);
        Ui.text(c, textRenderer, m.capes.size() + " pelerin", px + 10, py + ph - FOOT - 12, 0xFF5A6070, false);

        // ızgara
        Gfx.rrect(c, gx - 2, gy - 2, gw + 4, gh + 4, Anim.mix(0xFF000000 | Theme.panel(), 0xFF000000, 0.25f), true);
        int cols = cols();
        int total = (rows.size() + cols - 1) / cols * (CH + GAP);
        scroll = Math.max(0, Math.min(Math.max(0, total - gh), scroll));
        c.enableScissor(gx, gy, gx + gw, gy + gh);
        for (int i = 0; i < rows.size(); i++) {
            int x = gx + (i % cols) * (CW + GAP), y = gy + (i / cols) * (CH + GAP) - scroll;
            if (y + CH < gy || y > gy + gh) continue;
            card(c, mx, my, rows.get(i), x, y, acc);
        }
        if (rows.isEmpty()) Ui.center(c, textRenderer, cat == 4 ? "Henüz favori yok (kalbe tıkla)" : "Sonuç yok", gx + gw / 2, gy + gh / 2 - 4, DIM, false);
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
        btn(c, mx, my, px + pw - 8 - 62, fy, 62, "Geri");
        String info = note.isEmpty() ? "sadece sen görürsün · klasör: gdfclient" : note;
        int ix = px + 230;
        Ui.text(c, textRenderer, Ui.fit(textRenderer, info, Math.max(30, pw - 230 - 78)), ix, fy + 5, DIM, false);
    }

    private void card(DrawContext c, int mx, int my, Row r, int x, int y, int acc) {
        boolean eq = equipped(r.type, r.idx), foc = r.type == focusType && r.idx == focusIdx;
        boolean hov = Gfx.in(mx, my, x, y, CW, CH) && Gfx.in(mx, my, gx, gy, gw, gh);
        int base = 0xFF000000 | Theme.card();
        Gfx.rrect(c, x, y, CW, CH, hov ? Anim.mix(base, 0xFFFFFFFF, 0.10f) : foc ? Anim.mix(base, acc, 0.22f) : base, true);
        Gfx.border(c, x, y, CW, CH, foc ? acc : eq ? Anim.mix(base, acc, 0.6f) : 0xFF000000 | Theme.line());
        int tcx = x + CW / 2;
        if (r.idx == 0) {
            Ui.center(c, textRenderer, "—", tcx, y + 22, DIM, false);
        } else if (r.type == 2) {
            var cc = Cosmetics.ALL[r.idx - 1];
            int cv = Cosmetics.S[r.idx - 1].value;
            BufferedImage im = cosThumb(r.idx - 1, cv > 0 ? cv : 4);
            if (cc.cat() == 0) {
                part(c, im, 8, 8, 8, 8, 0, 0, 4, tcx - 16, y + 8);
                part(c, im, 40, 8, 8, 8, 0, 0, 4, tcx - 16, y + 8);
            } else {
                part(c, im, 20, 20, 8, 12, 0, 0, 3, tcx - 12, y + 6);
                part(c, im, 20, 36, 8, 12, 0, 0, 3, tcx - 12, y + 6);
            }
        } else if (r.type == 0) {
            BufferedImage im = img(r.e, false);
            if (im != null) {
                part(c, im, 8, 8, 8, 8, 0, 0, 4, tcx - 16, y + 8);
                part(c, im, 40, 8, 8, 8, 0, 0, 4, tcx - 16, y + 8);
            } else Ui.center(c, textRenderer, "?", tcx, y + 22, DIM, false);
        } else {
            BufferedImage im = img(r.e, true);
            if (im != null) part(c, im, 1, 1, 10, 16, 0, 0, 3, tcx - 15, y + 4);
            else Ui.center(c, textRenderer, "?", tcx, y + 22, DIM, false);
        }
        Ui.center(c, textRenderer, Ui.fit(textRenderer, r.label, CW - 4), tcx, y + CH - 11, eq || foc ? TEXT : DIM, false);
        if (eq) c.fill(x + 3, y + 3, x + 7, y + 7, acc);
        if (r.idx > 0) {
            boolean fav = favs.contains(favKey(r));
            if (fav || hov) Gfx.heart(c, x + CW - 10, y + 3, fav ? 0xFFFF5470 : 0x80FFFFFF);
        }
    }

    private final Map<String, BufferedImage> cosCache = new java.util.HashMap<>();

    private BufferedImage cosThumb(int idx, int col) {
        return cosCache.computeIfAbsent(idx + ":" + col, k -> {
            BufferedImage b = copy(dummy());
            Cosmetics.applyOne(b, idx, col);
            return b;
        });
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage b = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) b.setRGB(x, y, src.getRGB(x, y));
        return b;
    }

    private String compSig = "";
    private BufferedImage compImg;

    /** Skin + açık kozmetikler (+ seçili ama kapalı olan kozmetik) birleşik önizleme görüntüsü. */
    private BufferedImage composed(BufferedImage base, String baseKey) {
        int fx = focusType == 2 && focusIdx > 0 && Cosmetics.S[focusIdx - 1].value == 0 ? focusIdx : 0;
        String k = baseKey + Cosmetics.sig() + "|" + fx + "|" + colorSel;
        if (k.equals(compSig) && compImg != null) return compImg;
        BufferedImage b = copy(base);
        int[] extra = new int[Cosmetics.ALL.length];
        if (fx > 0) extra[fx - 1] = colorSel;
        Cosmetics.apply(b, extra);
        compSig = k;
        return compImg = b;
    }

    private void preview(DrawContext c, int mx, int my, int acc) {
        var m = mod();
        int x = px + pw - 8 - prevW, y = gy - 2, h = gh + 4;
        Gfx.rrect(c, x, y, prevW, h, 0xFF000000 | Theme.card(), true);
        Gfx.border(c, x, y, prevW, h, 0xFF000000 | Theme.line());

        Extra4.Entry fe = entry(focusType, focusIdx);
        Extra4.Entry se = focusType == 0 ? fe : entry(0, m.sSkin.value);
        Extra4.Entry ce = focusType == 1 ? fe : entry(1, m.sCape.value);
        BufferedImage skinImg = img(se, false), capeImg = img(ce, true);
        boolean cos = focusType == 2;
        BufferedImage base = skinImg == null ? dummy() : skinImg;
        skinImg = composed(base, skinImg == null ? "d" : se.key());

        int btnH = 18;
        int areaH = h - (cos ? 84 : 66);
        int s = Math.max(2, Math.min(6, Math.min(areaH / 32, (prevW - 12) / 16)));
        int ox = x + (prevW - 16 * s) / 2, oy = y + 6 + (areaH - 32 * s) / 2;
        if (skinImg != null) {
            double ang = (System.currentTimeMillis() % 4800) / 4800.0 * Math.PI * 2;
            float cs = (float) Math.cos(ang);
            var mm = c.getMatrices();
            float cx = x + prevW / 2f;
            mm.pushMatrix();
            mm.translate(cx, 0f);
            mm.scale(Math.max(0.12f, Math.abs(cs)), 1f);
            mm.translate(-cx, 0f);
            figure(c, skinImg, capeImg, ox, oy, s, cs < 0);
            mm.popMatrix();
        } else if (capeImg != null) {
            figure(c, null, capeImg, ox, oy, s, true);
        } else {
            Ui.center(c, textRenderer, "Skin seçilmedi", x + prevW / 2, y + areaH / 2, DIM, false);
        }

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
            String fl = fav ? "♥ Favoride" : "♡ Favori";
            int fy = by - btnH - 3;
            boolean fh = Gfx.in(mx, my, x + 6, fy, prevW - 12, btnH);
            Gfx.rrect(c, x + 6, fy, prevW - 12, btnH, Anim.mix(0xFF000000 | Theme.btn(), 0xFFFFFFFF, fh ? 0.12f : 0f), true);
            Ui.center(c, textRenderer, fl, x + prevW / 2, fy + 5, fav ? 0xFFFF5470 : TEXT, false);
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
            sy += 26;
        }

        // kartlar
        if (Gfx.in(mx, my, gx, gy, gw, gh)) {
            int cols = cols();
            for (int i = 0; i < rows.size(); i++) {
                int x = gx + (i % cols) * (CW + GAP), y = gy + (i / cols) * (CH + GAP) - scroll;
                if (!Gfx.in(mx, my, x, y, CW, CH)) continue;
                Row r = rows.get(i);
                if (r.idx > 0 && Gfx.in(mx, my, x + CW - 12, y + 1, 12, 11)) {
                    String k = favKey(r);
                    if (!favs.remove(k)) favs.add(k);
                    saveFavs();
                    return true;
                }
                focusType = r.type;
                focusIdx = r.idx;
                if (r.type == 2 && r.idx > 0 && Cosmetics.S[r.idx - 1].value > 0) colorSel = Cosmetics.S[r.idx - 1].value;
                if (doubled || r.idx == 0) equip(r.type, r.idx);
                return true;
            }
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
        if (Gfx.in(mx, my, px + pw - 8 - 62, fy, 62, 18)) { close(); return true; }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        scroll -= (int) (vAmount * 24);
        if (scroll < 0) scroll = 0;
        return true;
    }
}
