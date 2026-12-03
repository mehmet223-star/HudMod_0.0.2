package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Yeni nesil modüller. Mods.init() sonunda init() ile kaydedilir. */
final class ExtraMods {
    private ExtraMods() {}

    static WaypointsMod waypoints;
    static AlertsMod alerts;
    static CrossMod cross;

    static double lastReach, lastDamage, totalDamage;
    static int pops, kills, deaths;
    private static boolean wasDead;
    private static final java.util.Map<LivingEntity, Long> hunted = new java.util.HashMap<>();
    static SneakMod sneak;
    static ScoreboardMod scoreboard;

    private static LivingEntity pend;
    private static float pendHp;
    private static long pendTick;
    private static double spX, spY, spZ;
    private static long spTick;

    // ---------- olaylar ----------
    static void onAttack(Entity e) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null) return;
        Vec3d eye = p.getEyePos();
        if (mc.crosshairTarget instanceof EntityHitResult er && er.getEntity() == e) lastReach = er.getPos().distanceTo(eye);
        else lastReach = e.getBoundingBox().getCenter().distanceTo(eye);
        if (e instanceof LivingEntity le) {
            pend = le;
            pendHp = le.getHealth() + le.getAbsorptionAmount();
            pendTick = HudMod.tick;
            hunted.put(le, HudMod.tick);
        }
    }

    static void tick(MinecraftClient mc) {
        if (pend != null && HudMod.tick - pendTick >= 4) {
            float now = pend.getHealth() + pend.getAbsorptionAmount();
            float d = pendHp - now;
            if (d > 0) { lastDamage = d; totalDamage += d; }
            pend = null;
        }
        var p = mc.player;
        if (p != null) {
            boolean d = p.isDead() || p.getHealth() <= 0f;
            if (d && !wasDead) deaths++;
            wasDead = d;
        }
        if (!hunted.isEmpty()) {
            var it = hunted.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                LivingEntity le = e.getKey();
                if (le.isDead() || le.getHealth() <= 0f) { kills++; it.remove(); }
                else if (HudMod.tick - e.getValue() > 100) it.remove();
            }
        }
    }

    // ---------- kayıt ----------
    static void init() {
        // --- bilgi HUD'ları ---
        Mods.add(Mods.t("speed", "Hız", Mod.Cat.HUD, Items.FEATHER, false, 2, (mc, t) -> {
            var p = mc.player;
            if (p == null) { t.set(t.fmt("Hız", "0.00 b/sn")); return; }
            double x = p.getX(), y = p.getY(), z = p.getZ();
            long tk = HudMod.tick;
            double v = 0;
            if (spTick > 0 && tk > spTick) {
                double dx = x - spX, dy = y - spY, dz = z - spZ;
                double d = t.s("hor").on() ? Math.sqrt(dx * dx + dz * dz) : Math.sqrt(dx * dx + dy * dy + dz * dz);
                v = d / ((tk - spTick) / 20.0);
            }
            spX = x; spY = y; spZ = z; spTick = tk;
            t.set(t.fmt("Hız", Mods.f(v, 2) + " b/sn"));
        }, Setting.bool("hor", "Sadece yatay hız", true)).at(0, 0, 4, 94), false);

        Mods.add(Mods.t("ram", "RAM", Mod.Cat.HUD, Items.REDSTONE, false, 20, (mc, t) -> {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
            t.autoColor = Mods.hi(-(used * 100f / Math.max(1, max)), -70, -85, -95);
            t.set(t.fmt("RAM", used + "/" + max + " MB"));
        }).at(0, 0, 4, 112), true);

        Mods.add(Mods.t("clock", "Saat", Mod.Cat.HUD, Items.CLOCK, false, 10, (mc, t) -> {
            String pat = t.s("sec").on() ? "HH:mm:ss" : "HH:mm";
            t.set(t.fmt("Saat", LocalTime.now().format(DateTimeFormatter.ofPattern(pat))));
        }, Setting.bool("sec", "Saniye göster", false)).at(0, 0, 4, 130), false);

        Mods.add(new Extra8.DurMod(false).at(0, 0, 4, 148), false);

        Mods.add(new PotionMod(false).at(2, 0, 4, 80), false);

        // --- PvP ---
        Mods.add(Mods.t("damage", "Hasar", Mod.Cat.PVP, Items.IRON_SWORD, false, 4, (mc, t) ->
                t.set(t.fmt("Son", Mods.f(lastDamage, 1)), t.fmt("Toplam", Mods.f(totalDamage, 1)))).at(2, 1, 6, -10), false);

        Mods.add(Mods.t("reach", "Reach", Mod.Cat.PVP, Items.ARROW, false, 4, (mc, t) -> {
            t.autoColor = lastReach > 3.0 ? 0xFFFFD34D : 0xFFFFFFFF;
            t.set(t.fmt("Reach", Mods.f(lastReach, 2)));
        }).at(2, 1, 6, 22), true);

        Mods.add(new Extra8.PopMod(false).at(2, 1, 6, 40), false);

        Mods.add(new StatsMod(false).at(2, 1, 6, 66), false);
        Mods.add(new GraphMod(false).at(0, 0, 4, 168), true);

        // Uyarılar modülü kaldırıldı (kullanıcı isteği); alerts null kalır.
        alerts = null;

        cross = new CrossMod(false);
        Mods.add(cross.at(0, 0, 0, 0), false);

        // --- araçlar ---
        waypoints = new WaypointsMod(true);
        Mods.add(waypoints.at(0, 0, 0, 0), false);
        Mods.add(new SnapMod(false).at(0, 0, 0, 0), false);
        sneak = new SneakMod(false);
        Mods.add(sneak.at(0, 0, 0, 0), false);
        scoreboard = new ScoreboardMod(false);
        Mods.add(scoreboard.at(2, 1, 0, 0), false);
        Mods.add(new BoostMod(false).at(0, 0, 0, 0), false);
    }

    // ================= K/D istatistik =================
    static final class StatsMod extends TextMod {
        StatsMod(boolean en) {
            super("stats", "K/D İstatistik", Cat.PVP, Items.NETHERITE_SWORD, en, 10, (mc, t) -> {
                List<String> l = new ArrayList<>();
                l.add(t.fmt("Kill", String.valueOf(kills)));
                l.add(t.fmt("Ölüm", String.valueOf(deaths)));
                if (t.s("kd").on()) l.add(t.fmt("K/D", Mods.f(deaths == 0 ? kills : kills / (double) deaths, 2)));
                t.set(l.toArray(new String[0]));
            }, Setting.bool("kd", "K/D oranını göster", true));
        }

        @Override
        public void onEnable(MinecraftClient mc) {
            kills = 0;
            deaths = 0;
            hunted.clear();
        }
    }

    // ================= FPS grafiği =================
    static final class GraphMod extends Mod {
        private final Setting sW, sH, sNum;

        GraphMod(boolean en) {
            super("fpsgraph", "FPS Grafiği", Cat.HUD, Items.PAINTING, true, en);
            interval = 2;
            sW = Setting.num("w", "Genişlik", 40, 120, 10, 100, " px");
            sH = Setting.num("h", "Yükseklik", 20, 80, 5, 36, " px");
            sNum = Setting.bool("num", "FPS sayısını göster", true);
            add(sW);
            add(sH);
            add(sNum);
            cw = 100;
            ch = 36;
        }

        @Override
        protected void refresh(MinecraftClient mc) {
            cw = sW.value;
            ch = sH.value;
        }

        private static int barH(float ms, int h) { return (int) Math.min(h, Math.max(1, ms / 33.3f * h)); }

        private static int barCol(float ms, boolean auto, int color) {
            if (!auto) return color;
            return ms <= 16.7f ? 0xFF55FF55 : ms <= 33.4f ? 0xFFFFFF55 : 0xFFFF5555;
        }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            boolean auto = sColor.value == Setting.AUTO;
            int w = cw, h = ch, i = 0;
            // aynı yükseklik ve renkteki yan yana çubuklar tek fill ile çizilir
            while (i < w) {
                float ms = FrameStats.get(w - 1 - i);
                if (ms <= 0) { i++; continue; }
                int bh = barH(ms, h), col = fa(barCol(ms, auto, color));
                int j = i + 1;
                while (j < w) {
                    float m2 = FrameStats.get(w - 1 - j);
                    if (m2 <= 0 || barH(m2, h) != bh || fa(barCol(m2, auto, color)) != col) break;
                    j++;
                }
                c.fill(x + i, y + h - bh, x + j, y + h, col);
                i = j;
            }
            if (sNum.on()) Ui.text(c, tr, String.valueOf(MinecraftClient.getInstance().getCurrentFps()), x + 2, y + 1, color, true);
        }
    }

    // ================= Toggle Sneak =================
    static final class SneakMod extends Mod {
        private boolean toggled;

        SneakMod(boolean en) {
            super("togglesneak", "Toggle Sneak", Cat.UTIL, Items.LEATHER_LEGGINGS, false, en);
        }

        /** Tick başında çağrılır (girdi okunmadan önce). Tuşa her basış durumu tersine çevirir. */
        void startTick(MinecraftClient mc) {
            var k = mc.options.sneakKey;
            if (mc.player == null || mc.currentScreen != null) return;
            while (k.wasPressed()) toggled = !toggled;
            k.setPressed(toggled);
        }

        @Override
        public void onDisable(MinecraftClient mc) {
            toggled = false;
            mc.options.sneakKey.setPressed(false);
        }
    }

    // ================= Scoreboard =================
    /** Vanilla skor tablosunu taşır. HUD editöründe yer tutucu kutu sürüklenir; varsayılan konum sağ-orta. */
    static final class ScoreboardMod extends Mod {
        final Setting sShow;

        ScoreboardMod(boolean en) {
            super("scoreboard", "Scoreboard", Cat.HUD, Items.OAK_SIGN, true, en);
            sShow = Setting.bool("show", "Göster", true);
            add(sShow);
            cw = 92;
            ch = 70;
        }

        /** Sadece boyut ayarı eklenir; arkaplan/yazı ayarları bu modülde anlamsız. */
        @Override
        public void finish() {
            settings.add(Setting.num("scale", "Boyut", 50, 150, 10, 100, "%"));
            sScale = s("scale");
        }

        @Override
        public float scale() { return sScale.value / 100f; }

        /** Normal oyunda bir şey çizmez; sadece editörde yer tutucu gösterir. */
        @Override
        public void render(DrawContext c, TextRenderer tr, int x, int y, boolean editor) {
            if (!editor) return;
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(x, y);
            float s = scale();
            m.scale(s, s);
            Gfx.rrect(c, 0, 0, cw + 8, ch + 8, 0xB00C0C14, true);
            Ui.text(c, tr, "Skor tablosu", 6, 6, 0xFFFFFFFF, false);
            for (int i = 0; i < 5; i++) c.fill(6, 20 + i * 10, cw + 2 - (i % 2) * 20, 26 + i * 10, 0x33FFFFFF);
            m.popMatrix();
        }
    }

    // ================= İksir etkileri =================
    static final class PotionMod extends Mod {
        private String[] names = new String[0], times = new String[0];
        private int[] cols = new int[0];
        private final Setting sHide;

        PotionMod(boolean en) {
            super("potions", "İksir Etkileri", Cat.HUD, Items.POTION, true, en);
            interval = 5;
            sHide = Setting.bool("hideinf", "Sonsuz etkileri gizle", true);
            add(sHide);
            cw = 60;
            ch = 9;
        }

        @Override
        protected void refresh(MinecraftClient mc) {
            List<String> n = new ArrayList<>(), t = new ArrayList<>();
            List<Integer> c = new ArrayList<>();
            var p = mc.player;
            if (p != null) {
                for (StatusEffectInstance e : p.getStatusEffects()) {
                    if (e.isInfinite() && sHide.on()) continue;
                    String nm = e.getEffectType().value().getName().getString();
                    if (e.getAmplifier() > 0) nm += " " + (e.getAmplifier() + 1);
                    int ticks = e.getDuration();
                    n.add(nm);
                    t.add(e.isInfinite() ? "**:**" : String.format("%d:%02d", ticks / 1200, (ticks / 20) % 60));
                    c.add(0xFF000000 | e.getEffectType().value().getColor());
                    if (n.size() >= 8) break;
                }
            }
            if (n.isEmpty()) { n.add("Etki yok"); t.add(""); c.add(0xFF858B99); }
            names = n.toArray(new String[0]);
            times = t.toArray(new String[0]);
            cols = new int[c.size()];
            for (int i = 0; i < cols.length; i++) cols[i] = c.get(i);
            TextRenderer tr = mc.textRenderer;
            int w = 0;
            for (int i = 0; i < names.length; i++) w = Math.max(w, Ui.w(tr, names[i]) + 10 + Ui.w(tr, times[i]));
            cw = Math.max(60, w);
            ch = names.length * 10 - 1;
        }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            for (int i = 0; i < names.length; i++) {
                Ui.text(c, tr, names[i], x, y + i * 10, fa(cols[i]), shadow);
                if (!times[i].isEmpty()) Ui.text(c, tr, times[i], x + cw - Ui.w(tr, times[i]), y + i * 10, color, shadow);
            }
        }
    }

    // ================= Snaplook =================
    static final class SnapMod extends Mod {
        private final Setting sView;
        private boolean held;
        private String prev = "FIRST_PERSON";

        SnapMod(boolean en) {
            super("snaplook", "Snaplook", Cat.UTIL, Items.PLAYER_HEAD, false, en);
            sView = Setting.choice("view", "Bakış", 0, "Arkama bak (ön görünüm)", "Arka görünüm");
            add(sView);
        }

        private static void setPersp(MinecraftClient mc, String name) {
            var cur = mc.options.getPerspective();
            for (var e : cur.getDeclaringClass().getEnumConstants()) {
                if (e.name().equals(name)) { mc.options.setPerspective(e); return; }
            }
        }

        @Override
        public void onTick(MinecraftClient mc) {
            boolean down = HudMod.snapKey != null && HudMod.snapKey.isPressed() && mc.currentScreen == null;
            if (down && !held) {
                prev = mc.options.getPerspective().name();
                setPersp(mc, sView.value == 0 ? "THIRD_PERSON_FRONT" : "THIRD_PERSON_BACK");
                held = true;
            } else if (!down && held) {
                setPersp(mc, prev);
                held = false;
            }
        }

        @Override
        public void onDisable(MinecraftClient mc) {
            if (held) { setPersp(mc, prev); held = false; }
        }
    }

    // ================= Uyarılar =================
    /** Her uyarı olay başına bir kez, kısa süre gösterilir; sürekli tekrar etmez. */
    static final class AlertsMod extends Mod {
        private static final String[] PN = {"Kask", "Göğüslük", "Pantolon", "Bot"};
        private static final EquipmentSlot[] SL = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        private final Setting sLow, sHp, sVig, sSnd, sTotem, sArmor, sArmorPct;
        private String msg = "";
        private int msgCol = 0xFFFFFFFF, lastTotems = -1;
        private long msgStart, msgUntil, lastAlert;
        private boolean lowArmed = true;
        private final boolean[] armLow = new boolean[4];

        AlertsMod(boolean en) {
            super("alerts", "Uyarılar", Cat.PVP, Items.BELL, false, en);
            sLow = Setting.bool("low", "Düşük can uyarısı", true);
            sHp = Setting.num("hp", "Can eşiği", 1, 10, 1, 3, " kalp");
            sVig = Setting.bool("vig", "Uyarıda ekran kenarını kızart", false);
            sSnd = Setting.bool("snd", "Uyarı sesi", false);
            sTotem = Setting.bool("totem", "Totem bitti uyarısı", true);
            sArmor = Setting.bool("armor", "Zırh dayanıklılık uyarısı", true);
            sArmorPct = Setting.num("armorPct", "Zırh eşiği", 5, 50, 5, 15, "%");
            add(sLow); add(sHp); add(sVig); add(sSnd); add(sTotem); add(sArmor); add(sArmorPct);
        }

        /** Uyarıyı gösterir. Çok yakın zamanda başka uyarı verildiyse false döner (tekrar denenir). */
        private boolean alert(MinecraftClient mc, String text, int col, long ms) {
            long now = System.currentTimeMillis();
            if (now - lastAlert < 1500) return false;
            lastAlert = now;
            msg = text;
            msgCol = col;
            msgStart = now;
            msgUntil = now + ms;
            if (sSnd.on()) mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.2f));
            return true;
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null) { lowArmed = true; return; }
            float lim = sHp.value * 2f;
            if (sLow.on() && !p.isDead()) {
                if (p.getHealth() <= lim) {
                    if (lowArmed && alert(mc, "DÜŞÜK CAN", 0xFFFF5555, 2000)) lowArmed = false;
                } else if (p.getHealth() > lim + 4f) {
                    lowArmed = true;
                }
            } else if (p.isDead()) {
                lowArmed = true;
            }
            if (sTotem.on()) {
                int n = Mods.count(p, Items.TOTEM_OF_UNDYING);
                if (lastTotems > 0 && n == 0) alert(mc, "TOTEM BİTTİ", 0xFFFFD34D, 2000);
                lastTotems = n;
            }
            if (sArmor.on()) {
                for (int i = 0; i < 4; i++) {
                    ItemStack s = p.getEquippedStack(SL[i]);
                    if (s.isEmpty() || !s.isDamageable()) { armLow[i] = false; continue; }
                    int pct = (int) Math.round((s.getMaxDamage() - s.getDamage()) * 100.0 / s.getMaxDamage());
                    if (pct <= sArmorPct.value) {
                        if (!armLow[i] && alert(mc, "ZIRH DÜŞÜK: " + PN[i] + " %" + pct, 0xFFFF8A3D, 2000)) armLow[i] = true;
                    } else if (pct > sArmorPct.value + 10) {
                        armLow[i] = false;
                    }
                }
            }
        }

        void render(DrawContext c, TextRenderer tr, int sw, int sh) {
            long now = System.currentTimeMillis();
            if (msgUntil <= now) return;
            float in = Math.min(1f, (now - msgStart) / 150f);
            float out = Math.min(1f, (msgUntil - now) / 500f);
            float a = Math.min(in, out);
            if (a <= 0.05f) return;
            if (sVig.on()) {
                for (int i = 0; i < 6; i++) {
                    int al = Math.min(160, (int) ((6 - i) * 10 * a));
                    int col = (al << 24) | 0xE01010;
                    int o = i * 4;
                    c.fill(o, o, sw - o, o + 4, col);
                    c.fill(o, sh - o - 4, sw - o, sh - o, col);
                    c.fill(o, o + 4, o + 4, sh - o - 4, col);
                    c.fill(sw - o - 4, o + 4, sw - o, sh - o - 4, col);
                }
            }
            Ui.spacedCenter(c, tr, msg, sw / 2, sh / 4, (Math.round(255 * a) << 24) | (msgCol & 0xFFFFFF), true);
        }
    }

    // ================= Crosshair =================
    static final class CrossMod extends Mod {
        private final Setting sShape, sSize, sGap, sThick, cCol, sOl, sTgt, sCust, sR, sG, sB, sAlpha, sDyn;

        CrossMod(boolean en) {
            super("crosshair", "Crosshair", Cat.HUD, Items.SPECTRAL_ARROW, false, en);
            sShape = Setting.choice("shape", "Şekil", 0, "Artı", "Nokta", "Kare", "Çarpı", "Daire",
                    "Artı + Nokta", "T Şekli", "Elmas", "Köşeler", "Hedef", "Ok (^)", "Yatay Çizgi", "Yıldız", "Çift Halka", "Üçgen", "Dört Nokta", "Parantez");
            sSize = Setting.num("size", "Boyut", 1, 20, 1, 5, " px");
            sGap = Setting.num("gap", "Boşluk", 0, 12, 1, 2, " px");
            sThick = Setting.num("thick", "Kalınlık", 1, 4, 1, 1, " px");
            cCol = Setting.color("col", "Renk", 0);
            sOl = Setting.bool("ol", "Siyah kenar", true);
            sTgt = Setting.bool("tgt", "Oyuncuya bakınca kırmızı yap", false);
            sCust = Setting.bool("cust", "Özel renk (RGB) kullan", false);
            sR = Setting.num("cr", "Kırmızı", 0, 255, 5, 255, "");
            sG = Setting.num("cg", "Yeşil", 0, 255, 5, 255, "");
            sB = Setting.num("cb", "Mavi", 0, 255, 5, 255, "");
            sAlpha = Setting.num("calpha", "Saydamlık", 20, 100, 5, 100, "%");
            sDyn = Setting.bool("dyn", "Koşarken / havadayken aç", false);
            add(sShape); add(sSize); add(sGap); add(sThick); add(cCol); add(sCust); add(sR); add(sG); add(sB);
            add(sAlpha); add(sOl); add(sTgt); add(sDyn);
        }

        void draw(DrawContext c, int sw, int sh) {
            int cx = sw / 2, cy = sh / 2, s = sSize.value, g = sGap.value, t = sThick.value;
            if (sDyn.on()) {
                var pl = MinecraftClient.getInstance().player;
                if (pl != null) g += (pl.isSprinting() ? 2 : 0) + (pl.isOnGround() ? 0 : 3);
            }
            int col = sCust.on() ? (0xFF000000 | (sR.value << 16) | (sG.value << 8) | sB.value) : Mods.colorOf(cCol.value, 0xFFFFFFFF);
            if (sTgt.on()) {
                var ct = MinecraftClient.getInstance().crosshairTarget;
                if (ct != null && ct.getType() == net.minecraft.util.hit.HitResult.Type.ENTITY) col = 0xFFFF5555;
            }
            int al = Math.round(sAlpha.value * 2.55f);
            int off = t / 2;
            List<int[]> r = new ArrayList<>();
            switch (sShape.value) {
                case 0 -> {
                    r.add(new int[]{cx - off - g - s, cy - off, cx - off - g, cy - off + t});
                    r.add(new int[]{cx - off + t + g, cy - off, cx - off + t + g + s, cy - off + t});
                    r.add(new int[]{cx - off, cy - off - g - s, cx - off + t, cy - off - g});
                    r.add(new int[]{cx - off, cy - off + t + g, cx - off + t, cy - off + t + g + s});
                }
                case 1 -> {
                    int d = Math.max(2, s / 2);
                    r.add(new int[]{cx - d / 2, cy - d / 2, cx - d / 2 + d, cy - d / 2 + d});
                }
                case 2 -> {
                    int h = s + g;
                    r.add(new int[]{cx - h, cy - h, cx + h, cy - h + t});
                    r.add(new int[]{cx - h, cy + h - t, cx + h, cy + h});
                    r.add(new int[]{cx - h, cy - h + t, cx - h + t, cy + h - t});
                    r.add(new int[]{cx + h - t, cy - h + t, cx + h, cy + h - t});
                }
                case 3 -> {
                    for (int i = 0; i < s; i++) {
                        int d = g + i;
                        r.add(new int[]{cx + d, cy + d, cx + d + t, cy + d + t});
                        r.add(new int[]{cx - d - t, cy + d, cx - d, cy + d + t});
                        r.add(new int[]{cx + d, cy - d - t, cx + d + t, cy - d});
                        r.add(new int[]{cx - d - t, cy - d - t, cx - d, cy - d});
                    }
                }
                case 4 -> ring(r, cx, cy, g + s, t);
                case 5 -> { plus(r, cx, cy, off, t, g, s, true, true); dot(r, cx, cy, t); }
                case 6 -> plus(r, cx, cy, off, t, g, s, false, true);
                case 7 -> {
                    int rad = g + s;
                    for (int i = -rad; i <= rad; i++) {
                        int dy = rad - Math.abs(i);
                        r.add(new int[]{cx + i, cy + dy, cx + i + t, cy + dy + t});
                        if (dy != 0) r.add(new int[]{cx + i, cy - dy, cx + i + t, cy - dy + t});
                    }
                }
                case 8 -> {
                    int h = g + s;
                    for (int sx = -1; sx <= 1; sx += 2) {
                        for (int sy = -1; sy <= 1; sy += 2) {
                            int px = cx + sx * h, py = cy + sy * h;
                            int hx = px - sx * s, vy = py - sy * s;
                            r.add(new int[]{Math.min(px, hx), py, Math.max(px, hx) + t, py + t});
                            r.add(new int[]{px, Math.min(py, vy), px + t, Math.max(py, vy) + t});
                        }
                    }
                }
                case 9 -> { ring(r, cx, cy, g + s, t); dot(r, cx, cy, t); }
                case 10 -> {
                    int y0 = cy - s / 2;
                    for (int i = 0; i <= s; i++) {
                        r.add(new int[]{cx - i, y0 + i, cx - i + t, y0 + i + t});
                        if (i != 0) r.add(new int[]{cx + i, y0 + i, cx + i + t, y0 + i + t});
                    }
                }
                case 11 -> plus(r, cx, cy, off, t, g, s, true, false);
                case 13 -> { ring(r, cx, cy, g + s, t); ring(r, cx, cy, Math.max(1, (g + s) / 2), t); }
                case 14 -> {
                    int h = g + s;
                    for (int i = 0; i <= h * 2; i++) {
                        r.add(new int[]{cx - h + i, cy + h, cx - h + i + 1, cy + h + t});
                    }
                    for (int i = 0; i <= h * 2; i++) {
                        int xx = cx - h + i / 2;
                        r.add(new int[]{xx, cy + h - i, xx + t, cy + h - i + t});
                        r.add(new int[]{cx + h - i / 2, cy + h - i, cx + h - i / 2 + t, cy + h - i + t});
                    }
                }
                case 15 -> {
                    int h = g + s;
                    int d = Math.max(2, t + 1);
                    r.add(new int[]{cx - h, cy - d / 2, cx - h + d, cy - d / 2 + d});
                    r.add(new int[]{cx + h - d, cy - d / 2, cx + h, cy - d / 2 + d});
                    r.add(new int[]{cx - d / 2, cy - h, cx - d / 2 + d, cy - h + d});
                    r.add(new int[]{cx - d / 2, cy + h - d, cx - d / 2 + d, cy + h});
                }
                case 16 -> {
                    int h = g + s, sv = Math.max(2, s / 2);
                    r.add(new int[]{cx - h, cy - h, cx - h + t, cy + h});
                    r.add(new int[]{cx + h - t, cy - h, cx + h, cy + h});
                    r.add(new int[]{cx - h, cy - h, cx - h + sv, cy - h + t});
                    r.add(new int[]{cx - h, cy + h - t, cx - h + sv, cy + h});
                    r.add(new int[]{cx + h - sv, cy - h, cx + h, cy - h + t});
                    r.add(new int[]{cx + h - sv, cy + h - t, cx + h, cy + h});
                }
                default -> {
                    plus(r, cx, cy, off, t, g, s, true, true);
                    for (int i = 0; i < Math.max(2, s / 2); i++) {
                        int d = g + i;
                        r.add(new int[]{cx + d, cy + d, cx + d + t, cy + d + t});
                        r.add(new int[]{cx - d - t, cy + d, cx - d, cy + d + t});
                        r.add(new int[]{cx + d, cy - d - t, cx + d + t, cy - d});
                        r.add(new int[]{cx - d - t, cy - d - t, cx - d, cy - d});
                    }
                }
            }
            col = (al << 24) | (col & 0xFFFFFF);
            if (sOl.on()) for (int[] q : r) c.fill(q[0] - 1, q[1] - 1, q[2] + 1, q[3] + 1, al << 24);
            for (int[] q : r) c.fill(q[0], q[1], q[2], q[3], col);
        }

        private static void ring(List<int[]> r, int cx, int cy, int rad, int t) {
            for (int i = 0; i < 28; i++) {
                double an = i * Math.PI * 2 / 28;
                int x = cx + (int) Math.round(Math.cos(an) * rad), y = cy + (int) Math.round(Math.sin(an) * rad);
                r.add(new int[]{x, y, x + t, y + t});
            }
        }

        private static void dot(List<int[]> r, int cx, int cy, int t) {
            int d = Math.max(1, t);
            r.add(new int[]{cx - d / 2, cy - d / 2, cx - d / 2 + d, cy - d / 2 + d});
        }

        /** Artı kolları: yatay ve/veya dikey; dikeyde üst kol istenmezse T şekli olur. */
        private static void plus(List<int[]> r, int cx, int cy, int off, int t, int g, int s, boolean up, boolean down) {
            r.add(new int[]{cx - off - g - s, cy - off, cx - off - g, cy - off + t});
            r.add(new int[]{cx - off + t + g, cy - off, cx - off + t + g + s, cy - off + t});
            if (up && down) r.add(new int[]{cx - off, cy - off - g - s, cx - off + t, cy - off - g});
            if (down) r.add(new int[]{cx - off, cy - off + t + g, cx - off + t, cy - off + t + g + s});
        }
    }

    // ================= Waypoint =================
    static final class WaypointsMod extends Mod {
        private final Setting sDist, sMax, sSize, sAuto, sEdge;
        private boolean dead;
        private String deathMsg = "";

        WaypointsMod(boolean en) {
            super("waypoints", "Waypoint", Cat.UTIL, Items.MAP, false, en);
            sDist = Setting.bool("dist", "Mesafeyi göster", true);
            sMax = Setting.num("max", "En fazla mesafe (0 = sınırsız)", 0, 5000, 100, 0, " b");
            sSize = Setting.num("size", "İşaret boyutu", 50, 200, 10, 100, "%");
            sAuto = Setting.bool("auto", "Ölüm noktasını otomatik kaydet", true);
            sEdge = Setting.bool("edge", "Ekran dışındakileri kenarda göster", true);
            add(sDist); add(sMax); add(sSize); add(sAuto); add(sEdge);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            boolean d = p.isDead() || p.getHealth() <= 0f;
            if (d && !dead) {
                dead = true;
                if (sAuto.on()) {
                    var w = Waypoints.addHere(mc, null, true);
                    if (w != null) deathMsg = "[Rift] Ölüm noktası kaydedildi: " + w.x + " " + w.y + " " + w.z;
                }
            } else if (!d && dead) {
                dead = false;
                if (!deathMsg.isEmpty()) { p.sendMessage(Text.literal(deathMsg), false); deathMsg = ""; }
            }
        }

        private static double wrap(double d) {
            while (d > 180) d -= 360;
            while (d < -180) d += 360;
            return d;
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            List<Waypoints.WP> list = Waypoints.list(mc);
            if (list.isEmpty()) return;
            TextRenderer tr = mc.textRenderer;
            double ex = p.getX(), ey = p.getEyeY(), ez = p.getZ();
            float yaw = p.getYaw(), pitch = p.getPitch();
            double fov = mc.options.getFov().getValue();
            double tanV = Math.tan(Math.toRadians(fov) / 2), tanH = tanV * sw / (double) sh;
            float scale = sSize.value / 100f;
            var mat = c.getMatrices();

            for (Waypoints.WP wp : list) {
                if (!wp.show) continue;
                double dx = wp.x + 0.5 - ex, dy = wp.y + 1.0 - ey, dz = wp.z + 0.5 - ez;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (sMax.value > 0 && dist > sMax.value) continue;
                double yawTo = Math.toDegrees(Math.atan2(-dx, dz));
                double pitchTo = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
                double dYaw = wrap(yawTo - yaw), dPitch = pitchTo - pitch;
                boolean behind = Math.abs(dYaw) >= 89;
                double nx = behind ? (dYaw > 0 ? 5 : -5) : Math.tan(Math.toRadians(dYaw)) / tanH;
                double ny = Math.tan(Math.toRadians(Math.max(-85, Math.min(85, dPitch)))) / tanV;
                double sx = sw / 2.0 + nx * sw / 2.0, sy = sh / 2.0 + ny * sh / 2.0;
                int m = 16;
                boolean off = sx < m || sx > sw - m || sy < m + 10 || sy > sh - m - 10;
                if (off && !sEdge.on()) continue;
                int px = (int) Math.max(m, Math.min(sw - m, sx));
                int py = (int) Math.max(m + 10, Math.min(sh - m - 10, sy));

                int r = Math.max(3, Math.round(4 * scale));
                int alpha = off ? 0xA0 : 0xFF;
                int col = (alpha << 24) | (wp.color & 0xFFFFFF);
                for (int i = -r; i <= r; i++) {
                    int w = r - Math.abs(i);
                    c.fill(px - w, py + i, px + w + 1, py + i + 1, col);
                }
                float s = 0.8f * scale;
                mat.pushMatrix();
                mat.translate(px, py - r - 3 - 8 * s);
                mat.scale(s, s);
                Ui.text(c, tr, wp.name, -Ui.w(tr, wp.name) / 2, 0, (alpha << 24) | 0xFFFFFF, true);
                mat.popMatrix();
                if (sDist.on()) {
                    String ds = (int) dist + "m";
                    mat.pushMatrix();
                    mat.translate(px, py + r + 3);
                    mat.scale(s, s);
                    Ui.text(c, tr, ds, -Ui.w(tr, ds) / 2, 0, (alpha << 24) | 0xC8CCD6, true);
                    mat.popMatrix();
                }
            }
        }
    }

    // ================= FPS Boost =================
    static final class BoostMod extends Mod {
        private final Setting sPart, sEnt, sBob, sShadow, sBlend, sView, sExp;
        // Orijinaller sadece bu oturumda tutulur; boost açıkken oyunu kapatırsanız
        // options.txt'ye düşük değerler yazılmış olabilir.
        private String oPart;
        private Double oEnt;
        private Boolean oBob, oShadow;
        private Integer oBlend, oView;

        BoostMod(boolean en) {
            super("boost", "FPS Boost", Cat.UTIL, Items.FIREWORK_ROCKET, false, en);
            sExp = Setting.bool("exp", "Patlama efektlerini gizle (kristal, anchor, TNT)", true);
            sPart = Setting.bool("part", "Partikülleri minimuma indir", true);
            sEnt = Setting.choice("ent", "Varlık çizim mesafesi", 2, "100%", "75%", "50%");
            sBob = Setting.bool("bob", "Yürürken sallanmayı kapat", true);
            sShadow = Setting.bool("shadow", "Varlık gölgelerini kapat", true);
            sBlend = Setting.bool("blend", "Biyom geçiş yumuşatmasını kapat", true);
            sView = Setting.choice("view", "Görüş mesafesi sınırı", 0, "Kapalı", "8 chunk", "10 chunk", "12 chunk");
            add(sExp); add(sPart); add(sEnt); add(sBob); add(sShadow); add(sBlend); add(sView);
        }

        private static void setParticles(GameOptions o, String name) {
            var opt = o.getParticles();
            for (var e : opt.getValue().getDeclaringClass().getEnumConstants()) {
                if (e.name().equals(name)) { opt.setValue(e); return; }
            }
        }

        @Override
        public void onEnable(MinecraftClient mc) {
            GameOptions o = mc.options;
            oPart = o.getParticles().getValue().name();
            oEnt = o.getEntityDistanceScaling().getValue();
            oBob = o.getBobView().getValue();
            oShadow = o.getEntityShadows().getValue();
            oBlend = o.getBiomeBlendRadius().getValue();
            oView = o.getViewDistance().getValue();
            apply(mc);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            ModHooks.dropExplosions = sExp.on();
            if (HudMod.tick % 40 == 0) apply(mc);
        }

        private void apply(MinecraftClient mc) {
            GameOptions o = mc.options;
            if (sPart.on()) setParticles(o, "MINIMAL");
            double[] d = {1.0, 0.75, 0.5};
            o.getEntityDistanceScaling().setValue(d[Math.max(0, Math.min(2, sEnt.value))]);
            if (sBob.on()) o.getBobView().setValue(false);
            if (sShadow.on()) o.getEntityShadows().setValue(false);
            if (sBlend.on()) o.getBiomeBlendRadius().setValue(0);
            int[] v = {0, 8, 10, 12};
            int vd = v[Math.max(0, Math.min(3, sView.value))];
            if (vd > 0) o.getViewDistance().setValue(vd);
        }

        @Override
        public void onDisable(MinecraftClient mc) {
            ModHooks.dropExplosions = false;
            GameOptions o = mc.options;
            if (oPart != null) setParticles(o, oPart);
            if (oEnt != null) o.getEntityDistanceScaling().setValue(oEnt);
            if (oBob != null) o.getBobView().setValue(oBob);
            if (oShadow != null) o.getEntityShadows().setValue(oShadow);
            if (oBlend != null) o.getBiomeBlendRadius().setValue(oBlend);
            if (oView != null) o.getViewDistance().setValue(oView);
        }
    }
}
