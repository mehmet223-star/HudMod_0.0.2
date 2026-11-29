package com.example.hudmod;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Düşük Ateş, Hitbox, Minimap ve Skin Katmanları modülleri. */
final class Extra2 {
    private Extra2() {}

    static FireMod fire;
    static HitboxMod hitbox;

    static void init() {
        fire = new FireMod(false);
        Mods.add(fire.at(0, 0, 0, 0), false);
        hitbox = new HitboxMod(false);
        Mods.add(hitbox.at(0, 0, 0, 0), false);
        Mods.add(new MinimapMod(false).at(0, 2, 6, 84), false);
    }

    // ================= Düşük Ateş =================
    /** Etkisi EntityMixin içinde: yanarken ekranı kaplayan ateş görüntüsü gizlenir. */
    static final class FireMod extends Mod {
        FireMod(boolean en) {
            super("lowfire", "Düşük Ateş", Cat.PVP, Items.FLINT_AND_STEEL, false, en);
        }
    }

    // ================= Hitbox =================
    /** Yakındaki canlıların hitbox'ını ekrana tel kafes olarak çizer (sadece birinci şahıs görünümde). */
    static final class HitboxMod extends Mod {
        private final Setting sPl, sDist, sMax, sCol, sColH, sColP, sTh, sWall, sEye, sLook;
        private final java.util.HashMap<Integer, Boolean> vis = new java.util.HashMap<>();
        private long visT;

        HitboxMod(boolean en) {
            super("hitbox", "Hitbox", Cat.PVP, Items.IRON_HELMET, false, en);
            sPl = Setting.bool("pl", "Sadece oyuncular", true);
            sDist = Setting.num("dist", "Mesafe", 8, 128, 8, 64, " b");
            sMax = Setting.num("max", "En fazla kutu", 1, 12, 1, 6, "");
            sCol = Setting.color("col", "Oyuncu rengi", 1);
            sColH = Setting.color("colh", "Düşman mob rengi", 2);
            sColP = Setting.color("colp", "Pasif mob rengi", 4);
            sTh = Setting.num("th", "Çizgi kalınlığı", 1, 3, 1, 1, " px");
            sWall = Setting.bool("wall", "Duvar arkasındakileri de göster", false);
            sEye = Setting.bool("eye", "Göz hizası çizgisi", false);
            sLook = Setting.bool("look", "Bakış yönü çizgisi", false);
            add(sPl);
            add(sDist);
            add(sMax);
            add(sCol);
            add(sColH);
            add(sColP);
            add(sTh);
            add(sWall);
            add(sEye);
            add(sLook);
        }

        /** Gözden varlığın üç noktasına (ayak, gövde, göz) engelsiz bir ışın varsa görünür sayılır. */
        private boolean visible(MinecraftClient mc, Entity e, Vec3d eye, Vec3d pos) {
            double h = e.getHeight();
            double[] ys = {h * 0.9, h * 0.5, h * 0.1};
            for (double y : ys) {
                Vec3d t = new Vec3d(pos.x, pos.y + y, pos.z);
                var r = mc.world.raycast(new net.minecraft.world.RaycastContext(eye, t,
                        net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                        net.minecraft.world.RaycastContext.FluidHandling.NONE, mc.player));
                if (r.getType() == net.minecraft.util.hit.HitResult.Type.MISS) return true;
            }
            return false;
        }

        void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            if (!mc.options.getPerspective().isFirstPerson()) return;

            float pt = Wire.partial();
            Wire w = Wire.of(mc, sw, sh, pt);
            Vec3d eye = new Vec3d(w.eyeX(), w.eyeY(), w.eyeZ());

            double md = (double) sDist.value * sDist.value;
            List<Entity> list = new ArrayList<>();
            for (Entity e : mc.world.getEntities()) {
                if (e == p || !(e instanceof LivingEntity) || e.isSpectator()) continue;
                if (sPl.on() && !(e instanceof PlayerEntity)) continue;
                if (e.squaredDistanceTo(p) > md) continue;
                list.add(e);
            }
            list.sort(Comparator.comparingDouble(en -> en.squaredDistanceTo(p)));
            int colPl = 0xFF000000 | Mods.colorOf(sCol.value, 0xFFFF5555);
            int colHo = 0xFF000000 | Mods.colorOf(sColH.value, 0xFFFFAA00);
            int colPa = 0xFF000000 | Mods.colorOf(sColP.value, 0xFF55FF55);

            long now = System.currentTimeMillis();
            boolean refresh = now - visT > 100 || now < visT;
            if (refresh) { vis.clear(); visT = now; }

            int n = 0;
            for (Entity e : list) {
                if (n >= sMax.value) break;
                Vec3d ep = e.getLerpedPos(pt);
                if (!sWall.on()) {
                    Boolean v = vis.get(e.getId());
                    if (v == null) { v = visible(mc, e, eye, ep); vis.put(e.getId(), v); }
                    if (!v) continue;
                }
                n++;
                int col = e instanceof PlayerEntity ? colPl : e instanceof net.minecraft.entity.mob.HostileEntity ? colHo : colPa;
                var b = e.getBoundingBox();
                double ox = ep.x - e.getX(), oy = ep.y - e.getY(), oz = ep.z - e.getZ();
                w.box(c, b, ox, oy, oz, col, sTh.value, false);
                if (sEye.on() || sLook.on()) {
                    double ey = ep.y + e.getEyeHeight(e.getPose());
                    if (sEye.on()) {
                        w.box(c, new net.minecraft.util.math.Box(b.minX + ox, ey - 0.005, b.minZ + oz, b.maxX + ox, ey + 0.005, b.maxZ + oz),
                                0, 0, 0, col, sTh.value, false);
                    }
                    if (sLook.on()) {
                        Vec3d lv = e.getRotationVec(pt);
                        w.seg(c, ep.x, ey, ep.z, ep.x + lv.x * 2.0, ey + lv.y * 2.0, ep.z + lv.z * 2.0, 0xFF5599FF, sTh.value);
                    }
                }
            }
        }
    }

    // ================= Minimap =================
    /** Kuzey yukarı bakan, yüzey renklerinden çizilen hafif harita. Yarım saniyede bir yenilenir. */
    static final class MinimapMod extends Mod {
        private final Setting sR, sCell, sPl, sWp, sN, sCirc, sBio, sWpN, sXyz, sRef;
        private int[] grid = new int[0];
        private int n, bx, bz;
        private String bioName = "", xyzStr = "";

        MinimapMod(boolean en) {
            super("minimap", "Minimap", Cat.HUD, Items.FILLED_MAP, true, en);
            interval = 10;
            sR = Setting.num("r", "Menzil", 8, 32, 4, 16, " b");
            sCell = Setting.num("cell", "Piksel boyutu", 2, 4, 1, 3, " px");
            sPl = Setting.bool("pl", "Oyuncuları göster", true);
            sWp = Setting.bool("wp", "Waypointleri göster", true);
            sN = Setting.bool("north", "Kuzey (N) işareti", true);
            sCirc = Setting.bool("circ", "Yuvarlak harita", false);
            sBio = Setting.bool("bio", "Biyom adını göster", true);
            sWpN = Setting.bool("wpn", "Waypoint adı ve mesafesi", true);
            sXyz = Setting.bool("xyz", "Koordinatı göster", false);
            sRef = Setting.num("ref", "Yenileme aralığı (büyük = daha az yük)", 4, 40, 2, 10, " tik");
            add(sR); add(sCell); add(sPl); add(sWp); add(sWpN); add(sN); add(sCirc); add(sBio); add(sXyz); add(sRef);
            cw = 96;
            ch = 96;
        }

        @Override
        protected void refresh(MinecraftClient mc) {
            var w = mc.world;
            var p = mc.player;
            if (w == null || p == null) { n = 0; cw = ch = 40; return; }
            int r = sR.value, cell = sCell.value;
            n = r * 2;
            interval = sRef.value;
            int extra = (sBio.on() ? 10 : 0) + (sXyz.on() ? 10 : 0);
            cw = n * cell;
            ch = n * cell + extra;
            if (sBio.on()) {
                String raw = w.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("");
                StringBuilder sb = new StringBuilder();
                for (String part : raw.split("_")) if (!part.isEmpty()) sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(' ');
                bioName = sb.toString().trim();
            }
            xyzStr = p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
            bx = p.getBlockX();
            bz = p.getBlockZ();
            if (grid.length != n * n) grid = new int[n * n];
            BlockPos.Mutable pos = new BlockPos.Mutable();
            boolean ceil = w.getDimension().hasCeiling();
            int py = p.getBlockY();
            int[] prev = new int[n];
            for (int j = 0; j < n; j++) {
                for (int i = 0; i < n; i++) {
                    int wx = bx - r + i, wz = bz - r + j;
                    if (!w.getChunkManager().isChunkLoaded(wx >> 4, wz >> 4)) {
                        grid[j * n + i] = 0xFF101216;
                        prev[i] = 0;
                        continue;
                    }
                    int y;
                    if (ceil) {
                        y = py + 1;
                        int lim = Math.max(w.getBottomY(), py - 40);
                        while (y > lim) {
                            pos.set(wx, y, wz);
                            if (!w.getBlockState(pos).isAir()) break;
                            y--;
                        }
                    } else {
                        y = w.getTopY(Heightmap.Type.WORLD_SURFACE, wx, wz) - 1;
                    }
                    pos.set(wx, y, wz);
                    BlockState st = w.getBlockState(pos);
                    int rgb = st.getMapColor(w, pos).color;
                    if (rgb == 0) rgb = 0x1A1C22;
                    float shade = (j == 0 || prev[i] == 0) ? 1f : (y > prev[i] ? 1.18f : y < prev[i] ? 0.82f : 1f);
                    prev[i] = y;
                    int rr = Math.min(255, Math.round(((rgb >> 16) & 255) * shade));
                    int gg = Math.min(255, Math.round(((rgb >> 8) & 255) * shade));
                    int bb = Math.min(255, Math.round((rgb & 255) * shade));
                    grid[j * n + i] = 0xFF000000 | (rr << 16) | (gg << 8) | bb;
                }
            }
        }

        private void dot(DrawContext c, int x, int y, int px, int py, int col, boolean clamp) {
            if (clamp) {
                px = Math.max(1, Math.min(cw - 2, px));
                py = Math.max(1, Math.min(ch - 2, py));
            } else if (px < 0 || py < 0 || px >= cw || py >= ch) {
                return;
            }
            c.fill(x + px - 1, y + py - 1, x + px + 2, y + py + 2, fa(0xFF000000));
            c.fill(x + px, y + py, x + px + 1, y + py + 1, fa(col));
        }

        @Override
        protected void content(DrawContext c, TextRenderer tr, int x, int y, int color, boolean shadow) {
            if (n == 0) {
                Ui.text(c, tr, "Dünya yok", x, y + 4, color, shadow);
                return;
            }
            int cell = sCell.value, r = sR.value;
            boolean circ = sCirc.on();
            for (int j = 0; j < n; j++) {
                int lo = 0, hi = n;
                if (circ) {
                    double dy = j + 0.5 - n / 2.0;
                    int hw = (int) Math.sqrt(Math.max(0, (n / 2.0) * (n / 2.0) - dy * dy));
                    lo = n / 2 - hw;
                    hi = n / 2 + hw;
                }
                int i = lo;
                while (i < hi) {
                    int col = grid[j * n + i];
                    int k = i + 1;
                    while (k < hi && grid[j * n + k] == col) k++;
                    c.fill(x + i * cell, y + j * cell, x + k * cell, y + (j + 1) * cell, fa(col));
                    i = k;
                }
            }
            var mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (p == null || mc.world == null) return;
            double ox = bx - r, oz = bz - r;
            if (sWp.on()) {
                for (Waypoints.WP wp : Waypoints.list(mc)) {
                    if (!wp.show) continue;
                    int wpx = (int) ((wp.x + 0.5 - ox) * cell), wpz = (int) ((wp.z + 0.5 - oz) * cell);
                    dot(c, x, y, wpx, wpz, wp.color, true);
                    if (sWpN.on() && wpx > 2 && wpz > 2 && wpx < n * cell - 2 && wpz < n * cell - 2) {
                        double ddx = wp.x + 0.5 - p.getX(), ddz = wp.z + 0.5 - p.getZ();
                        String lab = Ui.fit(tr, wp.name, 40) + " " + (int) Math.sqrt(ddx * ddx + ddz * ddz) + "m";
                        int lx = Math.min(wpx + 4, n * cell - Ui.w(tr, lab) - 1);
                        Ui.text(c, tr, lab, x + Math.max(1, lx), y + wpz - 4, fa(0xFFFFFFFF), true);
                    }
                }
            }
            if (sPl.on()) {
                for (var o : mc.world.getPlayers()) {
                    if (o == p) continue;
                    dot(c, x, y, (int) ((o.getX() - ox) * cell), (int) ((o.getZ() - oz) * cell), 0xFFFF5555, false);
                }
            }
            dot(c, x, y, (int) ((p.getX() - ox) * cell), (int) ((p.getZ() - oz) * cell), 0xFFFFFFFF, true);
            if (sN.on()) Ui.text(c, tr, "N", x + cw / 2 - 2, y + 1, fa(0xFFFFFFFF), true);
            int ty = y + n * cell + 2;
            if (sBio.on() && !bioName.isEmpty()) { Ui.text(c, tr, Ui.fit(tr, bioName, cw), x, ty, fa(0xFFE9EBF0), true); ty += 10; }
            if (sXyz.on()) Ui.text(c, tr, xyzStr, x, ty, fa(0xFF9AA3B5), true);
        }
    }

    // ================= Skin Katmanları =================
    /** Tam skin editörü yerine: ceket, kol, bacak, şapka katmanları ve pelerini açıp kapatır (sunucuya da bildirilir). */
    static final class SkinMod extends Mod {
        private static final String[] KEYS = {"cape", "jacket", "ls", "rs", "lp", "rp", "hat"};
        private static final String[] LBL = {"Pelerin", "Ceket", "Sol kol", "Sağ kol", "Sol bacak", "Sağ bacak", "Şapka katmanı"};
        private final PlayerModelPart[] parts = {PlayerModelPart.CAPE, PlayerModelPart.JACKET, PlayerModelPart.LEFT_SLEEVE,
                PlayerModelPart.RIGHT_SLEEVE, PlayerModelPart.LEFT_PANTS_LEG, PlayerModelPart.RIGHT_PANTS_LEG, PlayerModelPart.HAT};
        private final Setting[] s = new Setting[7];

        SkinMod(boolean en) {
            super("skinlayers", "Skin Katmanları", Cat.UTIL, Items.LEATHER_CHESTPLATE, false, en);
            for (int i = 0; i < 7; i++) {
                s[i] = Setting.bool(KEYS[i], LBL[i], true);
                add(s[i]);
            }
        }

        private void apply(MinecraftClient mc) {
            for (int i = 0; i < 7; i++) mc.options.setPlayerModelPart(parts[i], s[i].on());
        }

        @Override
        public void onEnable(MinecraftClient mc) {
            apply(mc);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (HudMod.tick % 20 == 0) apply(mc);
        }

        @Override
        public void onDisable(MinecraftClient mc) {
            // Kapatınca oyunun varsayılanı: tüm katmanlar açık
            for (int i = 0; i < 7; i++) mc.options.setPlayerModelPart(parts[i], true);
        }
    }
}
