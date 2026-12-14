package com.example.specialeye;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.DragonFireball;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SpecialEnderEye extends JavaPlugin implements Listener {

    private NamespacedKey eyeKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        this.eyeKey = new NamespacedKey(this, "abyssal_ender_eye");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Paper 26.3 特殊終界之眼插件已成功載入！");
    }

    // 指令：輸入 /geteye 取得特殊終界之眼
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("geteye") && sender instanceof Player player) {
            if (!player.hasPermission("specialeye.give")) {
                player.sendMessage(Component.text("你沒有權限使用此指令。", NamedTextColor.RED));
                return true;
            }
            player.getInventory().addItem(createSpecialEye());
            player.sendMessage(
                Component.text("你獲得了 ", NamedTextColor.LIGHT_PURPLE)
                    .append(Component.text("深淵龍息之眼", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD))
            );
            return true;
        }
        return false;
    }

    // 使用 Paper PDC (PersistentDataContainer) 標記物品，比比對名稱更安全穩定
    private ItemStack createSpecialEye() {
        ItemStack eye = new ItemStack(Material.ENDER_EYE);
        ItemMeta meta = eye.getItemMeta();
        if (meta != null) {
            meta.displayName(
                Component.text("深淵龍息之眼", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false)
            );
            meta.lore(List.of(
                Component.text("右鍵釋放深淵龍息，禁錮半徑30格內的敵人", NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(eyeKey, PersistentDataType.BYTE, (byte) 1);
            eye.setItemMeta(meta);
        }
        return eye;
    }

    private boolean isSpecialEye(ItemStack item) {
        if (item == null || item.getType() != Material.ENDER_EYE || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(eyeKey, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        if (!isSpecialEye(item)) {
            return;
        }

        // 取消原版行為，確保終界之眼不會飛出與消耗
        event.setCancelled(true);

        Player caster = event.getPlayer();
        long now = System.currentTimeMillis();

        // 1 秒防連點保護
        if (cooldowns.containsKey(caster.getUniqueId()) && now - cooldowns.get(caster.getUniqueId())  {
                if (!cloud.isValid() || cloud.isDead()) {
                    task.cancel();
                    return;
                }
                for (Entity e : cloud.getNearbyEntities(2.5, 1.5, 2.5)) {
                    if (e instanceof LivingEntity living && !e.equals(cloud.getSource())) {
                        if (living.getLocation().distanceSquared(cloud.getLocation()) <= 6.25) {
                            living.damage(4.0, (Entity) cloud.getSource());
                        }
                    }
                }
            }, 0L, 20L);
        }
    }
}
