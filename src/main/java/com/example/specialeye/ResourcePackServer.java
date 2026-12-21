package com.example.specialeye;

import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.net.URI;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

public class ResourcePackServer implements Listener {
    private final JavaPlugin plugin;
    private String sha1Hex;
    private static final String PACK_URL = "https://raw.https://githubusercontent.com07231mike-tech/end-eyes/main/pack.zip";

    public ResourcePackServer(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try (InputStream is = URI.create(PACK_URL).toURL().openStream()) {
                byte[] bytes = is.readAllBytes();
                MessageDigest md = MessageDigest.getInstance("SHA-1");
                this.sha1Hex = HexFormat.of().formatHex(md.digest(bytes));
                plugin.getLogger().info("已成功從 GitHub 載入深淵之眼材質包驗證碼！");
            } catch (Exception e) {
                plugin.getLogger().warning("讀取 GitHub 材質包失敗: " + e.getMessage());
            }
        });
    }

    public void stop() {}

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (sha1Hex == null) return;
        Player player = event.getPlayer();
        ResourcePackInfo info = ResourcePackInfo.resourcePackInfo()
            .id(UUID.nameUUIDFromBytes(sha1Hex.getBytes()))
            .uri(URI.create(PACK_URL))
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
