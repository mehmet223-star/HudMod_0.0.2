package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.lang.reflect.RecordComponent;

/** Zıplama Halkaları (sadece görsel) ve profil kartı için oyuncu kafası. Paket/hitbox/reach ile ilgisi yoktur. */
final class Extra12 {
    private Extra12() {}

    static JumpMod jump;

    static void init() {
        jump = new JumpMod(false);
        jump.desc = "Zıpladığında veya yere indiğinde ayaklarının altında yayılan, renkli ve solan halka. Sadece görseldir.";
        jump.isNew = true;
        Mods.add(jump.at(0, 0, 0, 0), false);
    }

    static void overlay(DrawContext c, MinecraftClient mc, int sw, int sh) {
        if (jump != null && jump.active) jump.render(c, mc, sw, sh);
    }

    // ================= oyuncu kafası (profil kartı) =================
    static Identifier headId;
    private static int tries;

    /** Skin sorgusunda (her karede çağrılabilir, ucuz) yerel oyuncunun doku kimliğini bir kez yakalar. */
    static void capture(Object self, Object skinObj) {
        if (headId != null || skinObj == null || tries > 40) return;
        if (self != MinecraftClient.getInstance().player) return;
        tries++;
        try {
            headId = findId(skinObj, 0);
        } catch (Throwable ignored) {
            headId = null;
        }
    }

    private static Identifier findId(Object o, int depth) throws Exception {
        if (o == null || depth > 2) return null;
        if (o instanceof Identifier id) return id;
        Class<?> k = o.getClass();
        if (!k.isRecord()) return null;
        Identifier best = null;
        for (RecordComponent rc : k.getRecordComponents()) {
            var acc = rc.getAccessor();
            acc.setAccessible(true);
            Object v = acc.invoke(o);
            Identifier r = findId(v, depth + 1);
            if (r != null) {
                // gövde bileşeni içinde hem kimlik hem doku yolu olabilir: ".png" olanı tercih et
                if (best == null || r.getPath().endsWith(".png")) best = r;
                if (depth == 0) return best;
            }
            if (depth == 0) break;
        }
        return best;
    }

    /** size px karelik kafa (katman dahil). Doku yoksa baş harfli renkli kare. */
    static void head(DrawContext c, int x, int y, int size, String name) {
        if (headId != null) {
            var m = c.getMatrices();
            float s = size / 8f;
            m.pushMatrix();
            m.translate(x, y);
            m.scale(s, s);
            c.drawTexture(RenderPipelines.GUI_TEXTURED, headId, 0, 0, 8f, 8f, 8, 8, 64, 64);
            c.drawTexture(RenderPipelines.GUI_TEXTURED, headId, 0, 0, 40f, 8f, 8, 8, 64, 64);
            m.popMatrix();
        } else {
            c.fill(x, y, x + size, y + size, 0xFF000000 | (Mods.accent() & 0xFFFFFF));
            String ch = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            var tr = MinecraftClient.getInstance().textRenderer;
            Ui.center(c, tr, ch, x + size / 2, y + (size - 8) / 2, 0xFFFFFFFF, false);
        }
    }

    // ================= Zıplama Halkaları =================
    static final class JumpMod extends Mod {
        private static final int CAP = 6, SEG = 20;
        private final Setting sCol, sTheme, sSize, sDur, sTh, sJump, sLand;
        private final double[] rx = new double[CAP], ry = new double[CAP], rz = new double[CAP];
        private final long[] rt = new long[CAP];
        private final boolean[] rl = new boolean[CAP];
        private int head, count;
        private boolean wasGround = true;
        private int airTicks;

        JumpMod(boolean en) {
            super("jumpcircles", "Zıplama Halkaları", Cat.UTIL, Items.SLIME_BALL, false, en);
            interval = 1;
            sTheme = Setting.bool("theme", "Tema rengini kullan", true);
            sCol = Setting.color("col", "Renk (tema kapalıysa)", 5);
            sSize = Setting.num("size", "Boyut", 1, 4, 1, 2, " blok");
            sDur = Setting.num("dur", "Süre", 300, 1500, 100, 700, " ms");
            sTh = Setting.num("th", "Kalınlık", 1, 3, 1, 2, " px");
            sJump = Setting.bool("jump", "Zıplayınca", true);
            sLand = Setting.bool("land", "Yere inince", true);
            add(sTheme);
            add(sCol);
            add(sSize);
            add(sDur);
            add(sTh);
            add(sJump);
            add(sLand);
        }

        private void spawn(MinecraftClient mc, boolean land) {
            var p = mc.player;
            int i = head;
            head = (head + 1) % CAP;
            count = Math.min(CAP, count + 1);
            rx[i] = p.getX();
            ry[i] = p.getY() + 0.03;
            rz[i] = p.getZ();
            rt[i] = System.currentTimeMillis();
            rl[i] = land;
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) { airTicks = 0; wasGround = true; return; }
            boolean g = p.isOnGround();
            if (wasGround && !g && p.getVelocity().y > 0.1 && sJump.on()) spawn(mc, false);
            if (!g) airTicks++;
            if (!wasGround && g) {
                if (airTicks >= 4 && sLand.on()) spawn(mc, true);
                airTicks = 0;
            }
            wasGround = g;
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (count == 0 || mc.player == null || mc.world == null) return;
            if (!mc.options.getPerspective().isFirstPerson()) return;
            long now = System.currentTimeMillis();
            long dur = Math.max(100, sDur.value);
            int base = sTheme.on() ? (Mods.accent() & 0xFFFFFF) : (Mods.colorOf(sCol.value, 0xFF55FFFF) & 0xFFFFFF);
            Wire w = null;
            for (int k = 0; k < CAP; k++) {
                if (rt[k] == 0) continue;
                float t = (now - rt[k]) / (float) dur;
                if (t >= 1f) { rt[k] = 0; continue; }
                if (w == null) w = Wire.of(mc, sw, sh, Wire.partial());
                float e = 1f - (1f - t) * (1f - t) * (1f - t);
                double r = (rl[k] ? 0.4 : 0.25) + sSize.value * e * (rl[k] ? 1.0 : 0.85);
                int a = (int) (230 * (1f - t) * (1f - t));
                if (a < 6) continue;
                int col = (a << 24) | base;
                double px = rx[k] + r, pz = rz[k];
                for (int s = 1; s <= SEG; s++) {
                    double ang = s * (Math.PI * 2 / SEG);
                    double nx = rx[k] + Math.cos(ang) * r, nz = rz[k] + Math.sin(ang) * r;
                    w.seg(c, px, ry[k], pz, nx, ry[k], nz, col, sTh.value);
                    px = nx;
                    pz = nz;
                }
            }
        }
    }
}
