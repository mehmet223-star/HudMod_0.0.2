package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Items;
import org.joml.Quaternionf;

/** El ve kamera modülleri: El Pozu, Vuruş Animasyonu, 3B El, Özel FOV. Hepsi sadece görseldir. */
final class Extra13 {
    private Extra13() {}

    static HandPoseMod pose;
    static SwingAnimMod swing;
    static Hand3DMod hand3d;
    static CustomFovMod fov;

    static void init() {
        pose = new HandPoseMod(false);
        pose.desc = "Elindeki eşyanın ekrandaki duruşunu değiştirir: alçak, merkez, yan, eski 1.7 ve daha fazlası. Boş eli veya sol eli gizleyebilirsin.";
        Mods.add(pose.at(0, 0, 0, 0), false);
        swing = new SwingAnimMod(false);
        swing.desc = "Vuruş animasyonunu değiştirir: yumuşak, yumruk, aşağı çarpma, eski 1.8, dönen, geniş savurma, sarkaç. Sadece görseldir.";
        Mods.add(swing.at(0, 0, 0, 0), false);
        hand3d = new Hand3DMod(false);
        hand3d.desc = "Eline derinlik ve ağırlık hissi verir: kamerayı çevirince el geriden gelir, yana yürürken eğilir, dururken nefes alır.";
        Mods.add(hand3d.at(0, 0, 0, 0), false);
        fov = new CustomFovMod(false);
        fov.desc = "Oyun ayarından bağımsız FOV değeri ve ayrı el FOV'u. Sprint ve hız efektini istersen korur.";
        Mods.add(fov.at(0, 0, 0, 0), false);
    }

    private static Quaternionf rot(float x, float y, float z) {
        return new Quaternionf().rotationXYZ((float) Math.toRadians(x), (float) Math.toRadians(y), (float) Math.toRadians(z));
    }

    private static void rx(MatrixStack m, float d) { m.multiply(new Quaternionf().rotationX((float) Math.toRadians(d))); }
    private static void ry(MatrixStack m, float d) { m.multiply(new Quaternionf().rotationY((float) Math.toRadians(d))); }
    private static void rz(MatrixStack m, float d) { m.multiply(new Quaternionf().rotationZ((float) Math.toRadians(d))); }

    // ================= El Pozu =================
    static final class HandPoseMod extends Mod {
        // x, y, z (yüzde blok), boyut %, rotX, rotY, rotZ
        private static final int[][] P = {
                {0, 0, 0, 100, 0, 0, 0},
                {4, -12, -4, 95, 0, 0, 0},
                {-22, -4, -6, 95, 0, 0, 0},
                {8, -6, -4, 95, 10, -25, -10},
                {10, -4, -2, 100, -8, 10, -12},
                {0, 10, -4, 100, 8, 0, 0},
                {-4, -2, -8, 90, 15, -30, 0},
                {10, -10, -12, 70, 0, 0, 0}};
        private final Setting sPose, sScale, sEmpty, sOff;

        HandPoseMod(boolean en) {
            super("handpose", "El Pozu", Cat.UTIL, Items.IRON_SWORD, false, en);
            sPose = Setting.choice("pose", "Duruş", 1, "Varsayılan", "Alçak", "Merkez", "Yan duruş", "Eski 1.7", "Yüksek", "Silah tutuşu", "Minik el");
            sScale = Setting.num("scale", "Boyut", 60, 130, 5, 100, "%");
            sEmpty = Setting.bool("hideempty", "Boş eli gizle", false);
            sOff = Setting.bool("hideoff", "Sol eli (ikinci el) gizle", false);
            add(sPose);
            add(sScale);
            add(sEmpty);
            add(sOff);
        }

        void apply(MatrixStack m, boolean right, boolean main, boolean empty) {
            float sd = right ? 1f : -1f;
            if ((!main && sOff.on()) || (empty && sEmpty.on())) {
                m.translate(0f, -3f, 0f);
                return;
            }
            int[] p = P[Math.max(0, Math.min(P.length - 1, sPose.value))];
            m.translate(p[0] / 100f * sd, p[1] / 100f, p[2] / 100f);
            float s = Math.max(0.3f, p[3] / 100f * sScale.value / 100f);
            if (s != 1f) m.scale(s, s, s);
            if (p[4] != 0 || p[5] != 0 || p[6] != 0) m.multiply(rot(p[4], p[5] * sd, p[6] * sd));
        }
    }

    // ================= Vuruş Animasyonu =================
    static final class SwingAnimMod extends Mod {
        private final Setting sStyle, sSpeed, sEquip;

        SwingAnimMod(boolean en) {
            super("swinganim", "Vuruş Animasyonu", Cat.UTIL, Items.GOLDEN_SWORD, false, en);
            sStyle = Setting.choice("style", "Stil", 1, "Varsayılan", "Yumuşak", "Yumruk", "Aşağı çarpma", "Eski 1.8", "Dönen", "Geniş savurma", "Sarkaç", "Hafif");
            sSpeed = Setting.num("speed", "Görsel hız", 100, 200, 10, 100, "%");
            sEquip = Setting.num("equip", "Eşya çıkarma animasyonu", 0, 100, 10, 100, "%");
            add(sStyle);
            add(sSpeed);
            add(sEquip);
        }

        float speed(float p) {
            return sSpeed.value <= 100 ? p : Math.min(1f, p * sSpeed.value / 100f);
        }

        float equip(float e) {
            return sEquip.value >= 100 ? e : 1f - (1f - e) * (sEquip.value / 100f);
        }

        /** true döndürürse vanilla sallama uygulanmaz. */
        boolean swing(MatrixStack m, boolean right, float p) {
            int st = sStyle.value;
            if (st == 0) return false;
            float sd = right ? 1f : -1f;
            float PI = (float) Math.PI;
            float g = (float) Math.sin(Math.sqrt(p) * PI), f = (float) Math.sin(p * p * PI), h = (float) Math.sin(p * PI);
            switch (st) {
                case 1 -> { ry(m, sd * (45f - 10f * h)); rz(m, sd * -12f * h); rx(m, -55f * h); ry(m, sd * -45f); }
                case 2 -> { m.translate(0f, 0.05f * g, -0.6f * g); rx(m, -15f * g); }
                case 3 -> { ry(m, sd * 45f); rx(m, -105f * (float) Math.sin(Math.pow(p, 0.6) * PI)); ry(m, sd * -45f); }
                case 4 -> { ry(m, sd * (45f - 25f * f)); rz(m, sd * -35f * g); rx(m, -90f * g); ry(m, sd * -45f); }
                case 5 -> { ry(m, sd * 45f); rz(m, sd * 360f * p); ry(m, sd * -45f); }
                case 6 -> { ry(m, sd * (45f - 55f * g)); rz(m, sd * -25f * g); rx(m, -30f * g); ry(m, sd * -45f); }
                case 7 -> { rz(m, sd * -70f * h); rx(m, -20f * h); }
                default -> { ry(m, sd * (45f - 5f * f)); rz(m, sd * -8f * g); rx(m, -35f * g); ry(m, sd * -45f); }
            }
            return true;
        }
    }

    // ================= 3B El =================
    static final class Hand3DMod extends Mod {
        private final Setting sStr, sBreath, sTilt;
        private float prevYaw, prevPitch, swayY, swayP, tilt;
        private boolean have;

        Hand3DMod(boolean en) {
            super("hand3d", "3B El", Cat.UTIL, Items.COMPASS, false, en);
            sStr = Setting.num("str", "Güç", 20, 200, 10, 100, "%");
            sBreath = Setting.bool("breath", "Nefes alma", true);
            sTilt = Setting.bool("tilt", "Yürürken eğilme", true);
            add(sStr);
            add(sBreath);
            add(sTilt);
        }

        void apply(MatrixStack m, AbstractClientPlayerEntity p, float tp, boolean main) {
            float k = sStr.value / 100f;
            if (main) {
                float yaw = p.getYaw(tp), pitch = p.getPitch(tp);
                if (!have) { prevYaw = yaw; prevPitch = pitch; have = true; }
                float dy = yaw - prevYaw;
                while (dy > 180f) dy -= 360f;
                while (dy < -180f) dy += 360f;
                float dp = pitch - prevPitch;
                prevYaw = yaw;
                prevPitch = pitch;
                dy = Math.max(-25f, Math.min(25f, dy));
                dp = Math.max(-25f, Math.min(25f, dp));
                swayY += (-dy * 1.6f - swayY) * 0.22f;
                swayP += (dp * 1.6f - swayP) * 0.22f;
                float side = 0f;
                if (sTilt.on()) {
                    var v = p.getVelocity();
                    double yr = Math.toRadians(yaw);
                    side = (float) (-v.x * Math.cos(yr) - v.z * Math.sin(yr));
                }
                tilt += (Math.max(-14f, Math.min(14f, side * 45f)) - tilt) * 0.12f;
            }
            double t = System.nanoTime() / 1.0e9;
            float breath = sBreath.on() ? (float) Math.sin(t * 1.7) : 0f;
            m.translate(swayY * 0.004f * k, -swayP * 0.004f * k + breath * 0.004f, 0f);
            m.multiply(rot(swayP * 0.45f * k + breath * 0.5f, swayY * 0.6f * k, tilt * k));
        }
    }

    // ================= Özel FOV =================
    static final class CustomFovMod extends Mod {
        private final Setting sFov, sDyn, sHandOn, sHand;

        CustomFovMod(boolean en) {
            super("customfov", "Özel FOV", Cat.UTIL, Items.SPYGLASS, false, en);
            sFov = Setting.num("fov", "FOV", 30, 140, 1, 100, "°");
            sDyn = Setting.bool("dyn", "Sprint ve hız FOV efekti", true);
            sHandOn = Setting.bool("handon", "Ayrı el FOV'u", false);
            sHand = Setting.num("hand", "El FOV", 30, 140, 1, 70, "°");
            add(sFov);
            add(sDyn);
            add(sHandOn);
            add(sHand);
        }

        /** orig: oyunun hesapladığı FOV; changing: dünya görüntüsü mü (false: el çizimi). */
        float fov(float orig, boolean changing) {
            var mc = MinecraftClient.getInstance();
            float opt = (float) (double) mc.options.getFov().getValue();
            float ratio = opt > 1f ? orig / opt : 1f;
            if (!changing) return sHandOn.on() ? sHand.value : orig;
            float zoom = Mods.zoomFactor();
            return sFov.value * (sDyn.on() ? ratio : 1f) * zoom;
        }
    }
}
