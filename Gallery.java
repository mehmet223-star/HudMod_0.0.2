package com.example.hudmod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Menüdeki Galeri sekmesi: screenshots klasöründeki görüntüleri küçük resim olarak gösterir, tıklayınca büyütür. */
final class Gallery {
    private Gallery() {}

    private static final int TW = 160, TH = 90, VW = 512, VH = 288, GAP = 6, MAXTEX = 24;
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "rift-gallery");
        t.setDaemon(true);
        return t;
    });

    static final class Shot {
        File file;
        String name;
        Identifier tex;
        volatile BufferedImage pending;
        volatile boolean loading, failed;
        long used;
    }

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static long scanAt;
    private static int counter;
    private static Shot viewing;
    private static Identifier viewTex;
    private static volatile BufferedImage viewPending;
    private static boolean viewLoading, confirmDel;
    private static String note = "";

    static boolean viewerOpen() { return viewing != null; }

    private static void scan() {
        long now = System.currentTimeMillis();
        if (now - scanAt < 3000 && !SHOTS.isEmpty()) return;
        scanAt = now;
        File dir = FabricLoader.getInstance().getGameDir().resolve("screenshots").toFile();
        File[] fs = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        if (fs == null) fs = new File[0];
        Arrays.sort(fs, Comparator.comparingLong(File::lastModified).reversed());
        List<Shot> old = new ArrayList<>(SHOTS);
        SHOTS.clear();
        for (int i = 0; i < Math.min(fs.length, 300); i++) {
            Shot s = null;
            for (Shot o : old) if (o.file.equals(fs[i])) { s = o; break; }
            if (s == null) {
                s = new Shot();
                s.file = fs[i];
                s.name = fs[i].getName().replaceAll("(?i)\\.png$", "");
            }
            SHOTS.add(s);
        }
    }

    private static int cols(int gw) { return gw >= 380 ? 4 : gw >= 280 ? 3 : 2; }
    private static int cellW(int gw) { int c = cols(gw); return (gw - 8 - (c - 1) * GAP) / c; }
    private static int cellH(int gw) { return cellW(gw) * TH / TW + 14; }

    static int totalHeight(int gw) {
        scan();
        int rows = (SHOTS.size() + cols(gw) - 1) / cols(gw);
        return rows * (cellH(gw) + GAP) + 4;
    }

    // ---------- yükleme ----------
    private static BufferedImage load(File f, int w, int h) throws Exception {
        BufferedImage src = ImageIO.read(f);
        if (src == null) throw new Exception("okunamadı");
        double sc = Math.max(w / (double) src.getWidth(), h / (double) src.getHeight());
        if (w == VW) sc = Math.min(w / (double) src.getWidth(), h / (double) src.getHeight());
        int dw = Math.max(1, (int) Math.round(src.getWidth() * sc)), dh = Math.max(1, (int) Math.round(src.getHeight() * sc));
        BufferedImage out = new BufferedImage(w == VW ? dw : w, w == VW ? dh : h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, (out.getWidth() - dw) / 2, (out.getHeight() - dh) / 2, dw, dh, null);
        g.dispose();
        return out;
    }

    private static Identifier upload(MinecraftClient mc, BufferedImage img, String key) {
        try {
            NativeImage ni = new NativeImage(img.getWidth(), img.getHeight(), false);
            for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) ni.setColorArgb(x, y, img.getRGB(x, y));
            Identifier id = Identifier.of("hudmod", key);
            var tm = mc.getTextureManager();
            try { tm.destroyTexture(id); } catch (Throwable ignored) {}
            tm.registerTexture(id, (net.minecraft.client.texture.AbstractTexture) Extra4.makeTexture(ni));
            return id;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void request(Shot s) {
        if (s.loading || s.failed || s.tex != null) return;
        s.loading = true;
        POOL.execute(() -> {
            try { s.pending = load(s.file, TW, TH); } catch (Throwable t) { s.failed = true; }
            s.loading = false;
        });
    }

    private static void trim(MinecraftClient mc) {
        int n = 0;
        for (Shot s : SHOTS) if (s.tex != null) n++;
        while (n > MAXTEX) {
            Shot old = null;
            for (Shot s : SHOTS) if (s.tex != null && s != viewing && (old == null || s.used < old.used)) old = s;
            if (old == null) break;
            try { mc.getTextureManager().destroyTexture(old.tex); } catch (Throwable ignored) {}
            old.tex = null;
            n--;
        }
    }

    // ---------- çizim ----------
    static void render(DrawContext c, TextRenderer tr, int gx, int gy, int gw, int gh, float scroll, int mx, int my, int accent) {
        scan();
        var mc = MinecraftClient.getInstance();
        if (SHOTS.isEmpty()) {
            Ui.text(c, tr, "Henüz ekran görüntüsü yok.", gx, gy + 8, 0xFF8A92A3, false);
            Ui.text(c, tr, "Oyunda F2 ile çek, burada görünür.", gx, gy + 20, 0xFF5E6575, false);
            return;
        }
        int cols = cols(gw), cw = cellW(gw), chh = cellH(gw), ih = cw * TH / TW;
        long now = System.currentTimeMillis();
        c.enableScissor(gx - 2, gy, gx + gw + 2, gy + gh);
        int made = 0;
        for (int i = 0; i < SHOTS.size(); i++) {
            Shot s = SHOTS.get(i);
            int x = gx + (i % cols) * (cw + GAP), y = gy + (i / cols) * (chh + GAP) - Math.round(scroll);
            if (y + chh < gy || y > gy + gh) continue;
            s.used = now;
            if (s.pending != null && made < 2) {
                s.tex = upload(mc, s.pending, "shot_" + (counter++));
                s.pending = null;
                made++;
                trim(mc);
            } else if (s.tex == null) request(s);
            boolean hov = Gfx.in(mx, my, x, y, cw, chh) && my >= gy && my <= gy + gh;
            Gfx.rrect(c, x, y, cw, chh, 0xFF000000 | Theme.card(), true);
            Gfx.border(c, x, y, cw, chh, hov ? (0xFF000000 | (accent & 0xFFFFFF)) : (0xFF000000 | Theme.line()));
            if (s.tex != null) {
                var m = c.getMatrices();
                m.pushMatrix();
                m.translate(x + 1, y + 1);
                m.scale((cw - 2) / (float) TW, (ih - 1) / (float) TH);
                c.drawTexture(RenderPipelines.GUI_TEXTURED, s.tex, 0, 0, 0f, 0f, TW, TH, TW, TH);
                m.popMatrix();
            } else {
                c.fill(x + 1, y + 1, x + cw - 1, y + ih, 0xFF11141B);
                Ui.center(c, tr, s.failed ? "Açılamadı" : "Yükleniyor...", x + cw / 2, y + ih / 2 - 4, 0xFF5E6575, false);
            }
            Ui.text(c, tr, Ui.fit(tr, s.name, cw - 8), x + 4, y + ih + 3, hov ? 0xFFE9EBF0 : 0xFF8A92A3, false);
        }
        c.disableScissor();
    }

    /** Büyük görünüm. Menü çiziminin en üstünde çağrılır. */
    static void renderViewer(DrawContext c, TextRenderer tr, int sw, int sh, int mx, int my, int accent) {
        if (viewing == null) return;
        var mc = MinecraftClient.getInstance();
        c.fill(0, 0, sw, sh, 0xE6000000);
        if (viewPending != null) {
            viewTex = upload(mc, viewPending, "shot_view");
            viewW = viewPending.getWidth();
            viewH = viewPending.getHeight();
            viewPending = null;
        }
        int maxW = sw - 24, maxH = sh - 52;
        if (viewTex != null) {
            float f = Math.min(maxW / (float) viewW, maxH / (float) viewH);
            int dw = Math.round(viewW * f), dh = Math.round(viewH * f);
            int x = (sw - dw) / 2, y = 10 + (maxH - dh) / 2;
            Gfx.border(c, x - 1, y - 1, dw + 2, dh + 2, 0x40FFFFFF);
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(x, y);
            m.scale(dw / (float) viewW, dh / (float) viewH);
            c.drawTexture(RenderPipelines.GUI_TEXTURED, viewTex, 0, 0, 0f, 0f, viewW, viewH, viewW, viewH);
            m.popMatrix();
        } else {
            Ui.center(c, tr, "Yükleniyor...", sw / 2, sh / 2 - 4, 0xFF8A92A3, false);
        }
        int by = sh - 28;
        String nm = Ui.fit(tr, viewing.name, sw / 2 - 20);
        Ui.text(c, tr, nm, 12, by + 8, 0xFFE9EBF0, false);
        if (!note.isEmpty()) Ui.text(c, tr, note, 12, by - 8, 0xFF8A92A3, false);
        int bw = 56;
        vbtn(c, tr, sw - 12 - bw, by, bw, confirmDel ? "Emin misin?" : "Sil", confirmDel ? 0xFFD64550 : 0xFF2A2F3C, mx, my);
        vbtn(c, tr, sw - 12 - bw * 2 - 6, by, bw, "Kapat", 0xFF000000 | (accent & 0xFFFFFF), mx, my);
    }

    private static int viewW = 1, viewH = 1;

    private static void vbtn(DrawContext c, TextRenderer tr, int x, int y, int w, String s, int base, int mx, int my) {
        boolean h = Gfx.in(mx, my, x, y, w, 18);
        Gfx.rrect(c, x, y, w, 18, Anim.mix(base, 0xFFFFFFFF, h ? 0.12f : 0f), true);
        boolean light = ((base >> 16 & 255) * 0.299 + (base >> 8 & 255) * 0.587 + (base & 255) * 0.114) > 150;
        Ui.center(c, tr, s, x + w / 2, y + 5, light ? 0xFF12141A : 0xFFE9EBF0, false);
    }

    // ---------- girdi ----------
    static void closeViewer() {
        viewing = null;
        confirmDel = false;
        note = "";
        var mc = MinecraftClient.getInstance();
        try { mc.getTextureManager().destroyTexture(Identifier.of("hudmod", "shot_view")); } catch (Throwable ignored) {}
        viewTex = null;
        viewPending = null;
    }

    /** Görüntüleyici açıkken tıklamayı işler. */
    static boolean clickViewer(double mx, double my, int sw, int sh) {
        if (viewing == null) return false;
        int by = sh - 28, bw = 56;
        if (Gfx.in(mx, my, sw - 12 - bw, by, bw, 18)) {
            if (!confirmDel) { confirmDel = true; return true; }
            boolean ok = viewing.file.delete();
            note = ok ? "" : "Silinemedi";
            if (ok) {
                SHOTS.remove(viewing);
                closeViewer();
            }
            return true;
        }
        confirmDel = false;
        if (Gfx.in(mx, my, sw - 12 - bw * 2 - 6, by, bw, 18)) { closeViewer(); return true; }
        return true;
    }

    /** Galeri ızgarasında tıklama. */
    static boolean click(double mx, double my, int gx, int gy, int gw, int gh, float scroll) {
        if (my < gy || my > gy + gh) return false;
        int cols = cols(gw), cw = cellW(gw), chh = cellH(gw);
        for (int i = 0; i < SHOTS.size(); i++) {
            int x = gx + (i % cols) * (cw + GAP), y = gy + (i / cols) * (chh + GAP) - Math.round(scroll);
            if (!Gfx.in(mx, my, x, y, cw, chh)) continue;
            Shot s = SHOTS.get(i);
            viewing = s;
            confirmDel = false;
            note = "";
            viewTex = null;
            viewLoading = true;
            POOL.execute(() -> {
                try { viewPending = load(s.file, VW, VH); } catch (Throwable t) { note = "Açılamadı"; }
                viewLoading = false;
            });
            return true;
        }
        return false;
    }
}
