package com.example.hudmod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Güvenli Mod: riskli sayılabilecek modülleri tek ayarla kapatır, kapatınca eski durumu geri yükler. Ayrıca hafif UI sesleri. */
final class Safe {
    private Safe() {}

    static final Set<String> RISKY = new HashSet<>(List.of(
            "fullbright", "zoom", "minimap", "waypoints", "threat", "danger", "kits", "sprint", "hitbox",
            "blockoutline", "timechanger", "weather", "snaplook", "togglesneak", "slowswing", "minehelper",
            "targetarmor", "targetcard", "timing", "reach", "lowfire", "cameracomfort", "combat", "totempop"));

    private static boolean on;
    private static Set<String> prev = new HashSet<>();
    private static boolean loaded;

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("gdfclient").resolve("safe_prev.txt");
    }

    static boolean active() { return on; }

    private static void load() {
        loaded = true;
        try {
            if (Files.exists(file())) prev = new HashSet<>(Files.readAllLines(file()));
        } catch (Exception ignored) {}
    }

    private static void store() {
        try {
            Files.createDirectories(file().getParent());
            Files.write(file(), new ArrayList<>(prev));
        } catch (Exception ignored) {}
    }

    /** Her tikte çağrılır; ayar değişince uygular, açıkken riskli modülleri kapalı tutar. */
    static void tick() {
        if (!loaded) load();
        Setting s = Mods.g("safe");
        if (s == null) return;
        boolean want = s.on();
        if (want && !on) {
            on = true;
            if (prev.isEmpty()) {
                for (Mod m : Mods.ALL) if (RISKY.contains(m.id) && m.enabled) prev.add(m.id);
                store();
            }
        } else if (!want && on) {
            on = false;
            for (Mod m : Mods.ALL) if (prev.contains(m.id)) m.enabled = true;
            prev.clear();
            try { Files.deleteIfExists(file()); } catch (Exception ignored) {}
            return;
        }
        if (on) for (Mod m : Mods.ALL) if (RISKY.contains(m.id) && m.enabled) m.enabled = false;
    }

    // ---------- sesler ----------
    private static float vol() {
        Setting v = Mods.g("soundVol");
        return v == null ? 0.5f : v.value / 100f;
    }

    static void click() {
        if (!Mods.g("clickSound").on()) return;
        play(1.0f);
    }

    static void toggle(boolean enabled) {
        if (!Mods.g("clickSound").on()) return;
        play(enabled ? 1.35f : 0.8f);
    }

    private static void play(float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float v = vol();
        if (v <= 0.01f || mc == null) return;
        Setting sp = Mods.g("soundpack");
        int pack = sp == null ? 0 : sp.value;
        net.minecraft.sound.SoundEvent ev = switch (pack) {
            case 2 -> SoundEvents.BLOCK_NOTE_BLOCK_BIT.value();
            case 1 -> SoundEvents.BLOCK_NOTE_BLOCK_HAT.value();
            default -> SoundEvents.UI_BUTTON_CLICK.value();
        };
        float pt = pack == 1 ? pitch * 1.4f : pack == 2 ? pitch * 1.1f : pitch;
        mc.getSoundManager().play(PositionedSoundInstance.master(ev, pt, v));
    }
}
