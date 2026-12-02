package com.example.hudmod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Akıllı PvP modülleri (Savaş Analizi, Saldırı Zamanlama, Rakip Kartı, Tehlike Uyarıcı) ve Madencilik Yardımcısı. Hepsi sadece bilgi gösterir. */
final class Extra11 {
    private Extra11() {}

    static CombatMod combat;
    static TimingMod timing;
    static TargetMod target;
    static DangerMod danger;
    static MineMod mine;

    static void init() {
        combat = new CombatMod(false);
        combat.desc = "Dövüş sırasında vuruş, isabet, combo ve aldığın hasarı sayar; dövüş bitince özet kartı gösterir.";
        combat.isNew = true;
        Mods.add(combat.at(2, 1, 4, 30), false);

        timing = new TimingMod(false);
        timing.desc = "Crosshair etrafında saldırı dolumunu halka olarak gösterir. Vurmayı sen yaparsın, otomatik vurmaz.";
        timing.isNew = true;
        Mods.add(timing.at(0, 0, 0, 0), false);

        target = new TargetMod(false);
        target.desc = "Baktığın oyuncunun canını, elindeki eşyayı ve zırhını (dayanıklılığıyla) şık bir kartta gösterir.";
        target.isNew = true;
        Mods.add(target.at(1, 0, 0, 60), false);

        danger = new DangerMod(false);
        danger.desc = "Düşük can, yakındaki end crystal, yanan TNT ve yüksekten düşme için küçük uyarılar gösterir.";
        danger.isNew = true;
        Mods.add(danger.at(0, 0, 0, 0), false);

        mine = new MineMod(false);
        mine.desc = "Topladığın cevherleri sayar ve bulunduğun boyuta göre en iyi derinliği (Y) ipucu olarak gösterir.";
        mine.isNew = true;
        Mods.add(mine.at(0, 1, 4, 0), false);

        ClientPlayConnectionEvents.JOIN.register((h, s, c) -> mine.resetCounts());
    }

    static void onAttack(Entity e) {
        if (combat != null && combat.active) combat.attacked(e);
    }

    static void overlay(DrawContext c, MinecraftClient mc, int sw, int sh) {
        if (combat != null && combat.active) combat.summary(c, mc, sw, sh);
        if (timing != null && timing.active) timing.render(c, mc, sw, sh);
        if (danger != null && danger.active) danger.render(c, mc, sw, sh);
    }

    private static int acc() { return 0xFF000000 | (Mods.accent() & 0xFFFFFF); }

    private static float ease(float t) { t = Math.max(0f, Math.min(1f, t)); return 1f - (1f - t) * (1f - t) * (1f - t); }

    // ================= Savaş Analizi =================
    static final class CombatMod extends Mod {
        private final Setting sSum, sDur;
        int swings, hits, kills, taken, combo, maxCombo;
        float dmg;
        long start, lastAct, lastHit;
        boolean inFight, prevAtk;
        float prevHp = -1f;
        LivingEntity tgt;
        long tgtAt;
        // özet
        long sumAt;
        int zSw, zHit, zKill, zTak, zMax;
        float zDmg;
        long zDur;

        CombatMod(boolean en) {
            super("combat", "Savaş Analizi", Cat.PVP, Items.IRON_SWORD, true, en);
            interval = 4;
            sSum = Setting.bool("sum", "Dövüş sonu özet kartı", true);
            sDur = Setting.num("dur", "Özet kartı süresi", 4, 20, 1, 9, " sn");
            add(sSum);
            add(sDur);
            cw = 92;
            ch = 34;
        }

        void attacked(Entity e) {
            if (!(e instanceof LivingEntity le)) return;
            long now = System.currentTimeMillis();
            if (!inFight) begin(now);
            hits++;
            if (swings < hits) swings = hits;
            combo = (now - lastHit > 3000) ? 1 : combo + 1;
            maxCombo = Math.max(maxCombo, combo);
            lastHit = lastAct = now;
            tgt = le;
            tgtAt = now;
        }

        private void begin(long now) {
            inFight = true;
            start = now;
            swings = hits = kills = taken = combo = maxCombo = 0;
            dmg = 0f;
        }

        private boolean enemyNear(MinecraftClient mc) {
            var p = mc.player;
            for (Entity e : mc.world.getEntities()) {
                if (e == p || !(e instanceof LivingEntity)) continue;
                if (e.squaredDistanceTo(p) < 64) return true;
            }
            return false;
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            long now = System.currentTimeMillis();
            boolean atk = mc.options.attackKey.isPressed() && mc.currentScreen == null;
            if (atk && !prevAtk && inFight) swings++;
            prevAtk = atk;
            float hp = p.getHealth();
            if (prevHp >= 0 && hp < prevHp - 0.01f && (inFight || enemyNear(mc))) {
                if (!inFight) begin(now);
                taken++;
                dmg += prevHp - hp;
                combo = 0;
                lastAct = now;
            }
            prevHp = hp;
            if (inFight && combo > 0 && now - lastHit > 3000) combo = 0;
            if (tgt != null) {
                if (now - tgtAt > 3000) tgt = null;
                else if (tgt.isRemoved() || !tgt.isAlive() || tgt.getHealth() <= 0f) {
                    if (inFight) { kills++; lastAct = now; }
                    tgt = null;
                }
            }
            if (inFight && (now - lastAct > 8000 || p.isDead())) finish(now);
        }

        private void finish(long now) {
            inFight = false;
            if (hits + taken == 0) return;
            zSw = Math.max(swings, hits);
            zHit = hits;
            zKill = kills;
            zTak = taken;
            zMax = maxCombo;
            zDmg = dmg;
            zDur = lastAct - start;
            sumAt = now;
        }

        private float acc() { int s = Math.max(swings, hits); return s == 0 ? 0f : Math.min(1f, hits / (float) s); }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            int dim = 0xFF8A92A3;
            if (!inFight) {
                Ui.text(c, tr, "Savaş yok", x, y, fa(dim), false);
                Ui.text(c, tr, "Vurunca otomatik başlar", x, y + 11, fa(0xFF5E6575), false);
                return;
            }
            int pct = Math.round(acc() * 100);
            Ui.bold(c, tr, "Vuruş " + hits, x, y, fa(color));
            String ps = pct + "%";
            Ui.text(c, tr, ps, x + cw - Ui.w(tr, ps), y, fa(Mods.hi(acc(), 0.7f, 0.45f, 0.25f)), false);
            Ui.text(c, tr, "Combo", x, y + 11, fa(dim), false);
            String cs = combo + " / " + maxCombo;
            Ui.text(c, tr, cs, x + cw - Ui.w(tr, cs), y + 11, fa(combo >= 3 ? acc2() : color), false);
            Ui.text(c, tr, "Hasar", x, y + 22, fa(dim), false);
            String ds = "-" + String.format("%.1f", dmg / 2f) + " ♥";
            Ui.text(c, tr, ds, x + cw - Ui.w(tr, ds), y + 22, fa(dmg > 0 ? 0xFFFF6B6B : color), false);
        }

        private int acc2() { return Extra11.acc(); }

        void summary(DrawContext c, MinecraftClient mc, int sw, int sh) {
            if (!sSum.on() || sumAt == 0) return;
            long age = System.currentTimeMillis() - sumAt;
            long life = sDur.value * 1000L;
            if (age > life) return;
            float in = ease(age / 350f), out = ease((life - age) / 350f);
            float a = Math.min(in, out);
            TextRenderer tr = mc.textRenderer;
            int w = 124, h = 98;
            int x = Math.round(sw - w - 8 + (1f - a) * 30), y = sh / 2 - h / 2;
            int al = Math.round(a * 255);
            int accent = Extra11.acc();
            Gfx.rrect(c, x, y, w, h, (Math.round(al * 0.92f) << 24) | 0x0B0D13, true);
            Gfx.border(c, x, y, w, h, (Math.round(al * 0.18f) << 24) | 0xFFFFFF);
            Gfx.rrect(c, x + 6, y, w - 12, 2, wa(accent, al), false);
            Ui.bold(c, tr, "Savaş Özeti", x + 8, y + 8, wa(0xFFFFFFFF, al));
            String dur = (zDur / 1000) + " sn";
            Ui.text(c, tr, dur, x + w - 8 - Ui.w(tr, dur), y + 8, wa(0xFF8A92A3, al), false);
            c.fill(x + 8, y + 20, x + w - 8, y + 21, (Math.round(al * 0.12f) << 24) | 0xFFFFFF);
            int zs = Math.max(zSw, zHit);
            float ac = zs == 0 ? 0f : Math.min(1f, zHit / (float) zs);
            row(c, tr, x, y + 25, w, al, "Vuruş", zHit + " / " + zs, 0xFFFFFFFF);
            row(c, tr, x, y + 36, w, al, "İsabet", Math.round(ac * 100) + "%", Mods.hi(ac, 0.7f, 0.45f, 0.25f));
            row(c, tr, x, y + 47, w, al, "En iyi combo", String.valueOf(zMax), accent);
            row(c, tr, x, y + 58, w, al, "Alınan vuruş", String.valueOf(zTak), 0xFFFFFFFF);
            row(c, tr, x, y + 69, w, al, "Alınan hasar", String.format("%.1f ♥", zDmg / 2f), zDmg > 0 ? 0xFFFF6B6B : 0xFFFFFFFF);
            row(c, tr, x, y + 80, w, al, "Kill", String.valueOf(zKill), zKill > 0 ? 0xFF55E08A : 0xFFFFFFFF);
        }

        private void row(DrawContext c, TextRenderer tr, int x, int y, int w, int al, String l, String v, int col) {
            Ui.text(c, tr, l, x + 8, y, wa(0xFF8A92A3, al), false);
            Ui.text(c, tr, v, x + w - 8 - Ui.w(tr, v), y, wa(col, al), false);
        }
    }

    static int wa(int rgb, int a) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }

    // ================= Saldırı Zamanlama =================
    static final class TimingMod extends Mod {
        private final Setting sRad, sCol, sCrit, sOnly;
        private boolean wasReady;
        private long readyAt;

        TimingMod(boolean en) {
            super("timing", "Saldırı Zamanlama", Cat.PVP, Items.CLOCK, false, en);
            sRad = Setting.num("rad", "Halka yarıçapı", 8, 30, 1, 13, " px");
            sCol = Setting.color("col", "Halka rengi", 5);
            sCrit = Setting.bool("crit", "Kritik vuruş ipucu", true);
            sOnly = Setting.bool("only", "Sadece silah/alet elindeyken", true);
            add(sRad);
            add(sCol);
            add(sCrit);
            add(sOnly);
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            var p = mc.player;
            if (p == null || mc.currentScreen != null) return;
            if (sOnly.on()) {
                ItemStack hs = p.getMainHandStack();
                if (hs.isEmpty() || !(hs.isDamageable() || hs.isOf(Items.MACE) || hs.isOf(Items.TRIDENT))) return;
            }
            float pr = Math.max(0f, Math.min(1f, p.getAttackCooldownProgress(0f)));
            long now = System.currentTimeMillis();
            boolean ready = pr >= 0.999f;
            if (ready && !wasReady) readyAt = now;
            wasReady = ready;
            int cx = sw / 2, cy = sh / 2, r = sRad.value;
            int base = Mods.colorOf(sCol.value, 0xFF55E0FF) | 0xFF000000;
            float pulse = ready ? Math.max(0f, 1f - (now - readyAt) / 220f) : 0f;
            r += Math.round(pulse * 2f);
            int n = 44;
            int on = Math.round(n * pr);
            for (int i = 0; i < n; i++) {
                double an = -Math.PI / 2 + i * Math.PI * 2 / n;
                int x = cx + (int) Math.round(Math.cos(an) * r), y = cy + (int) Math.round(Math.sin(an) * r);
                int col;
                if (i < on) col = ready ? Anim.mix(base, 0xFFFFFFFF, pulse * 0.8f) : wa(base, 230);
                else col = 0x40FFFFFF;
                c.fill(x, y, x + 2, y + 2, col);
            }
            if (sCrit.on() && pr >= 0.9f && crit(p)) {
                String t = "KRİT";
                Ui.center(c, mc.textRenderer, t, cx, cy + r + 6, 0xFFFFD24A, true);
            }
        }

        private boolean crit(PlayerEntity p) {
            return !p.isOnGround() && p.getVelocity().y < 0 && !p.isClimbing() && !p.isTouchingWater()
                    && !p.hasVehicle() && !p.isSprinting();
        }
    }

    // ================= Rakip Kartı =================
    static final class TargetMod extends Mod {
        private LivingEntity tgt;
        private long seen;
        private boolean demo;
        private String name = "";
        private float hp, max, abs;
        private int ping = -1;
        private final ItemStack[] gear = new ItemStack[6];
        private final Setting sGear, sPing;

        TargetMod(boolean en) {
            super("targetcard", "Rakip Kartı", Cat.PVP, Items.PLAYER_HEAD, true, en);
            interval = 2;
            sGear = Setting.bool("gear", "Eşya ve zırh göster", true);
            sPing = Setting.bool("ping", "Ping göster", true);
            add(sGear);
            add(sPing);
            for (int i = 0; i < 6; i++) gear[i] = ItemStack.EMPTY;
            cw = 112;
            ch = 38;
        }

        @Override
        protected void refresh(MinecraftClient mc) {
            long now = System.currentTimeMillis();
            if (mc.player != null && mc.crosshairTarget instanceof EntityHitResult er && er.getEntity() instanceof LivingEntity le && le != mc.player) {
                tgt = le;
                seen = now;
            }
            if (tgt != null && (now - seen > 3000 || tgt.isRemoved() || !tgt.isAlive())) tgt = null;
            if (tgt == null) return;
            name = tgt.getName().getString();
            hp = tgt.getHealth();
            max = Math.max(1f, tgt.getMaxHealth());
            abs = tgt.getAbsorptionAmount();
            ping = -1;
            if (sPing.on() && tgt instanceof PlayerEntity pe && mc.getNetworkHandler() != null) {
                var pl = mc.getNetworkHandler().getPlayerListEntry(pe.getUuid());
                if (pl != null) ping = pl.getLatency();
            }
            EquipmentSlot[] sl = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < 6; i++) gear[i] = tgt.getEquippedStack(sl[i]);
            ch = sGear.on() ? 40 : 26;
        }

        @Override
        public void render(DrawContext c, TextRenderer tr, int x, int y, boolean editor) {
            demo = editor && tgt == null;
            if (tgt == null && !demo) return;
            super.render(c, tr, x, y, editor);
        }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            String nm = demo ? "Oyuncu" : name;
            float h = demo ? 14f : hp, m = demo ? 20f : max;
            int pg = demo ? 42 : ping;
            String hs = String.format("%.1f", h / 2f) + " ♥";
            Ui.bold(c, tr, Ui.fit(tr, nm, cw - Ui.w(tr, hs) - 8 - (pg >= 0 ? 36 : 0)), x, y, fa(color));
            Ui.text(c, tr, hs, x + cw - Ui.w(tr, hs), y, fa(Mods.hi(Math.max(0f, Math.min(1f, h / m)), 0.6f, 0.35f, 0.15f)), false);
            float f = Math.max(0f, Math.min(1f, h / m));
            int by = y + 12, bw = cw;
            Gfx.rrect(c, x, by, bw, 7, fa(0xFF1B1F29), true);
            int fw = Math.max(0, Math.round((bw - 2) * f));
            if (fw > 0) Gfx.rrect(c, x + 1, by + 1, fw, 5, fa(Mods.hi(f, 0.6f, 0.35f, 0.15f)), true);
            if (!demo && abs > 0f) {
                int aw = Math.min(bw - 2, Math.round((bw - 2) * Math.min(1f, abs / m)));
                c.fill(x + 1, by + 1, x + 1 + aw, by + 2, fa(0xFFFFD24A));
            }
            if (pg >= 0) {
                String ps = pg + "ms";
                Ui.text(c, tr, ps, x + cw - Ui.w(tr, ps) - Ui.w(tr, hs) - 6, y, fa(pg < 80 ? 0xFF55E08A : pg < 150 ? 0xFFFFD24A : 0xFFFF6B6B), false);
            }
            if (!sGear.on()) return;
            int gy = y + 22, gx = x;
            for (int i = 0; i < 6; i++) {
                ItemStack st = demo ? ItemStack.EMPTY : gear[i];
                int ix = gx + i * 18 + (i >= 2 ? 6 : 0);
                Gfx.rrect(c, ix, gy, 16, 16, fa(0xFF161A22), true);
                if (st.isEmpty()) continue;
                Extra8.icon(c, st, ix, gy, 16);
                if (st.isDamageable() && st.getDamage() > 0) {
                    float d = 1f - st.getDamage() / (float) st.getMaxDamage();
                    c.fill(ix + 1, gy + 14, ix + 15, gy + 15, 0xFF000000);
                    c.fill(ix + 1, gy + 14, ix + 1 + Math.round(14 * d), gy + 15, Mods.hi(d, 0.6f, 0.35f, 0.15f));
                }
            }
        }
    }

    // ================= Tehlike Uyarıcı =================
    static final class DangerMod extends Mod {
        private final Setting sHp, sCr, sTnt, sFall;
        private float fallTop;
        private double crystal = 99;
        private boolean tnt;
        private int tick;

        DangerMod(boolean en) {
            super("danger", "Tehlike Uyarıcı", Cat.PVP, Items.TNT, false, en);
            sHp = Setting.num("hp", "Düşük can uyarısı", 1, 10, 1, 3, " ♥");
            sCr = Setting.num("cr", "End crystal uyarı mesafesi", 3, 10, 1, 6, " b");
            sTnt = Setting.bool("tnt", "Yanan TNT uyarısı", true);
            sFall = Setting.bool("fall", "Yüksekten düşme uyarısı", true);
            add(sHp);
            add(sCr);
            add(sTnt);
            add(sFall);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            if (p.isOnGround() || p.isTouchingWater() || p.isClimbing()) fallTop = (float) p.getY();
            else fallTop = Math.max(fallTop, (float) p.getY());
            if (tick++ % 4 != 0) return;
            double best = 99;
            boolean t = false;
            for (Entity e : mc.world.getEntities()) {
                EntityType<?> ty = e.getType();
                if (ty == EntityType.END_CRYSTAL) best = Math.min(best, Math.sqrt(e.squaredDistanceTo(p)));
                else if ((ty == EntityType.TNT || ty == EntityType.TNT_MINECART) && e.squaredDistanceTo(p) < 100) t = true;
            }
            crystal = best;
            tnt = t;
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            var p = mc.player;
            if (p == null || mc.currentScreen != null) return;
            List<String> msg = new ArrayList<>();
            List<Integer> col = new ArrayList<>();
            if (p.getHealth() > 0 && p.getHealth() <= sHp.value * 2f) { msg.add("Düşük can"); col.add(0xFFFF4D5E); }
            if (crystal <= sCr.value) { msg.add("End crystal yakın  " + Math.round(crystal) + "m"); col.add(0xFFFF8A3D); }
            if (sTnt.on() && tnt) { msg.add("Yanan TNT"); col.add(0xFFFFD24A); }
            boolean elytra = p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
            float fall = fallTop - (float) p.getY();
            if (sFall.on() && !elytra && !p.isOnGround() && fall >= 6f && p.getVelocity().y < -0.5) {
                msg.add("Yüksekten düşüyorsun  " + Math.round(fall) + "b");
                col.add(0xFF6BB5FF);
            }
            if (msg.isEmpty()) return;
            TextRenderer tr = mc.textRenderer;
            float pulse = 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 140.0);
            int y = 34;
            for (int i = 0; i < msg.size(); i++) {
                String s = msg.get(i);
                int cc = col.get(i);
                int w = Ui.w(tr, s) + 24, x = sw / 2 - w / 2;
                Gfx.rrect(c, x, y, w, 15, wa(0x0B0D13, 215), true);
                Gfx.border(c, x, y, w, 15, wa(cc, Math.round(110 * pulse)));
                Gfx.rrect(c, x + 3, y + 3, 9, 9, wa(cc, Math.round(255 * pulse)), true);
                Ui.center(c, tr, "!", x + 7, y + 4, 0xFF0B0D13, false);
                Ui.text(c, tr, s, x + 17, y + 4, 0xFFE9EBF0, false);
                y += 18;
            }
        }
    }

    // ================= Madencilik Yardımcısı =================
    static final class MineMod extends Mod {
        private static final Item[] ORES = {Items.DIAMOND, Items.ANCIENT_DEBRIS, Items.EMERALD, Items.RAW_GOLD, Items.RAW_IRON,
                Items.RAW_COPPER, Items.COAL, Items.LAPIS_LAZULI, Items.REDSTONE, Items.QUARTZ};
        private final Map<Item, Integer> total = new LinkedHashMap<>();
        private final Map<Item, Integer> last = new LinkedHashMap<>();
        private final Setting sTip, sMax;
        private String tip = "";
        private final List<Item> show = new ArrayList<>();
        private final List<Integer> nums = new ArrayList<>();
        private int tipColor = 0xFF8A92A3;

        MineMod(boolean en) {
            super("minehelper", "Madencilik Yardımcısı", Cat.UTIL, Items.DIAMOND_PICKAXE, true, en);
            interval = 5;
            sTip = Setting.bool("tip", "Derinlik ipucu", true);
            sMax = Setting.num("max", "En fazla satır", 2, 10, 1, 5, "");
            add(sTip);
            add(sMax);
            cw = 80;
            ch = 22;
        }

        void resetCounts() { total.clear(); last.clear(); }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.currentScreen != null) { last.clear(); return; }
            for (Item it : ORES) {
                int n = 0;
                for (int i = 0; i < p.getInventory().size(); i++) {
                    ItemStack s = p.getInventory().getStack(i);
                    if (s.isOf(it)) n += s.getCount();
                }
                Integer prev = last.get(it);
                if (prev != null && n > prev) total.merge(it, n - prev, Integer::sum);
                last.put(it, n);
            }
        }

        @Override
        protected void refresh(MinecraftClient mc) {
            show.clear();
            nums.clear();
            for (Item it : ORES) {
                int v = total.getOrDefault(it, 0);
                if (v > 0 && show.size() < sMax.value) { show.add(it); nums.add(v); }
            }
            tip = "";
            var p = mc.player;
            if (p != null && mc.world != null && sTip.on()) {
                int y = p.getBlockY();
                var dim = mc.world.getRegistryKey();
                int best; String ore;
                if (dim == World.NETHER) { best = 15; ore = "Antik kalıntı"; }
                else if (dim == World.OVERWORLD) { best = -59; ore = "Elmas"; }
                else { best = Integer.MIN_VALUE; ore = ""; }
                if (best != Integer.MIN_VALUE) {
                    int d = y - best;
                    String dir = Math.abs(d) <= 3 ? "tam yerinde" : d > 0 ? d + " b aşağı in" : (-d) + " b yukarı çık";
                    tip = ore + " Y" + best + ": " + dir;
                    tipColor = Math.abs(d) <= 3 ? 0xFF55E08A : 0xFF8A92A3;
                }
            }
            TextRenderer tr = mc.textRenderer;
            int w = 70;
            for (int i = 0; i < show.size(); i++) w = Math.max(w, 20 + Ui.w(tr, String.valueOf(nums.get(i))) + 8);
            if (!tip.isEmpty()) w = Math.max(w, Ui.w(tr, tip));
            cw = w;
            int rows = Math.max(1, show.size());
            ch = rows * 14 + (tip.isEmpty() ? 0 : 12);
        }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            if (show.isEmpty()) {
                Ui.text(c, tr, "Cevher topla, burada say", x, y + 2, fa(0xFF8A92A3), false);
            }
            for (int i = 0; i < show.size(); i++) {
                int ry = y + i * 14;
                Extra8.icon(c, new ItemStack(show.get(i)), x, ry, 12);
                Ui.bold(c, tr, "x" + nums.get(i), x + 16, ry + 2, fa(color));
            }
            if (!tip.isEmpty()) Ui.text(c, tr, tip, x, y + Math.max(1, show.size()) * 14 + 1, fa(tipColor), false);
        }
    }
}
