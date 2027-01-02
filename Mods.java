package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Modül kayıt defteri + global ayarlar + tüm modül tanımları. */
final class Mods {
    private Mods() {}

    static final List<Mod> ALL = new ArrayList<>();
    static final List<Setting> GLOBAL = new ArrayList<>();
    private static final Map<String, Setting> GMAP = new HashMap<>();

    static int combo;
    static long lastHit;
    static ZoomMod zoom;
    static SlowSwingMod swing;

    // ---------- global ayarlar ----------
    private static void g(Setting s) { GLOBAL.add(s); GMAP.put(s.key, s); }
    static Setting g(String key) { return GMAP.get(key); }

    static {
        g(Setting.color("accent", "Vurgu rengi", 6).grp("GÖRÜNÜM"));
        g(Setting.choice("theme", "Menü teması", 9, "Özel (vurgu rengi)", "Gece", "Mor", "Kırmızı", "Yeşil", "Turuncu", "Okyanus", "Pembe", "Gümüş", "Feather", "Aurora", "Gün Batımı", "Lavanta", "Mono", "Siber", "Gece Mavisi", "Obsidian", "Orman", "Buz Camı").grp("GÖRÜNÜM"));
        g(Setting.bool("font", "Özel yazı tipi", true).grp("GÖRÜNÜM"));
        g(Setting.choice("fontsel", "Yazı tipi seçimi", 0, "Poppins", "Carlito (yumuşak)", "Liberation (Arial)", "DejaVu (geniş)", "DejaVu Mono (kod)", "Caladea (serifli)").grp("GÖRÜNÜM"));
        g(Setting.num("menuDim", "Menü arka plan karartma", 0, 100, 5, 70, "%").grp("GÖRÜNÜM"));
        g(Setting.bool("menuAnim", "Menü animasyonları", true).grp("GÖRÜNÜM"));
        g(Setting.bool("splash", "Açılış animasyonu", true).grp("GÖRÜNÜM"));
        g(Setting.bool("clickSound", "Tıklama sesi", true).grp("GÖRÜNÜM"));
        g(Setting.choice("soundpack", "Ses paketi", 0, "Yumuşak", "Klik", "Dijital").grp("GÖRÜNÜM"));
        g(Setting.num("soundVol", "Arayüz ses seviyesi", 0, 100, 10, 40, "%").grp("GÖRÜNÜM"));
        g(Setting.choice("menubg", "Ana ekran teması", 0, MenuBg.NAMES).grp("GÖRÜNÜM"));
        g(Setting.bool("glassui", "Cam arayüz (şeffaf paneller)", true).grp("GÖRÜNÜM"));
        g(Setting.num("glassalpha", "Cam opaklığı", 30, 100, 5, 62, "%").grp("GÖRÜNÜM"));
        g(Setting.bool("glassblur", "Cam bulanıklığı (blur)", true).grp("GÖRÜNÜM"));
        g(Setting.bool("menubgall", "Tema tüm menülerde (Rift dahil)", true).grp("GÖRÜNÜM"));
        g(Setting.choice("hudstyle", "HUD stili", 0, "Yuvarlak", "Köşeli", "Çerçeveli", "Alt çizgi").grp("HUD"));
        g(Setting.num("menubgdim", "Menü teması karartma", 0, 70, 5, 10, "%").grp("GÖRÜNÜM"));
        g(Setting.bool("menupart", "Menü parçacıkları (yaprak, kar, kıvılcım...)", true).grp("GÖRÜNÜM"));
        g(Setting.bool("menubgmove", "Menü teması yavaş hareket", true).grp("GÖRÜNÜM"));
        g(Setting.bool("titleinfo", "Ana ekranda saat ve ipucu", true).grp("GÖRÜNÜM"));
        g(Setting.choice("viewmode", "Mod kartı görünümü", 0, "Kart (grid)", "Liste").grp("GÖRÜNÜM"));
        g(Setting.bool("glass", "Cam efektli HUD (hafif)", false).grp("HUD"));
        g(Setting.num("gscale", "Genel HUD boyutu", 50, 200, 10, 100, "%").grp("HUD"));
        g(Setting.bool("perf", "Performans modu (HUD daha seyrek güncellenir)", false).grp("HUD"));
        g(Setting.bool("perfmode", "Performans Modu (FPS için hepsini hafiflet)", false).grp("PROFİL"));
        g(Setting.bool("safe", "Güvenli Mod (riskli modülleri kapat)", false).grp("PROFİL"));
        g(Setting.bool("snap", "Editörde ızgaraya yapış", true).grp("EDİTÖR"));
        g(Setting.num("grid", "Izgara boyutu", 1, 20, 1, 4, " px").grp("EDİTÖR"));
        g(Setting.bool("guides", "Hizalama çizgileri", true).grp("EDİTÖR"));
    }

    static float gscale() { return g("gscale").value / 100f; }
    static int accent() { return Theme.idx() > 0 ? Theme.accent() : colorOf(g("accent").value, 0xFF5599FF); }

    static int colorOf(int i, int auto) {
        if (i < Setting.COLORS.length) return Setting.COLORS[i];
        if (i == Setting.RAINBOW) {
            float h = (System.currentTimeMillis() % 4000L) / 4000f;
            return 0xFF000000 | net.minecraft.util.math.MathHelper.hsvToRgb(h, 0.7f, 1f);
        }
        return auto;
    }

    // ---------- renk yardımcıları ----------
    /** Yüksek = iyi. */
    static int hi(float v, float good, float mid, float low) {
        return v >= good ? 0xFF55FF55 : v >= mid ? 0xFFFFFF55 : v >= low ? 0xFFFFAA00 : 0xFFFF5555;
    }

    static String f(double v, int d) { return String.format(Locale.ROOT, "%." + d + "f", v); }

    static int count(PlayerEntity p, Item it) {
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(it)) n += st.getCount();
        }
        return n;
    }

    // ---------- olaylar ----------
    static void onAttack(Entity e) {
        long now = System.currentTimeMillis();
        if (now - lastHit > 2000) combo = 0;
        combo++;
        lastHit = now;
        Extra5.hits++;
        Extra6.lastHit = now;
        ExtraMods.onAttack(e);
        Extra9.onAttack(e);
    }

    static void tick(MinecraftClient mc) {
        if (mc.player != null && mc.player.hurtTime > 0) combo = 0;
        Safe.tick();
        Perf.tick();
        ExtraMods.tick(mc);
        Extra3.tick(mc);
    }

    // ---------- kayıt ----------
    static void add(Mod m, boolean auto) {
        m.idx = ALL.size();
        m.finish();
        if (auto && m.sColor != null) {
            m.sColor.withDefault(Setting.AUTO);
        }
        ALL.add(m);
    }

    static TextMod t(String id, String name, Mod.Cat cat, Item icon, boolean en, int iv,
                             TextMod.Updater u, Setting... extra) {
        return new TextMod(id, name, cat, icon, en, iv, u, extra);
    }

    static void init() {
        if (!ALL.isEmpty()) return;

        // ===== HUD =====
        add(t("fps", "FPS", Mod.Cat.HUD, Items.REPEATER, true, 2, (mc, t) -> {
            int fps = mc.getCurrentFps();
            t.autoColor = hi(fps, 90, 50, 30);
            String s = t.fmt("FPS", String.valueOf(fps));
            if (t.s("minmax").on()) s += "  (" + (int) FrameStats.minFps + "-" + (int) FrameStats.maxFps + ")";
            t.set(s);
        }, Setting.bool("minmax", "Min/Maks göster", false)).at(0, 0, 4, 4), true);

        add(t("cps", "CPS", Mod.Cat.HUD, Items.LEVER, true, 2, (mc, t) -> {
            int l = CpsTracker.left(), r = CpsTracker.right();
            int mode = t.s("mode").value;
            String v = mode == 0 ? l + " | " + r : mode == 1 ? String.valueOf(l) : String.valueOf(r);
            t.set(t.fmt("CPS", v));
        }, Setting.choice("mode", "Gösterim", 0, "Sol | Sağ", "Sadece sol", "Sadece sağ")).at(0, 0, 4, 22), false);

        add(new KeysMod(true).at(0, 2, 6, 6), false);
        add(new ArmorMod(true).at(2, 2, 6, 6), false);

        add(t("coords", "Koordinat", Mod.Cat.HUD, Items.COMPASS, true, 2, (mc, t) -> {
            var p = mc.player;
            if (p == null) { t.set(t.fmt("XYZ", "-")); return; }
            String s = f(p.getX(), 1) + " " + f(p.getY(), 1) + " " + f(p.getZ(), 1);
            if (t.s("dir").on()) s += "  " + dir(p.getHorizontalFacing().asString());
            t.set(t.fmt("XYZ", s));
        }, Setting.bool("dir", "Yön göster", true)).at(0, 0, 4, 40), false);

        add(t("day", "Gün Sayacı", Mod.Cat.HUD, Items.CLOCK, false, 10, (mc, t) -> {
            if (mc.world == null) { t.set(t.fmt("Gün", "-")); return; }
            long tt = mc.world.getTimeOfDay();
            String s = String.valueOf(tt / 24000L);
            if (t.s("time").on()) {
                long tod = tt % 24000L;
                s += "  " + String.format(Locale.ROOT, "%02d:%02d", (int) ((tod / 1000 + 6) % 24), (int) ((tod % 1000) * 60 / 1000));
            }
            t.set(t.fmt("Gün", s));
        }, Setting.bool("time", "Oyun saatini göster", true)).at(0, 0, 4, 58), false);

        add(t("ping", "Ping", Mod.Cat.HUD, Items.ENDER_EYE, false, 20, (mc, t) -> {
            int ping = 0;
            if (mc.player != null && mc.getNetworkHandler() != null) {
                var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            t.autoColor = hi(-ping, -60, -120, -200);
            t.set(t.fmt("Ping", ping + " ms"));
        }).at(0, 0, 4, 76), true);

        // ===== PVP =====
        add(t("combo", "Combo", Mod.Cat.PVP, Items.DIAMOND_SWORD, false, 2, (mc, t) -> {
            int cb = System.currentTimeMillis() - lastHit < 2000 ? combo : 0;
            t.autoColor = cb >= 5 ? 0xFF55FF55 : cb >= 3 ? 0xFFFFFF55 : cb >= 1 ? 0xFFFFAA00 : 0xFFFFFFFF;
            t.set(t.fmt("Combo", String.valueOf(cb)));
        }).at(1, 1, 0, 56), true);

        add(t("target", "Hedef Bilgisi", Mod.Cat.PVP, Items.TARGET, false, 2, (mc, t) -> {
            String s = "-";
            if (mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.ENTITY
                    && mc.crosshairTarget instanceof EntityHitResult er && er.getEntity() instanceof LivingEntity le) {
                s = le.getName().getString() + "  " + f(le.getHealth(), 1) + "/" + f(le.getMaxHealth(), 0);
            }
            t.set(t.fmt("Hedef", s));
        }).at(2, 1, 6, -30), false);

        add(new Extra8.ItemsMod(false).at(2, 0, 4, 4), false);


        // ===== UTILITY =====
        add(new SprintMod(false).at(0, 0, 0, 0), false);
        add(new FullbrightMod(false).at(0, 0, 0, 0), false);
        zoom = new ZoomMod(false);
        add(zoom.at(0, 0, 0, 0), false);
        swing = new SlowSwingMod(false);
        add(swing.at(0, 0, 0, 0), false);

        ExtraMods.init();
        Extra2.init();
        Extra3.init();
        Extra4.init();
        Extra5.init();
        Extra6.init();
        Extra7.init();
        Extra8.init();
        Extra9.init();
        Extra10.init();
        Extra11.init();
        Extra12.init();
        Extra13.init();
        Extra14.init();
        Extra15.init();
        Extra16.init();
        Extra18.init();
        describe();
    }

    static Mod byId(String id) {
        for (Mod m : ALL) if (m.id.equals(id)) return m;
        return null;
    }

    private static void d(String id, String text) {
        Mod m = byId(id);
        if (m != null) m.desc = text;
    }

    private static void describe() {
        d("fps", "Anlık FPS değerini gösterir.");
        d("cps", "Saniyedeki sol ve sağ tık sayısı.");
        d("keys", "WASD, fare ve boşluk tuşları, basınca animasyonlu.");
        d("armor", "Zırh parçaları ve dayanıklılık yüzdesi.");
        d("coords", "Koordinatlar ve baktığın yön.");
        d("day", "Dünyada kaçıncı gün olduğunu gösterir.");
        d("ping", "Sunucu gecikmesi.");
        d("combo", "Üst üste vurduğun hit sayısı.");
        d("target", "Baktığın canlının adı ve canı.");
        d("items", "Totem, kristal, pearl gibi eşyaları ikon ve sayı olarak gösterir. Eşya boyutu ayarlanabilir.");
        d("sprint", "W'ye basınca otomatik koşar.");
        d("boost", "FPS düşüren ayarları kısar: parçacık, gölge, görüş mesafesi ve patlama efektleri (anchor / kristal patlayınca FPS düşmesini azaltır).");
        d("fullbright", "Karanlıkta bile her yer aydınlık.");
        d("zoom", "Tuşa basılı tutunca yakınlaştırır. Tuş Kontroller menüsünden değiştirilebilir (varsayılan C).");
        d("slowswing", "Kol sallama animasyonunu yavaşlatır.");
        d("speed", "Hareket hızın (blok/saniye).");
        d("ram", "Kullanılan bellek.");
        d("clock", "Gerçek saat.");
        d("itemdur", "Elindeki eşyanın dayanıklılığını ikon, bar ve yüzdeyle gösterir.");
        d("potions", "Aktif iksir etkileri ve kalan süreler.");
        d("damage", "Son ve toplam verdiğin hasar.");
        d("reach", "Son vuruşunun mesafesi.");
        d("totempop", "Patlayan totem sayısını totem ikonuyla gösterir.");
        d("alerts", "Düşük can, zırh ve totem uyarıları. Her uyarı olay başına bir kez, kısa süre gösterilir.");
        d("crosshair", "Özel nişangah: şekil, renk, boyut.");
        d("waypoints", "Ekranda yön ve mesafe gösteren noktalar. Ekleme tuşu Kontroller menüsünden değiştirilebilir (varsayılan B).");
        d("snaplook", "Tuşa basılı tutunca arkana bakarsın. Tuşu Kontroller menüsünden istediğin gibi değiştirebilirsin.");
        d("stats", "Oturumdaki kill, ölüm ve K/D oranı.");
        d("fpsgraph", "FPS grafiği: kare sürelerini renkli çubuklarla gösterir.");
        d("togglesneak", "Eğilme tuşu aç/kapa olur, basılı tutmak gerekmez.");
        d("lowfire", "Yanarken ekranı kaplayan ateş görüntüsünü gizler.");
        d("hitbox", "Yakındaki oyuncuların hitbox'ını tel kafes olarak çizer. Duvar arkasındakiler gizlenir; oyuncu, düşman mob ve pasif mob için ayrı renk seçilir; göz hizası ve bakış çizgisi eklenebilir.");
        d("minimap", "Üstten bakan hafif harita; oyuncular ve waypointler görünür.");
        d("skinlayers", "Skin katmanlarını (ceket, kol, bacak, şapka, pelerin) ayarlar.");
        d("timechanger", "Sadece sende gündüz/gece saatini sabitler veya hızlı döndürür.");
        d("weather", "Sadece sende havayı açık, yağmurlu veya fırtınalı yapar.");
        d("cooldown", "Pearl, rüzgar yükü, chorus ve kalkan bekleme süreleri.");
        d("stopwatch", "Kronometre veya geri sayım. Tuşlar Kontroller menüsünden değiştirilebilir (varsayılan K ve L).");
        d("notes", "Ekranda tutulan kısa notlar. Hızlı düzenleme tuşu Kontroller menüsünden değiştirilebilir (varsayılan N).");
        d("nearby", "Yakındaki oyuncuların adı, mesafesi ve canı.");
        d("targetarmor", "Baktığın oyuncunun zırhı ve dayanıklılığı.");
        d("compass", "Üstte yön çubuğu; waypointler de görünür.");
        d("hunger", "Açlık ve gizli doygunluk değeri.");
        d("itemcount", "Elindeki eşyadan envanterde kaç tane olduğunu gösterir.");
        d("scoreboard", "Skor tablosunu HUD editöründe sürükleyerek taşır, boyutunu ayarlar veya gizler.");
    }

    private static String dir(String d) {
        return switch (d) {
            case "north" -> "K (-Z)";
            case "south" -> "G (+Z)";
            case "east" -> "D (+X)";
            case "west" -> "B (-X)";
            default -> d;
        };
    }

    // ================= Keystrokes =================
    static final class KeysMod extends Mod {
        private final float[] k = new float[7];
        private final Setting sCps, sStyle, cPress;

        KeysMod(boolean en) {
            super("keys", "Keystrokes", Cat.HUD, Items.STONE_BUTTON, true, en);
            sCps = Setting.bool("cps", "Fare tuşlarında CPS göster", true);
            sStyle = Setting.choice("style", "Stil", 0, "Klasik", "Köşeli", "Çerçeve", "Neon");
            cPress = Setting.color("press", "Basma rengi", 0);
            add(sCps);
            add(sStyle);
            add(cPress);
            cw = 52;
            ch = 64;
        }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            GameOptions o = MinecraftClient.getInstance().options;
            boolean[] d = {o.forwardKey.isPressed(), o.leftKey.isPressed(), o.backKey.isPressed(),
                    o.rightKey.isPressed(), CpsTracker.leftDown, CpsTracker.rightDown, o.jumpKey.isPressed()};
            for (int i = 0; i < 7; i++) k[i] = Anim.to(k[i], d[i] ? 1f : 0f, 22f);
            int l = CpsTracker.left(), r = CpsTracker.right();
            key(c, tr, x + 18, y, 16, 16, "W", 0, color);
            key(c, tr, x, y + 18, 16, 16, "A", 1, color);
            key(c, tr, x + 18, y + 18, 16, 16, "S", 2, color);
            key(c, tr, x + 36, y + 18, 16, 16, "D", 3, color);
            key(c, tr, x, y + 36, 25, 16, sCps.on() && l > 0 ? String.valueOf(l) : "LMB", 4, color);
            key(c, tr, x + 27, y + 36, 25, 16, sCps.on() && r > 0 ? String.valueOf(r) : "RMB", 5, color);
            key(c, tr, x, y + 54, 52, 10, "", 6, color);
        }

        private void key(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, int i, int color) {
            float a = k[i];
            int pc = 0xFF000000 | colorOf(cPress.value, 0xFFFFFFFF);
            int txt;
            switch (sStyle.value) {
                case 1 -> {
                    c.fill(x, y, x + w, y + h, fa(Anim.mix(0x88000000, pc, a)));
                    txt = Anim.mix(color, 0xFF111111, a);
                }
                case 2 -> {
                    int al = Math.round(0xAA * a);
                    if (al > 3) c.fill(x, y, x + w, y + h, fa((al << 24) | (pc & 0xFFFFFF)));
                    Gfx.border(c, x, y, w, h, fa(Anim.mix(0xCCFFFFFF, pc, a)));
                    txt = Anim.mix(color, pc, a);
                }
                case 3 -> {
                    int gl = Math.round(110 * a);
                    if (gl > 3) Gfx.rrect(c, x - 1, y - 1, w + 2, h + 2, fa((gl << 24) | (pc & 0xFFFFFF)), true);
                    Gfx.rrect(c, x, y, w, h, fa(0xDD0A0C10), true);
                    Gfx.border(c, x, y, w, h, fa(Anim.mix(0x66FFFFFF, pc, a)));
                    txt = Anim.mix(color, pc, a);
                }
                default -> {
                    Gfx.rrect(c, x, y, w, h, fa(Anim.mix(0x66000000, (0xCC << 24) | (pc & 0xFFFFFF), a)), true);
                    txt = Anim.mix(color, 0xFF111111, a);
                }
            }
            if (label.isEmpty()) c.fill(x + 16, y + 4, x + w - 16, y + 5, txt);
            else Ui.text(c, tr, label, x + (w - Ui.w(tr, label)) / 2, y + (h - 8) / 2 + 1, txt, false);
        }
    }

    // ================= Armor Status =================
    static final class ArmorMod extends Mod {
        private static final EquipmentSlot[] SL = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        private final ItemStack[] st = new ItemStack[4];
        private final int[] pct = new int[4];
        private final Setting sPct;

        ArmorMod(boolean en) {
            super("armor", "Armor Status", Cat.HUD, Items.DIAMOND_CHESTPLATE, true, en);
            interval = 10;
            sPct = Setting.bool("pct", "Dayanıklılık % göster", true);
            add(sPct);
            Arrays.fill(st, ItemStack.EMPTY);
            Arrays.fill(pct, 100);
            cw = 46;
            ch = 70;
        }

        @Override
        protected void refresh(MinecraftClient mc) {
            var p = mc.player;
            for (int i = 0; i < 4; i++) {
                ItemStack s = p == null ? ItemStack.EMPTY : p.getEquippedStack(SL[i]);
                st[i] = s;
                pct[i] = s.isDamageable() ? (int) Math.round((s.getMaxDamage() - s.getDamage()) * 100.0 / s.getMaxDamage()) : 100;
            }
        }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            boolean auto = sColor.value == Setting.AUTO;
            for (int i = 0; i < 4; i++) {
                int yy = y + i * 18;
                if (st[i].isEmpty()) {
                    Ui.text(c, tr, "-", x + 20, yy + 4, fa(0xFF666B78), false);
                    continue;
                }
                c.drawItem(st[i], x, yy);
                if (sPct.on()) Ui.text(c, tr, pct[i] + "%", x + 20, yy + 4, auto ? fa(hi(pct[i], 60, 30, 15)) : color, shadow);
            }
        }
    }

    // ================= Auto Sprint =================
    static final class SprintMod extends Mod {
        SprintMod(boolean en) {
            super("sprint", "Auto Sprint", Cat.UTIL, Items.LEATHER_BOOTS, false, en);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.currentScreen != null) return;
            if (mc.options.forwardKey.isPressed() && !p.isSneaking() && !p.isUsingItem()) {
                mc.options.sprintKey.setPressed(true);
            }
        }
    }

    // ================= Fullbright =================
    /** Mixin gerektirmez: istemci tarafında sonsuz süreli, ikonsuz gece görüşü efekti verir. */
    static final class FullbrightMod extends Mod {
        FullbrightMod(boolean en) {
            super("fullbright", "Fullbright", Cat.VIS, Items.GLOWSTONE, false, en);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null) return;
            if (p.getStatusEffect(StatusEffects.NIGHT_VISION) == null) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,
                        StatusEffectInstance.INFINITE, 0, false, false, false));
            }
        }

        @Override
        public void onDisable(MinecraftClient mc) {
            var p = mc.player;
            if (p == null) return;
            StatusEffectInstance e = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            // Gerçek bir iksir etkisini silmemek için sadece sonsuz olanı kaldır
            if (e != null && e.isInfinite()) p.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    /** Zoom açıkken FOV'un normale oranı (1 = zoom yok). */
    static float zoomFactor() { return ZoomMod.zf; }

    // ================= Zoom =================
    /** FOV çarpanı GameRendererMixin içinden ModHooks.fovMul() ile okunur. */
    static final class ZoomMod extends Mod {
        private final Setting sZoom, sMode, sSens, sSmooth;
        private boolean want, toggled, wasDown;
        private float t;
        private double origSens = -1;

        ZoomMod(boolean en) {
            super("zoom", "Zoom", Cat.UTIL, Items.SPYGLASS, false, en);
            sZoom = Setting.num("zoom", "Yakınlaştırma", 2, 30, 1, 4, "x");
            sMode = Setting.choice("mode", "Mod", 0, "Basılı tut", "Aç / kapa");
            sSens = Setting.bool("sens", "Yakınken fare hassasiyetini düşür", true);
            sSmooth = Setting.bool("smooth", "Yumuşak geçiş", true);
            add(sZoom);
            add(sMode);
            add(sSens);
            add(sSmooth);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            boolean down = HudMod.zoomKey != null && HudMod.zoomKey.isPressed();
            if (sMode.value == 0) {
                want = down;
            } else {
                if (down && !wasDown) toggled = !toggled;
                want = toggled;
            }
            wasDown = down;
            if (mc.currentScreen != null && sMode.value == 0) want = false;

            var opt = mc.options.getMouseSensitivity();
            if (want && sSens.on()) {
                if (origSens < 0) origSens = opt.getValue();
                opt.setValue(Math.max(0.0, origSens / Math.sqrt(sZoom.value)));
            } else if (origSens >= 0) {
                opt.setValue(origSens);
                origSens = -1;
            }
        }

        @Override
        public void onDisable(MinecraftClient mc) {
            want = false;
            toggled = false;
            restore(mc);
        }

        private static java.lang.reflect.Field vf;
        private int origFov = -1;
        private boolean applied;
        static volatile float zf = 1f;

        /** FOV seçeneğinin değerini doğrulamayı atlayarak yazar (alan, türüne göre bulunur: sürümden bağımsız). */
        static void setFov(Object opt, int v) {
            try {
                if (vf == null) {
                    for (var f : opt.getClass().getDeclaredFields()) {
                        if (f.getType() == Object.class && !java.lang.reflect.Modifier.isFinal(f.getModifiers())
                                && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                            f.setAccessible(true);
                            vf = f;
                            break;
                        }
                    }
                }
                if (vf != null) vf.set(opt, Integer.valueOf(v));
            } catch (Exception ignored) {}
        }

        /** Her karede çağrılır: yumuşak zoom için FOV'u günceller. */
        void frame(MinecraftClient mc) {
            var opt = mc.options.getFov();
            float target = want ? 1f : 0f;
            t = sSmooth.on() ? Anim.to(t, target, 14f) : target;
            if (!applied) {
                if (t <= 0.001f) return;
                origFov = opt.getValue();
                applied = true;
            }
            setFov(opt, Math.max(2, Math.round(origFov * (1f + (1f / sZoom.value - 1f) * t))));
            zf = Math.max(0.02f, opt.getValue() / (float) origFov);
            if (t <= 0.001f && !want) {
                setFov(opt, origFov);
                applied = false;
                zf = 1f;
            }
        }

        /** FOV ve hassasiyeti eski haline getirir (kapatırken ve oyundan çıkarken). */
        void restore(MinecraftClient mc) {
            if (applied) {
                setFov(mc.options.getFov(), origFov);
                applied = false;
            }
            t = 0;
            zf = 1f;
            if (origSens >= 0) {
                mc.options.getMouseSensitivity().setValue(origSens);
                origSens = -1;
            }
        }
    }

    // ================= SlowSwing =================
    /** Kol sallama süresi LivingEntityMixin içinden ModHooks.swingDuration() ile uzatılır. */
    static final class SlowSwingMod extends Mod {
        private final Setting sMult;

        SlowSwingMod(boolean en) {
            super("slowswing", "SlowSwing", Cat.PVP, Items.WOODEN_SWORD, false, en);
            sMult = Setting.num("mult", "Yavaşlık", 100, 500, 25, 200, "%");
            add(sMult);
        }

        float mult() { return sMult.value / 100f; }
    }
}
