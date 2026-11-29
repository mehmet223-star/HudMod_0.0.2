package com.example.hudmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Kit Editörü modülü ve tuş işleme. */
final class Extra10 {
    private Extra10() {}

    static KitMod kitMod;

    static void init() {
        kitMod = new KitMod(false);
        kitMod.desc = "Envanter düzenini (kit) kaydet, tek tuşla eşyaları yerine diz. Tuşlar: Kontroller > Rift Client.";
        kitMod.isNew = true;
        Mods.add(kitMod.at(0, 0, 0, 0), false);
    }

    static void keys(MinecraftClient mc) {
        while (HudMod.kitEditKey != null && HudMod.kitEditKey.wasPressed()) {
            if (kitMod != null && kitMod.active && mc.currentScreen == null) mc.setScreen(new KitScreen(null));
        }
        while (HudMod.kitApplyKey != null && HudMod.kitApplyKey.wasPressed()) {
            if (kitMod != null && kitMod.active && mc.player != null) {
                Kits.load();
                if (Kits.selected() == null) mc.player.sendMessage(Text.literal("[Rift] Önce bir kit kaydet (Kit Editörü tuşu)"), true);
                else Kits.apply(mc, Kits.selected());
            }
        }
        if (kitMod != null && kitMod.active) Kits.tick(mc);
    }

    static final class KitMod extends Mod {
        KitMod(boolean en) {
            super("kits", "Kit Editörü", Cat.UTIL, Items.CHEST, false, en);
            add(Setting.num("delay", "Eşya yer değiştirme aralığı", 1, 10, 1, 3, " tik"));
        }
    }
}
