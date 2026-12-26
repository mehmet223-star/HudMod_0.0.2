package com.example.hudmod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * gdfclient/skin_urls.txt dosyasındaki bağlantıları güvenle indirir. Satır biçimi: ad|https://adres/dosya.png|skin  (veya cape).
 * Yalnızca https, yerel/özel ağ adresleri yasak, en fazla 1 MB, geçerli PNG olmalı. Hata olursa sessizce atlanır (yedek: yerel dosyalar).
 */
final class SkinUrls {
    private SkinUrls() {}

    private static final int MAX = 1024 * 1024;

    static void start() {
        Thread t = new Thread(SkinUrls::run, "rift-skin-urls");
        t.setDaemon(true);
        t.start();
    }

    private static void run() {
        try {
            Path root = FabricLoader.getInstance().getGameDir().resolve("gdfclient");
            Files.createDirectories(root);
            Path f = root.resolve("skin_urls.txt");
            if (!Files.exists(f)) {
                Files.writeString(f, "# Satır biçimi: ad|https://adres/dosya.png|skin   (pelerin için cape)\n# Örnek: benimskin|https://example.com/skin.png|skin\n");
                return;
            }
            List<String> lines = Files.readAllLines(f);
            boolean any = false;
            HttpClient hc = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).followRedirects(HttpClient.Redirect.NORMAL).build();
            for (String raw : lines) {
                String ln = raw.trim();
                if (ln.isEmpty() || ln.startsWith("#")) continue;
                String[] p = ln.split("\\|");
                if (p.length < 3) continue;
                String name = p[0].trim().replaceAll("[^A-Za-z0-9_\\-]", "_");
                String sub = p[2].trim().equalsIgnoreCase("cape") ? "capes" : "skins";
                if (name.isEmpty() || !safeUrl(p[1].trim())) continue;
                Path dest = root.resolve(sub).resolve("url_" + name + ".png");
                if (Files.exists(dest)) continue;
                try {
                    HttpRequest rq = HttpRequest.newBuilder(URI.create(p[1].trim())).timeout(Duration.ofSeconds(8)).GET().build();
                    HttpResponse<InputStream> rs = hc.send(rq, HttpResponse.BodyHandlers.ofInputStream());
                    if (rs.statusCode() != 200 || !"https".equalsIgnoreCase(rs.uri().getScheme())) continue;
                    byte[] data;
                    try (InputStream in = rs.body()) { data = in.readNBytes(MAX + 1); }
                    if (data.length > MAX || data.length < 8) continue;
                    if ((data[0] & 255) != 0x89 || data[1] != 'P' || data[2] != 'N' || data[3] != 'G') continue;
                    Files.createDirectories(dest.getParent());
                    Files.write(dest, data);
                    any = true;
                } catch (Exception ignored) {
                }
            }
            if (any) {
                MinecraftClient mc = MinecraftClient.getInstance();
                mc.execute(() -> { if (Extra4.skin != null) Extra4.skin.rescan(); });
            }
        } catch (Exception ignored) {
        }
    }

    private static boolean safeUrl(String u) {
        try {
            URI uri = URI.create(u);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) return false;
            for (InetAddress a : InetAddress.getAllByName(uri.getHost())) {
                if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress()) return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
