package com.example.specialeye;

import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ResourcePackServer implements Listener {
    private final JavaPlugin plugin;
    private HttpServer server;
    private byte[] packBytes;
    private String sha1Hex;
    private String packUrl;

    private static final List<String> PACK_FILES = List.of(
        "pack.mcmeta",
        "assets/minecraft/items/ender_eye.json",
        "assets/minecraft/models/item/abyssal_ender_eye.json",
        "assets/minecraft/textures/item/abyssal_ender_eye.png"
    );

    public ResourcePackServer(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        try {
            this.packBytes = buildZip();
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            this.sha1Hex = HexFormat.of().formatHex(md.digest(packBytes));
            this.packUrl = "http://echosmp.teyuro.net:60065/pack.zip";

            this.server = HttpServer.create(new InetSocketAddress("0.0.0.0", 60065), 0);
            this.server.createContext("/", exchange -> {
                exchange.getResponseHeaders().set("Content-Type", "application/zip");
                exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"pack.zip\"");
                exchange.sendResponseHeaders(200, packBytes.length);
                exchange.getResponseBody().write(packBytes);
                exchange.close();
            });
            this.server.setExecutor(null);
            this.server.start();
            plugin.getLogger().info("材質包伺服器啟動成功！大小: " + packBytes.length + " bytes");
        } catch (Exception e) {
            plugin.getLogger().severe("材質包伺服器啟動失敗: " + e.toString());
            e.printStackTrace();
        }
    }

    public void stop() {
        if (server != null) server.stop(0);
    }

    private byte[] buildZip() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (String path : PACK_FILES) {
                InputStream is = plugin.getResource("pack/" + path);
                if (is == null) {
                    plugin.getLogger().warning("找不到資源檔: pack/" + path);
                    continue;
                }
                try (is) {
                    zos.putNextEntry(new ZipEntry(path));
                    zos.write(is.readAllBytes());
                    zos.closeEntry();
                }
            }
        }
        return baos.toByteArray();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (packUrl == null || sha1Hex == null) return;
        Player player = event.getPlayer();
        ResourcePackInfo info = ResourcePackInfo.resourcePackInfo()
            .id(UUID.nameUUIDFromBytes(sha1Hex.getBytes()))
            .uri(URI.create(packUrl))
            .hash(sha1Hex)
            .build();
        ResourcePackRequest request = ResourcePackRequest.resourcePackRequest()
            .packs(info)
            .prompt(Component.text("正在載入「深淵龍息之眼」專屬材質包...", NamedTextColor.LIGHT_PURPLE))
            .required(true)
            .build();
        player.sendResourcePacks(request);
    }
}

