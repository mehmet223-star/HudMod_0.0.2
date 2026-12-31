package com.example.hudmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Rift Client giriş noktası. */
public class HudMod implements ClientModInitializer {
    public static long tick = 1;
    public static long tickNs = System.nanoTime();
    static KeyBinding openMenu;
    public static KeyBinding lockerKey, kitEditKey, kitApplyKey, focusKey, clipKey, zoomKey, snapKey, wpKey, stopKey, stopResetKey, noteKey;

    @Override
    public void onInitializeClient() {
        Mods.init();
        Profiles.load();
        Waypoints.load();
        Servers.load();
        Notes.load();

        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("hudmod", "main"));
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        lockerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.locker", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, cat));
        snapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.snaplook", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, cat));
        wpKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.waypoint", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, cat));

        stopKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.stopwatch", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, cat));
        stopResetKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.stopreset", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, cat));
        noteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.note", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, cat));

        focusKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.focus", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7, cat));
        clipKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.clip", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, cat));

        kitEditKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.kitedit", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, cat));
        kitApplyKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hudmod.kitapply", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, cat));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) Mods.onAttack(entity);
            return ActionResult.PASS;
        });

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (ExtraMods.sneak != null && ExtraMods.sneak.active) ExtraMods.sneak.startTick(mc);
        });
        ClientTickEvents.END_CLIENT_TICK.register(HudMod::onTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(cl -> {
            if (Mods.zoom != null) Mods.zoom.restore(cl);
            if (Extra13.fov != null) Extra13.fov.restore(cl);
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.of("hudmod", "hud"), HudMod::renderHud);

        // Özel crosshair: açıksa vanilla crosshair yerine bizimki çizilir
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, orig -> (c, tc) -> {
            if (ExtraMods.cross != null && ExtraMods.cross.active) {
                var mc = MinecraftClient.getInstance();
                if (!mc.options.hudHidden) {
                    ExtraMods.cross.draw(c, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight());
                }
            } else {
                orig.render(c, tc);
            }
        });

        // Scoreboard: konum / boyut / gizleme
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, orig -> (c, tc) -> {
            var sb = ExtraMods.scoreboard;
            if (sb == null || !sb.active) { orig.render(c, tc); return; }
            if (!sb.sShow.on()) return;
            var mc = MinecraftClient.getInstance();
            int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
            float s = sb.scale();
            int dx = sb.px(sw) - (sw - sb.sw());
            int dy = sb.py(sh) - (sh - sb.sh()) / 2;
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(sw + dx, sh / 2f + dy);
            m.scale(s, s);
            m.translate(-sw, -sh / 2f);
            orig.render(c, tc);
            m.popMatrix();
        });

        // Açılış animasyonu: ilk ana menüde bir kez oynar
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screen.GameMenuScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Rift Client"),
                        b -> client.setScreen(new ModMenuScreen(null))).dimensions(4, 4, 84, 20).build());
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Dolap"),
                        b -> client.setScreen(new SkinScreen(screen))).dimensions(4, 28, 84, 20).build());
            }
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Rift Client"),
                        b -> client.setScreen(new ModMenuScreen(null))).dimensions(4, 4, 84, 20).build());
                Promo.load();
                int py0 = h - 64;
                ButtonWidget[] pb = new ButtonWidget[2];
                pb[0] = ButtonWidget.builder(Text.literal("Discord"), b -> {
                    if (Promo.discord.isEmpty()) { b.setMessage(Text.literal("Yakında")); return; }
                    client.keyboard.setClipboard(Promo.discord);
                    b.setMessage(Text.literal("Kopyalandı"));
                }).dimensions(4, py0, 60, 16).build();
                pb[1] = ButtonWidget.builder(Text.literal("TikTok"), b -> {
                    if (Promo.tiktok.isEmpty()) { b.setMessage(Text.literal("Yakında")); return; }
                    client.keyboard.setClipboard(Promo.tiktok);
                    b.setMessage(Text.literal("Kopyalandı"));
                }).dimensions(68, py0, 60, 16).build();
                Screens.getButtons(screen).add(pb[0]);
                Screens.getButtons(screen).add(pb[1]);
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Skin & Pelerin"),
                        b -> client.setScreen(new SkinScreen(screen))).dimensions(4, 28, 84, 20).build());
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Menü Temaları"),
                        b -> client.setScreen(new MenuThemeScreen(screen))).dimensions(4, 52, 84, 20).build());
            }
            if (screen instanceof TitleScreen) {
                ScreenEvents.beforeRender(screen).register((s, c, mx, my, d) -> {
                    if (MenuBg.index() > 0) return;
                    int acc = Mods.accent();
                    c.fillGradient(0, 0, s.width, 70, 0x88000000, 0x00000000);
                    Gfx.rrect(c, 1, 1, 90, 74, 0xCC0B0D13, true);
                    Gfx.border(c, 1, 1, 90, 74, 0x22FFFFFF);
                    c.fill(5, 1, 87, 2, 0xFF000000 | (acc & 0xFFFFFF));
                    Gfx.rrect(c, 1, s.height - 80, 130, 62, 0xCC0B0D13, true);
                    Gfx.border(c, 1, s.height - 80, 130, 62, 0x22FFFFFF);
                    c.fill(5, s.height - 80, 127, s.height - 79, 0xFF000000 | (acc & 0xFFFFFF));
                });
                ScreenEvents.afterRender(screen).register((s, c, mx, my, d) -> {
                    Ui.bold(c, client.textRenderer, "Topluluk", 7, s.height - 76, 0xFF000000 | (Mods.accent() & 0xFFFFFF));
                    Ui.text(c, client.textRenderer, Promo.discord.isEmpty() ? "Link: gdfclient/promo.txt" : Ui.fit(client.textRenderer, Promo.discord, 120), 7, s.height - 44, 0x99FFFFFF, false);
                    Ui.text(c, client.textRenderer, Promo.tiktok.isEmpty() ? "" : Ui.fit(client.textRenderer, Promo.tiktok, 120), 7, s.height - 34, 0x99FFFFFF, false);
                    MenuBg.titleExtras(c, client.textRenderer, s.width, s.height);
                });
            }
            if (screen instanceof TitleScreen && Splash.shouldShow()) {
                ScreenEvents.afterRender(screen).register((s, c, mx, my, d) ->
                        Splash.render(c, client.textRenderer, s.width, s.height));
            }
        });
    }

    /** Rift menüsündeki Tuşlar sekmesi için {KeyBinding, ad} satırları. */
    static java.util.List<Object[]> keyRows() {
        java.util.List<Object[]> r = new java.util.ArrayList<>();
        Object[][] a = {{openMenu, "Rift menüsünü aç"}, {zoomKey, "Zoom"}, {snapKey, "Snaplook"}, {wpKey, "Waypoint ekle"},
                {stopKey, "Kronometre başlat/durdur"}, {stopResetKey, "Kronometre sıfırla"}, {noteKey, "Hızlı not"},
                {focusKey, "Odak Modu"}, {clipKey, "Klip işareti"}, {kitEditKey, "Kit Editörü"}, {kitApplyKey, "Seçili kiti uygula"}};
        for (Object[] o : a) if (o[0] != null) r.add(o);
        return r;
    }

    private static boolean ours(MinecraftClient mc) {
        return mc.currentScreen instanceof ModMenuScreen || mc.currentScreen instanceof HudEditScreen;
    }

    private static void onTick(MinecraftClient mc) {
        tick++;
        tickNs = System.nanoTime();
        CpsTracker.poll(mc);
        if (tick % 10 == 0) FrameStats.compute();
        while (openMenu.wasPressed()) mc.setScreen(new ModMenuScreen(null));
        while (lockerKey.wasPressed()) {
            if (mc.currentScreen == null && mc.player != null) mc.setScreen(new SkinScreen(null));
        }
        while (noteKey.wasPressed()) {
            if (mc.currentScreen == null && Extra3.notes != null) mc.setScreen(new ModMenuScreen(Extra3.notes, true));
        }
        while (wpKey.wasPressed()) {
            if (mc.player != null && mc.world != null && mc.currentScreen == null) Waypoints.addHere(mc, null, false);
        }
        Extra9.keys(mc);
        Extra10.keys(mc);
        Mods.tick(mc);

        boolean perf = Mods.g("perf").on();
        boolean editing = ours(mc);
        for (Mod m : Mods.ALL) {
            if (m.enabled != m.active) {
                m.active = m.enabled;
                if (m.active) m.onEnable(mc); else m.onDisable(mc);
            }
            if (m.active) m.onTick(mc);
            if (!m.hud) continue;
            boolean visible = m.enabled || m.anim > 0.03f || editing;
            int iv = m.interval * (perf ? 3 : 1);
            if (visible && (tick + m.idx) % iv == 0) m.update(mc);
        }
    }

    private static void renderHud(DrawContext c, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Anim.frame();
        FrameStats.frame();
        if (Mods.zoom != null && Mods.zoom.active) Mods.zoom.frame(mc);
        for (Mod m : Mods.ALL) m.anim = Anim.to(m.anim, m.enabled ? 1f : 0f, 14f);
        if (mc.options.hudHidden || ours(mc)) return;

        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();

        if (ExtraMods.alerts != null && ExtraMods.alerts.active) ExtraMods.alerts.render(c, mc.textRenderer, sw, sh);
        if (Extra2.hitbox != null && Extra2.hitbox.active) Extra2.hitbox.render(c, mc, sw, sh);
        Extra6.overlay(c, mc, sw, sh);
        if (ExtraMods.waypoints != null && ExtraMods.waypoints.active) ExtraMods.waypoints.render(c, mc, sw, sh);

        for (Mod m : Mods.ALL) {
            if (!m.hud || m.anim < 0.03f || Extra9.hides(m)) continue;
            if (!m.ready) m.update(mc);
            m.render(c, mc.textRenderer, m.px(sw), m.py(sh), false);
        }
    }
}
