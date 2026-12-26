package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.List;

/** Ana menüdeki Skin ekranı: skin ve pelerin listesi, ön/arka önizleme. Sadece kendi ekranında uygulanır. */
public class SkinScreen extends Screen {
    private static final int TEXT = 0xFFE9EBF0, DIM = 0xFF858B99, ROWH = 14, HEAD = 36, FOOT = 30;

    private final Screen parent;
    private int px, py, pw, ph, listW, scrollS, scrollC;
    private BufferedImage skinImg, capeImg;
    private String note = "";

    public SkinScreen(Screen parent) {
        super(Text.literal("Skin"));
        this.parent = parent;
    }

    private Extra4.SkinChanger mod() { return Extra4.skin; }

    @Override
    protected void init() {
        var m = mod();
        if (m == null) return;
        m.rescan();
        loadPreview();
    }

    private void layout() {
        pw = Math.min(width - 16, 440);
        ph = Math.min(height - 16, 270);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        listW = Math.max(80, (pw - 24) / 3);
    }

    private BufferedImage read(Extra4.Entry e) {
        try { return ImageIO.read(new ByteArrayInputStream(e.bytes())); } catch (Throwable t) { return null; }
    }

    private void loadPreview() {
        var m = mod();
        int s = m.sSkin.value, c = m.sCape.value;
        skinImg = s > 0 && s <= m.files.size() ? read(m.files.get(s - 1)) : null;
        capeImg = c > 0 && c <= m.capes.size() ? read(m.capes.get(c - 1)) : null;
        if (skinImg != null && (skinImg.getWidth() != 64 || skinImg.getHeight() != 64)) skinImg = null;
        if (capeImg != null && capeImg.getWidth() > 64 && capeImg.getWidth() % 64 == 0 && capeImg.getHeight() * 2 == capeImg.getWidth()) {
            int f = capeImg.getWidth() / 64;
            BufferedImage small = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
            for (int yy = 0; yy < 32; yy++) for (int xx = 0; xx < 64; xx++) small.setRGB(xx, yy, capeImg.getRGB(xx * f + f / 2, yy * f + f / 2));
            capeImg = small;
        }
        if (capeImg != null && (capeImg.getWidth() != 64 || capeImg.getHeight() != 32)) capeImg = null;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override
    public void close() {
        Profiles.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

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
        Gfx.rrect(c, px + 12, py + 11, 2, 11, acc, false);
        Ui.bold(c, textRenderer, "Skin & Pelerin", px + 19, py + 12, TEXT);
        if (m == null) return;

        int listH = ph - HEAD - FOOT;
        int lx = px + 8, rx = px + pw - 8 - listW, ty = py + HEAD;

        Ui.bold(c, textRenderer, "Skin", lx, ty - 11, DIM);
        drawList(c, mx, my, lx, ty, listH, m.files, m.sSkin.value, scrollS, "Kapalı (kendi skinim)");
        Ui.bold(c, textRenderer, "Pelerin", rx, ty - 11, DIM);
        drawList(c, mx, my, rx, ty, listH, m.capes, m.sCape.value, scrollC, "Kapalı");

        // önizleme
        int midX = lx + listW + 6, midW = rx - 6 - midX;
        Gfx.rrect(c, midX, ty, midW, listH, 0xFF000000 | Theme.card(), true);
        Gfx.border(c, midX, ty, midW, listH, 0xFF000000 | Theme.line());
        int s = Math.max(2, Math.min(5, Math.min((listH - 16) / 32, (midW - 12) / 36)));
        int fy = ty + (listH - 32 * s) / 2;
        int cx1 = midX + midW / 4, cx2 = midX + midW * 3 / 4;
        if (skinImg != null) {
            figure(c, skinImg, null, cx1 - 8 * s, fy, s, false);
            double ang = (System.currentTimeMillis() % 3600) / 3600.0 * Math.PI * 2;
            float cs = (float) Math.cos(ang);
            var mm = c.getMatrices();
            mm.pushMatrix();
            mm.translate(cx2, 0f);
            mm.scale(Math.max(0.12f, Math.abs(cs)), 1f);
            mm.translate(-cx2, 0f);
            figure(c, skinImg, capeImg, cx2 - 8 * s, fy, s, cs < 0);
            mm.popMatrix();
        } else {
            Gfx.center(c, textRenderer, "Skin seçilmedi", midX + midW / 2, ty + 6, DIM, false);
            if (capeImg != null) figure(c, null, capeImg, midX + midW / 2 - 8 * s, fy, s, true);
        }

        // alt çubuk
        int by = py + ph - FOOT + 6;
        String[] mt = {"Kol: Otomatik", "Kol: Slim", "Kol: Klasik"};
        btn(c, mx, my, px + 8, by, 96, mt[m.sModel.value]);
        btn(c, mx, my, px + 110, by, 84, "Yenile");
        btn(c, mx, my, px + 200, by, 70, "Rastgele");
        btn(c, mx, my, px + pw - 8 - 70, by, 70, "Geri");
        String info = note.isEmpty() ? "● hazır  ·  sadece sen görürsün  ·  klasör: gdfclient" : note;
        Ui.text(c, textRenderer, Ui.fit(textRenderer, info, Math.max(40, pw - 276 - 86 - 12)), px + 276, by + 4, DIM, false);
    }

    private void btn(DrawContext c, int mx, int my, int x, int y, int w, String s) {
        boolean h = Gfx.in(mx, my, x, y, w, 18);
        Gfx.rrect(c, x, y, w, 18, Anim.mix(0xFF000000 | Theme.btn(), 0xFFFFFFFF, h ? 0.12f : 0f), true);
        Ui.center(c, textRenderer, s, x + w / 2, y + 5, TEXT, false);
    }

    private void drawList(DrawContext c, int mx, int my, int x, int y, int h, List<Extra4.Entry> items, int sel, int scroll, String off) {
        Gfx.rrect(c, x, y, listW, h, 0xFF000000 | Theme.card(), true);
        Gfx.border(c, x, y, listW, h, 0xFF000000 | Theme.line());
        int rows = h / ROWH;
        int acc = 0xFF000000 | Mods.accent();
        for (int r = 0; r < rows; r++) {
            int idx = scroll + r;
            if (idx > items.size()) break;
            int ry = y + r * ROWH;
            boolean hov = Gfx.in(mx, my, x, ry, listW, ROWH);
            if (idx == sel) {
                c.fill(x + 1, ry, x + listW - 1, ry + ROWH, Anim.mix(0xFF000000 | Theme.card(), acc, 0.30f));
                c.fill(x + 1, ry + 2, x + 3, ry + ROWH - 2, acc);
            }
            else if (hov) c.fill(x + 1, ry, x + listW - 1, ry + ROWH, 0x25FFFFFF);
            String s = idx == 0 ? off : items.get(idx - 1).label;
            boolean pre = idx > 0 && items.get(idx - 1).preset();
            if (pre) c.fill(x + 4, ry + 5, x + 7, ry + 8, acc);
            Ui.text(c, textRenderer, Ui.fit(textRenderer, s, listW - (pre ? 16 : 10)), x + (pre ? 11 : 5), ry + 3, idx == sel ? TEXT : DIM, false);
        }
        if (items.size() > 0 && !items.get(items.size() - 1).preset()) {
            // klasördeki PNG'ler var, ek bilgiye gerek yok
        } else {
            Ui.text(c, textRenderer, "Kendi PNG'ni klasöre at", x + 5, y + h - 12, 0xFF5A6070, false);
        }
    }

    // ---------- önizleme figürü (2B, ön/arka) ----------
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
            // {taban x, taban y, katman x, katman y, w, h, hedef x, hedef y}  (ön / arka)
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
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        var m = mod();
        double mx = click.x(), my = click.y();
        if (m == null) return true;
        int listH = ph - HEAD - FOOT, ty = py + HEAD;
        int lx = px + 8, rx = px + pw - 8 - listW;
        int rows = listH / ROWH;
        var mc = MinecraftClient.getInstance();

        if (Gfx.in(mx, my, lx, ty, listW, listH)) {
            int idx = scrollS + (int) ((my - ty) / ROWH);
            if (idx <= m.files.size() && (int) ((my - ty) / ROWH) < rows) {
                m.sSkin.value = idx;
                afterPick(mc, m);
            }
            return true;
        }
        if (Gfx.in(mx, my, rx, ty, listW, listH)) {
            int idx = scrollC + (int) ((my - ty) / ROWH);
            if (idx <= m.capes.size() && (int) ((my - ty) / ROWH) < rows) {
                m.sCape.value = idx;
                afterPick(mc, m);
            }
            return true;
        }
        int by = py + ph - FOOT + 6;
        if (Gfx.in(mx, my, px + 8, by, 96, 18)) {
            m.sModel.click(click.button() == 1);
            return true;
        }
        if (Gfx.in(mx, my, px + 110, by, 84, 18)) {
            m.rescan();
            loadPreview();
            note = m.files.size() + " skin, " + m.capes.size() + " pelerin bulundu";
            return true;
        }
        if (Gfx.in(mx, my, px + 200, by, 70, 18)) {
            java.util.Random rnd = new java.util.Random();
            if (!m.files.isEmpty()) m.sSkin.value = 1 + rnd.nextInt(m.files.size());
            if (!m.capes.isEmpty()) m.sCape.value = 1 + rnd.nextInt(m.capes.size());
            afterPick(mc, m);
            return true;
        }
        if (Gfx.in(mx, my, px + pw - 8 - 70, by, 70, 18)) {
            close();
            return true;
        }
        return true;
    }

    private void afterPick(MinecraftClient mc, Extra4.SkinChanger m) {
        if (m.sSkin.value > 0 || m.sCape.value > 0) m.enabled = true;
        m.applyNow(mc);
        loadPreview();
        note = "";
        Profiles.save();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        layout();
        var m = mod();
        if (m == null) return true;
        int rows = (ph - HEAD - FOOT) / ROWH;
        int dir = vAmount > 0 ? -1 : 1;
        if (mx < px + pw / 2.0) scrollS = Math.max(0, Math.min(Math.max(0, m.files.size() + 1 - rows), scrollS + dir));
        else scrollC = Math.max(0, Math.min(Math.max(0, m.capes.size() + 1 - rows), scrollC + dir));
        return true;
    }
}
