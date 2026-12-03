package com.example.hudmod;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Ana ekran arka plan temalarını seçme ekranı. */
public class MenuThemeScreen extends Screen {
    private final Screen parent;
    private int cols = 3, cw, chh, gap = 8, x0, y0;
    private final float[] hov = new float[MenuBg.IDS.length];

    public MenuThemeScreen(Screen parent) {
        super(Text.literal("Menü Temaları"));
        this.parent = parent;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void removed() { Profiles.save(); }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void close() { client.setScreen(parent); }

    private void layout() {
        int n = MenuBg.IDS.length, rows = (n + cols - 1) / cols;
        int availH = height - 78;
        int byW = (width - 40 - gap * (cols - 1)) / cols;
        int byH = (int) (((availH - gap * (rows - 1)) / (float) rows - 16) * 16f / 9f);
        cw = Math.max(40, Math.min(170, Math.min(byW, byH)));
        chh = cw * 9 / 16;
        int totalW = cols * cw + (cols - 1) * gap, totalH = rows * (chh + 16) + (rows - 1) * gap;
        x0 = (width - totalW) / 2;
        y0 = 40 + Math.max(0, (availH - totalH) / 2);
    }

    private int cardX(int i) { return x0 + (i % cols) * (cw + gap); }
    private int cardY(int i) { return y0 + (i / cols) * (chh + 16 + gap); }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        Anim.frame();
        layout();
        int cur = MenuBg.index();
        if (!MenuBg.full(c, cur, width, height)) {
            c.fillGradient(0, 0, width, height, 0xFF1B1F2A, 0xFF0B0D13);
        }
        c.fill(0, 0, width, height, 0x88000000);
        int acc = Mods.accent();
        Ui.center(c, textRenderer, "Menü Temaları", width / 2, 12, 0xFFFFFFFF, true);
        Ui.center(c, textRenderer, "Bir tema seç, ana ekran arka planı anında değişir", width / 2, 25, 0xFFAAB2C5, false);

        for (int i = 0; i < MenuBg.IDS.length; i++) {
            int x = cardX(i), y = cardY(i);
            boolean h = Gfx.in(mx, my, x, y, cw, chh + 16);
            hov[i] = Anim.to(hov[i], h ? 1f : 0f, 14f);
            int grow = Math.round(hov[i] * 2);
            Gfx.rrect(c, x - 2 - grow, y - 2 - grow, cw + 4 + grow * 2, chh + 20 + grow * 2, 0xE00B0D13, true);
            if (!MenuBg.thumb(c, i, x, y, cw, chh)) {
                c.fillGradient(x, y, x + cw, y + chh, 0xFF3A404E, 0xFF1A1D26);
                Ui.center(c, textRenderer, "Minecraft", x + cw / 2, y + chh / 2 - 4, 0xFFFFFFFF, false);
            }
            boolean sel = i == cur;
            if (sel) Gfx.border(c, x - 1, y - 1, cw + 2, chh + 2, 0xFF000000 | (acc & 0xFFFFFF));
            else if (h) Gfx.border(c, x - 1, y - 1, cw + 2, chh + 2, 0x99FFFFFF);
            Ui.center(c, textRenderer, MenuBg.NAMES[i], x + cw / 2, y + chh + 4, sel ? 0xFFFFFFFF : 0xFFB8BECC, false);
            if (sel) {
                Gfx.rrect(c, x + cw - 16, y + 3, 13, 13, 0xFF000000 | (acc & 0xFFFFFF), true);
                Ui.center(c, textRenderer, "v", x + cw - 9, y + 5, 0xFFFFFFFF, false);
            }
        }

        int bw = 90, bx = width / 2 - bw / 2, by = height - 26;
        boolean bh = Gfx.in(mx, my, bx, by, bw, 18);
        Gfx.rrect(c, bx, by, bw, 18, bh ? 0xFF4A5164 : 0xFF2A2F3C, true);
        Ui.center(c, textRenderer, "Geri", width / 2, by + 5, 0xFFFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        layout();
        if (Gfx.in(mx, my, width / 2 - 45, height - 26, 90, 18)) { Safe.click(); close(); return true; }
        for (int i = 0; i < MenuBg.IDS.length; i++) {
            if (Gfx.in(mx, my, cardX(i), cardY(i), cw, chh + 16)) {
                Safe.click();
                MenuBg.select(i);
                Profiles.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }
}
