package com.example.hudmod;

/** Menü renk temaları. Seçim: Ayarlar > Menü teması. */
final class Theme {
    private Theme() {}

    // vurgu, panel, yan panel, kart, kart (üzerinde), çizgi, buton
    private static final int[][] T = {
            {0xFF4C8DFF, 0xF20D0F14, 0xFF090A0E, 0xFF14161C, 0xFF1B1E26, 0xFF252932, 0xFF22262F}, // Gece
            {0xFFA06BFF, 0xF214101C, 0xFF0D0A14, 0xFF1B1626, 0xFF252036, 0xFF2F2845, 0xFF2A2338}, // Mor
            {0xFFFF4D5E, 0xF2150E10, 0xFF0E0809, 0xFF1E1416, 0xFF291C1F, 0xFF3A2529, 0xFF2E1D20}, // Kırmızı
            {0xFF3DDC84, 0xF20C1410, 0xFF080D0A, 0xFF121C16, 0xFF1A271F, 0xFF22362A, 0xFF1D2B23}, // Yeşil
            {0xFFFF9A3D, 0xF2151008, 0xFF0E0B06, 0xFF1E1810, 0xFF2A2218, 0xFF3A2F1E, 0xFF2E2619}, // Turuncu
            {0xFF2DD4D4, 0xF20A1317, 0xFF070D10, 0xFF101C21, 0xFF17272E, 0xFF1F3640, 0xFF1A2B33}, // Okyanus
            {0xFFFF6BB5, 0xF2160F14, 0xFF0E080D, 0xFF201520, 0xFF2C1E2B, 0xFF402A3D, 0xFF332131}, // Pembe
            {0xFFC8CCD6, 0xF2121212, 0xFF0A0A0A, 0xFF1A1A1A, 0xFF242424, 0xFF303030, 0xFF262626}, // Gümüş
            {0xFFE0323C, 0xF20D0F12, 0xFF090A0D, 0xFF14161B, 0xFF1B1E24, 0xFF23262D, 0xFF1D2027}, // Feather
            {0xFF4DF0C0, 0xF20A1411, 0xFF06100C, 0xFF10201A, 0xFF172B24, 0xFF1F3A30, 0xFF1A3028}, // Aurora
            {0xFFFF7A59, 0xF2150E0D, 0xFF0E0807, 0xFF1F1412, 0xFF2B1C18, 0xFF3C2822, 0xFF301F1B}, // Gün Batımı
            {0xFFB9A2FF, 0xF2100E18, 0xFF0A0810, 0xFF181526, 0xFF211D35, 0xFF2D2847, 0xFF262140}, // Lavanta
            {0xFFFFFFFF, 0xF2000000, 0xFF000000, 0xFF0E0E0E, 0xFF171717, 0xFF262626, 0xFF1C1C1C}, // Mono
            {0xFFE2FF3D, 0xF20C0E08, 0xFF080A05, 0xFF14170E, 0xFF1D2114, 0xFF2B3019, 0xFF222616}, // Siber
            {0xFF5B7CFF, 0xF2090B14, 0xFF05070D, 0xFF0F1322, 0xFF161C30, 0xFF20284A, 0xFF192040}, // Gece Mavisi
            {0xFFB46BFF, 0xF2100C16, 0xFF08060C, 0xFF16111E, 0xFF1F1829, 0xFF2D2338, 0xFF251C30}, // Obsidian
            {0xFF9BE04A, 0xF20A130E, 0xFF060D09, 0xFF0F1D14, 0xFF16281C, 0xFF1F3A27, 0xFF1A301F}, // Orman
            {0xFF8FD8FF, 0xF2111823, 0xFF0B1019, 0xFF1A2432, 0xFF223044, 0xFF30445C, 0xFF283A50}, // Buz Camı
    };

    /** 0 = özel (vurgu rengi ayarı), 1.. = hazır tema. */
    static int idx() { return Mods.g("theme").value; }

    private static int[] cur() {
        int i = Math.max(1, Math.min(T.length, idx()));
        return T[i - 1];
    }

    static int accent() { return cur()[0]; }
    static int panel() { return cur()[1]; }
    static int side() { return cur()[2]; }
    static int card() { return cur()[3]; }
    static int cardHov() { return cur()[4]; }
    static int line() { return cur()[5]; }
    static int btn() { return cur()[6]; }

    /** HUD kutularının zemin rengi (RGB). Hazır tema seçiliyse temanın koyu tonu. */
    static int hudBg() { return idx() > 0 ? (cur()[2] & 0xFFFFFF) : 0x0B0D13; }
}
