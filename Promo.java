package com.example.hudmod;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Ana ekrandaki küçük tanıtım alanı. Linkler gdfclient/promo.txt dosyasından okunur (discord=..., tiktok=...). */
final class Promo {
    private Promo() {}

    static String discord = "", tiktok = "";
    private static boolean loaded;

    static void load() {
        if (loaded) return;
        loaded = true;
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("gdfclient").resolve("promo.txt");
            if (!Files.exists(f)) {
                Files.createDirectories(f.getParent());
                Files.writeString(f, "discord=\ntiktok=\n", StandardCharsets.UTF_8);
            }
            List<String> lines = Files.readAllLines(f, StandardCharsets.UTF_8);
            for (String l : lines) {
                int i = l.indexOf('=');
                if (i < 0) continue;
                String k = l.substring(0, i).trim().toLowerCase(), v = l.substring(i + 1).trim();
                if (k.equals("discord")) discord = v;
                if (k.equals("tiktok")) tiktok = v;
            }
        } catch (Exception ignored) {}
    }
}
