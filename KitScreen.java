package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Kit Editörü: kayıtlı kitler, envanter düzeni önizlemesi, yer değiştirme, uygula. */
public class KitScreen extends Screen {
    private static final int TEXT = 0xFFE9EBF0, DIM = 0xFF858B99, SLOT = 20;

    private final Screen parent;
    private int px, py, pw, ph, listW, scroll, swapFrom = -1;
    private TextFieldWidget nameField;
    private String note = "";

    public KitScreen(Screen parent) {
        super(Text.literal("Kit Editörü"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Kits.load();
        layout();
        nameField = new TextFieldWidget(textRenderer, px + 8, py + ph - 26, 100, 16, Text.literal(""));
        nameField.setMaxLength(20);
        nameField.setText("Kit " + (Kits.ALL.size() + 1));
        addSelectableChild(nameField);
    }

    private void layout() {
        pw = Math.min(width - 16, 440);
        ph = Math.min(height - 16, 230);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        listW = Math.max(90, Math.min(130, pw / 3));
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override
    public void close() { MinecraftClient.getInstance().setScreen(parent); }

    private int gridX() { return px + listW + 20 + (pw - listW - 28 - 9 * SLOT) / 2; }
    private int gridY() { return py + 52; }

    /** Izgara hücresinden envanter indeksine: üstte 3 satır (9-35), altta hotbar (0-8). */
    private int slotAt(double mx, double my) {
        int gx = gridX(), gy = gridY();
        for (int r = 0; r < 4; r++) {
            for (int col = 0; col < 9; col++) {
                int x = gx + col * SLOT, y = gy + r * SLOT + (r == 3 ? 6 : 0);
                if (Gfx.in(mx, my, x, y, SLOT - 2, SLOT - 2)) return r == 3 ? col : 9 + r * 9 + col;
            }
        }
        return -1;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        layout();
        int acc = 0xFF000000 | Mods.accent();
        c.fill(0, 0, width, height, MenuBg.own(c, width, height) ? 0x70000000 : 0xB0000000);
        Gfx.rrect(c, px - 1, py - 1, pw + 2, ph + 3, 0x30000000, true);
        Gfx.rrect(c, px, py, pw, ph, 0xFF000000 | Theme.panel(), true);
        Gfx.border(c, px, py, pw, ph, 0xFF000000 | Theme.line());
        Gfx.rrect(c, px + 12, py + 11, 2, 11, acc, false);
        Ui.bold(c, textRenderer, "Kit Editörü", px + 19, py + 12, TEXT);

        // sol: kit listesi
        int lx = px + 8, ly = py + 34, lh = ph - 34 - 34;
        Gfx.rrect(c, lx, ly, listW, lh, 0xFF000000 | Theme.card(), true);
        Gfx.border(c, lx, ly, listW, lh, 0xFF000000 | Theme.line());
        int rows = lh / 14;
        if (Kits.ALL.isEmpty()) Ui.text(c, textRenderer, "Henüz kit yok", lx + 6, ly + 5, DIM, false);
        for (int r = 0; r < rows; r++) {
            int i = scroll + r;
            if (i >= Kits.ALL.size()) break;
            int ry = ly + r * 14;
            boolean hov = Gfx.in(mx, my, lx, ry, listW, 14);
            if (i == Kits.sel) {
                c.fill(lx + 1, ry, lx + listW - 1, ry + 14, Anim.mix(0xFF000000 | Theme.card(), acc, 0.30f));
                c.fill(lx + 1, ry + 2, lx + 3, ry + 12, acc);
            } else if (hov) c.fill(lx + 1, ry, lx + listW - 1, ry + 14, 0x25FFFFFF);
            Ui.text(c, textRenderer, Ui.fit(textRenderer, Kits.ALL.get(i).name, listW - 12), lx + 7, ry + 3, i == Kits.sel ? TEXT : DIM, false);
        }

        // sağ: önizleme
        Kits.Kit k = Kits.selected();
        int gx = gridX(), gy = gridY();
        Ui.bold(c, textRenderer, k == null ? "Kit seçilmedi" : k.name, gx, py + 34, TEXT);
        Ui.text(c, textRenderer, "Eşyaya, sonra başka kutuya tıkla: yer değiştirir", gx, py + 44, DIM, false);
        for (int r = 0; r < 4; r++) {
            for (int col = 0; col < 9; col++) {
                int inv = r == 3 ? col : 9 + r * 9 + col;
                int x = gx + col * SLOT, y = gy + r * SLOT + (r == 3 ? 6 : 0);
                boolean hov = Gfx.in(mx, my, x, y, SLOT - 2, SLOT - 2);
                int bg = inv == swapFrom ? Anim.mix(0xFF000000 | Theme.card(), acc, 0.45f) : Anim.mix(0xFF000000 | Theme.card(), 0xFFFFFFFF, hov ? 0.10f : 0f);
                Gfx.rrect(c, x, y, SLOT - 2, SLOT - 2, bg, true);
                Gfx.border(c, x, y, SLOT - 2, SLOT - 2, 0xFF000000 | Theme.line());
                if (k != null && !k.slots[inv].equals(Kits.AIR)) {
                    ItemStack st = Kits.stackOf(k.slots[inv]);
                    if (!st.isEmpty()) Extra8.icon(c, st, x + 1, y + 1, 16);
                }
            }
        }

        // alt çubuk
        int by = py + ph - 26;
        nameField.setX(px + 8);
        nameField.setY(by);
        nameField.setWidth(100);
        nameField.render(c, mx, my, delta);
        btn(c, mx, my, px + 112, by, 62, "Kaydet", true);
        btn(c, mx, my, px + 178, by, 62, "Uygula", false);
        btn(c, mx, my, px + 244, by, 44, "Sil", false);
        btn(c, mx, my, px + pw - 8 - 50, by, 50, "Geri", false);
        String info = note.isEmpty() ? "Kaydet: şu anki envanterini kaydeder" : note;
        Ui.text(c, textRenderer, Ui.fit(textRenderer, info, Math.max(30, pw - 300 - 62)), px + 294, by + 5, DIM, false);
    }

    private void btn(DrawContext c, int mx, int my, int x, int y, int w, String s, boolean primary) {
        boolean h = Gfx.in(mx, my, x, y, w, 18);
        int base = primary ? (0xFF000000 | Mods.accent()) : (0xFF000000 | Theme.btn());
        Gfx.rrect(c, x, y, w, 18, Anim.mix(base, 0xFFFFFFFF, h ? 0.12f : 0f), true);
        boolean light = primary && ((base >> 16 & 255) * 0.299 + (base >> 8 & 255) * 0.587 + (base & 255) * 0.114) > 150;
        Ui.center(c, textRenderer, s, x + w / 2, y + 5, light ? 0xFF12141A : TEXT, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        layout();
        int lx = px + 8, ly = py + 34, lh = ph - 34 - 34;
        if (Gfx.in(mx, my, lx, ly, listW, lh)) {
            int i = scroll + (int) ((my - ly) / 14);
            if (i >= 0 && i < Kits.ALL.size()) { Kits.sel = i; swapFrom = -1; }
            return true;
        }
        int s = slotAt(mx, my);
        if (s >= 0) {
            Kits.Kit k = Kits.selected();
            if (k == null) return true;
            if (swapFrom < 0) swapFrom = s;
            else {
                String t = k.slots[s]; k.slots[s] = k.slots[swapFrom]; k.slots[swapFrom] = t;
                swapFrom = -1;
                Kits.save();
            }
            return true;
        }
        int by = py + ph - 26;
        var mc = MinecraftClient.getInstance();
        if (Gfx.in(mx, my, px + 112, by, 62, 18)) {
            if (mc.player == null) { note = "Önce bir dünyaya gir"; return true; }
            String n = nameField.getText().trim();
            if (n.isEmpty()) n = "Kit " + (Kits.ALL.size() + 1);
            Kits.capture(mc, n);
            note = "Kaydedildi: " + n;
            nameField.setText("Kit " + (Kits.ALL.size() + 1));
            return true;
        }
        if (Gfx.in(mx, my, px + 178, by, 62, 18)) {
            Kits.Kit k = Kits.selected();
            if (k == null || mc.player == null) { note = "Kit ya da dünya yok"; return true; }
            close();
            Kits.apply(mc, k);
            return true;
        }
        if (Gfx.in(mx, my, px + 244, by, 44, 18)) { Kits.remove(Kits.sel); swapFrom = -1; note = "Silindi"; return true; }
        if (Gfx.in(mx, my, px + pw - 58, by, 50, 18)) { close(); return true; }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll = Math.max(0, Math.min(Math.max(0, Kits.ALL.size() - 1), scroll - (int) Math.signum(v)));
        return true;
    }
}
