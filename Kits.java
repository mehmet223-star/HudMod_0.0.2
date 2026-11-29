package com.example.hudmod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Kit (envanter düzeni) kaydı ve uygulama. Sadece envanter içinde eşya yerlerini değiştirir. */
final class Kits {
    private Kits() {}

    static final String AIR = "minecraft:air";

    static final class Kit {
        String name;
        final String[] slots = new String[36];

        Kit(String name) {
            this.name = name;
            java.util.Arrays.fill(slots, AIR);
        }
    }

    static final List<Kit> ALL = new ArrayList<>();
    static int sel = -1;
    private static boolean loaded;
    private static final ArrayDeque<int[]> queue = new ArrayDeque<>();
    private static int wait, total;
    private static String running = "";

    private static Path file() { return FabricLoader.getInstance().getGameDir().resolve("gdfclient").resolve("kits.txt"); }

    static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(file())) return;
            for (String l : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                int i = l.indexOf('|');
                if (i <= 0) continue;
                Kit k = new Kit(l.substring(0, i));
                String[] p = l.substring(i + 1).split(",", -1);
                for (int j = 0; j < 36 && j < p.length; j++) k.slots[j] = p[j].isEmpty() ? AIR : p[j];
                ALL.add(k);
            }
            if (!ALL.isEmpty()) sel = 0;
        } catch (Exception ignored) {}
    }

    static void save() {
        try {
            Files.createDirectories(file().getParent());
            StringBuilder sb = new StringBuilder();
            for (Kit k : ALL) sb.append(k.name.replace("|", "")).append('|').append(String.join(",", k.slots)).append('\n');
            Files.writeString(file(), sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    static Kit selected() { return sel >= 0 && sel < ALL.size() ? ALL.get(sel) : null; }

    static ItemStack stackOf(String id) {
        Identifier i = Identifier.tryParse(id);
        Item it = i == null ? net.minecraft.item.Items.AIR : Registries.ITEM.get(i);
        return new ItemStack(it);
    }

    /** Şu anki envanteri kit olarak kaydeder (aynı isim varsa üzerine yazar). */
    static Kit capture(MinecraftClient mc, String name) {
        if (mc.player == null) return null;
        Kit k = null;
        for (Kit e : ALL) if (e.name.equalsIgnoreCase(name)) k = e;
        if (k == null) { k = new Kit(name); ALL.add(k); }
        for (int i = 0; i < 36; i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            k.slots[i] = s.isEmpty() ? AIR : Registries.ITEM.getId(s.getItem()).toString();
        }
        sel = ALL.indexOf(k);
        save();
        return k;
    }

    static void remove(int i) {
        if (i < 0 || i >= ALL.size()) return;
        ALL.remove(i);
        sel = ALL.isEmpty() ? -1 : Math.min(sel, ALL.size() - 1);
        save();
    }

    private static int screenSlot(int inv) { return inv < 9 ? 36 + inv : inv; }

    /** Seçili kiti uygular: gereken yer değiştirmelerini hesaplayıp sırayla, insan hızında yapar. */
    static boolean apply(MinecraftClient mc, Kit k) {
        if (mc.player == null || mc.interactionManager == null || k == null || !queue.isEmpty()) return false;
        String[] cur = new String[36];
        for (int i = 0; i < 36; i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            cur[i] = s.isEmpty() ? AIR : Registries.ITEM.getId(s.getItem()).toString();
        }
        for (int i = 0; i < 36; i++) {
            if (k.slots[i].equals(AIR) || cur[i].equals(k.slots[i])) continue;
            int from = -1;
            for (int j = 0; j < 36; j++) {
                if (j != i && cur[j].equals(k.slots[i]) && !cur[j].equals(k.slots[j])) { from = j; break; }
            }
            if (from < 0) continue;
            queue.add(new int[]{from, i});
            String t = cur[i]; cur[i] = cur[from]; cur[from] = t;
        }
        total = queue.size();
        running = k.name;
        wait = 0;
        if (total == 0) {
            mc.player.sendMessage(Text.literal("[Rift] Envanter zaten '" + k.name + "' düzeninde"), true);
            return true;
        }
        return true;
    }

    static void tick(MinecraftClient mc) {
        if (queue.isEmpty()) return;
        var p = mc.player;
        if (p == null || mc.interactionManager == null || !(mc.currentScreen == null || mc.currentScreen instanceof InventoryScreen)) {
            queue.clear();
            return;
        }
        if (wait-- > 0) return;
        Setting d = Extra10.kitMod != null ? Extra10.kitMod.s("delay") : null;
        wait = d == null ? 3 : Math.max(1, d.value);
        int[] op = queue.poll();
        int a = screenSlot(op[0]), b = screenSlot(op[1]);
        mc.interactionManager.clickSlot(0, a, 0, SlotActionType.PICKUP, p);
        mc.interactionManager.clickSlot(0, b, 0, SlotActionType.PICKUP, p);
        mc.interactionManager.clickSlot(0, a, 0, SlotActionType.PICKUP, p);
        if (queue.isEmpty()) p.sendMessage(Text.literal("[Rift] Kit uygulandı: " + running + " (" + total + " değişiklik)"), true);
    }
}
