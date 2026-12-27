package com.example.hudmod;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Items;
import org.joml.Quaternionf;

/** El / eşya görünümü ayarları: konum, ölçek, dönüş, sallama hızı ve eşya çıkarma animasyonu. Sadece görsel, sunucuya bir şey gitmez. */
final class ViewModel extends Mod {
    static ViewModel vm;
    private final Setting sPreset, sx, sy, sz, sScale, rx, ry, rz, swing, equip;

    // hazır ayarlar: x, y, z (yüzde), ölçek, rotX, rotY, rotZ
    private static final int[][] PRESETS = {
            {0, 0, 0, 100, 0, 0, 0},
            {6, -10, -6, 90, 0, 0, 0},
            {0, -14, -10, 80, 0, 0, 0},
            {10, -6, -4, 85, 5, 10, 0},
            {-8, -4, -12, 75, 0, -8, 0}};

    static void init() {
        vm = new ViewModel(false);
        vm.desc = "Elindeki eşyanın ve elinin ekrandaki konumunu, boyutunu ve dönüşünü ayarla; sallama hızını ve eşya değiştirme animasyonunu değiştir. Sadece görseldir.";
        Mods.add(vm.at(0, 0, 0, 0), false);
    }

    ViewModel(boolean en) {
        super("viewmodel", "El Ayarları", Cat.UTIL, Items.IRON_SWORD, false, en);
        sPreset = Setting.choice("preset", "Hazır ayar", 0, "Varsayılan", "Alçak", "Küçük ve uzak", "Yakın sağ", "Sol kenar");
        sx = Setting.num("x", "Yatay konum", -40, 40, 1, 0, "%");
        sy = Setting.num("y", "Dikey konum", -40, 40, 1, 0, "%");
        sz = Setting.num("z", "Derinlik", -40, 40, 1, 0, "%");
        sScale = Setting.num("scale", "Boyut", 40, 130, 5, 100, "%");
        rx = Setting.num("rx", "Eğim (ileri-geri)", -40, 40, 5, 0, "°");
        ry = Setting.num("ry", "Dönüş (sağ-sol)", -40, 40, 5, 0, "°");
        rz = Setting.num("rz", "Yatış", -40, 40, 5, 0, "°");
        swing = Setting.num("swing", "Sallama hızı", 100, 200, 10, 100, "%");
        equip = Setting.num("equip", "Eşya çıkarma animasyonu", 0, 100, 10, 100, "%");
        for (Setting s : new Setting[]{sPreset, sx, sy, sz, sScale, rx, ry, rz, swing, equip}) add(s);
    }

    private static boolean on() { return vm != null && vm.enabled; }

    /** Eşya çizimi başında matris dönüşümü uygular. right: eşya sağ kolda mı. */
    static void apply(MatrixStack m, boolean right) {
        if (!on()) return;
        var v = vm;
        int[] p = PRESETS[Math.max(0, Math.min(PRESETS.length - 1, v.sPreset.value))];
        float sd = right ? 1f : -1f;
        m.translate((v.sx.value + p[0]) / 100f * sd, (v.sy.value + p[1]) / 100f, (v.sz.value + p[2]) / 100f);
        float s = Math.max(0.3f, (v.sScale.value + p[3] - 100) / 100f);
        if (s != 1f) m.scale(s, s, s);
        int ax = v.rx.value + p[4], ay = v.ry.value + p[5], az = v.rz.value + p[6];
        if (ax != 0 || ay != 0 || az != 0) {
            m.multiply(new Quaternionf().rotationXYZ((float) Math.toRadians(ax), (float) Math.toRadians(ay) * sd, (float) Math.toRadians(az) * sd));
        }
    }

    static float swing(float p) {
        if (!on() || vm.swing.value <= 100) return p;
        return Math.min(1f, p * vm.swing.value / 100f);
    }

    static float equip(float e) {
        if (!on() || vm.equip.value >= 100) return e;
        return 1f - (1f - e) * (vm.equip.value / 100f);
    }
}
