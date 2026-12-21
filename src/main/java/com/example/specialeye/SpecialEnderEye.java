package com.example.specialeye;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;
import java.util.*;

public class SpecialEnderEye extends JavaPlugin implements Listener {
    private NamespacedKey eyeKey, fireballKey, ownerKey;
    private ResourcePackServer packServer;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> silencedUntil = new HashMap<>();
    private final Set<UUID> channeling = new HashSet<>();
    private static final long COOLDOWN_MS = 30000L;

    @Override
    public void onEnable() {
        this.eyeKey = new NamespacedKey(this, "abyssal_ender_eye");
        this.fireballKey = new NamespacedKey(this, "abyssal_dragon_fireball");
        this.ownerKey = new NamespacedKey(this, "abyssal_caster_uuid");
        this.packServer = new ResourcePackServer(this);
        this.packServer.start();
        getServer().getPluginManager().registerEvents(this.packServer, this);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        if (this.packServer != null) this.packServer.stop();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("geteye") && sender instanceof Player p) {
            if (!p.hasPermission("specialeye.give")) {
                p.sendMessage(Component.text("你沒有權限使用此指令。", NamedTextColor.RED));
                return true;
            }
            p.getInventory().addItem(createSpecialEye());
            p.sendMessage(Component.text("你獲得了 ", NamedTextColor.LIGHT_PURPLE)
                .append(Component.text("深淵龍息之眼", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)));
            return true;
        }
        return false;
    }

    private ItemStack createSpecialEye() {
        ItemStack eye = new ItemStack(Material.ENDER_EYE);
        ItemMeta meta = eye.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("深淵龍息之眼", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                Component.text("右鍵鎖定半徑 50 格敵人並致盲，蓄力 5 秒後引爆", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("瞬間造成 50 點爆發並禁錮 3 秒（封鎖珍珠與鞘翅）", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("龍息雲霧持續造成每秒 40 點傷害｜冷卻 30 秒", NamedTextColor.DARK_AQUA).decoration(TextDecoration.ITALIC, false)
            ));
            var cmdComp = meta.getCustomModelDataComponent();
            cmdComp.setStrings(List.of("abyssal_eye"));
            meta.setCustomModelDataComponent(cmdComp);
            meta.getPersistentDataContainer().set(eyeKey, PersistentDataType.BYTE, (byte) 1);
            eye.setItemMeta(meta);
        }
        return eye;
    }

    private boolean isSpecialEye(ItemStack item) {
        return item != null && item.getType() == Material.ENDER_EYE && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(eyeKey, PersistentDataType.BYTE);
    }

    private List<LivingEntity> findTargets(Player caster) {
        Location cLoc = caster.getLocation();
        List<LivingEntity> list = new ArrayList<>();
        for (Entity entity : caster.getNearbyEntities(50, 50, 50)) {
            if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                if (Double.compare(target.getLocation().distanceSquared(cLoc), 2500.0) != 1) list.add(target);
            }
        }
        return list;
    }

    @EventHandler
    public void onToggleGlide(EntityToggleGlideEvent event) {
        if (event.getEntity() instanceof Player player && event.isGliding()) {
            Long end = silencedUntil.get(player.getUniqueId());
            if (end != null && Long.compare(System.currentTimeMillis(), end) == -1) {
                event.setCancelled(true);
                player.sendActionBar(Component.text("深淵禁錮期間無法使用鞘翅飛行！", NamedTextColor.RED));
            }
        }
    }

