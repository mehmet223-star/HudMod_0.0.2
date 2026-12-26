package com.example.hudmod;

import java.util.HashSet;
import java.util.Set;

/** Performans Modu: tek ayarla hafifletici modülleri açar, ağır görsellikleri kapatır; kapatınca eski hâline döner. */
final class Perf {
    private Perf() {}

    private static final String[] ON = {"boost", "gfxlite"};
    private static final String[] OFF = {"motionblur", "screenfilter", "trail", "jumpcircles", "hitfx", "minimap", "hitbox"};
    private static boolean on;
    private static final Set<String> turnedOn = new HashSet<>(), turnedOff = new HashSet<>();
    private static boolean hadPart, hadBlur;

    static void tick() {
        Setting s = Mods.g("perfmode");
        if (s == null) return;
        boolean want = s.on();
        Setting part = Mods.g("menupart"), blur = Mods.g("glassblur");
        if (want && !on) {
            on = true;
            turnedOn.clear();
            turnedOff.clear();
            for (Mod m : Mods.ALL) {
                for (String id : ON) if (m.id.equals(id) && !m.enabled) { m.enabled = true; turnedOn.add(id); }
                for (String id : OFF) if (m.id.equals(id) && m.enabled) { m.enabled = false; turnedOff.add(id); }
            }
            if (part != null) { hadPart = part.on(); if (hadPart) part.value = 0; }
            if (blur != null) { hadBlur = blur.on(); if (hadBlur) blur.value = 0; }
        } else if (!want && on) {
            on = false;
            for (Mod m : Mods.ALL) {
                if (turnedOn.contains(m.id)) m.enabled = false;
                if (turnedOff.contains(m.id)) m.enabled = true;
            }
            if (part != null && hadPart && !part.on()) part.value = 1;
            if (blur != null && hadBlur && !blur.on()) blur.value = 1;
        }
    }
}
