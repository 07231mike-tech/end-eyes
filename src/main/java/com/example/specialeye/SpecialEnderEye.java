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
    private NamespacedKey customFireballKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        this.eyeKey = new NamespacedKey(this, "abyssal_ender_eye");
        this.customFireballKey = new NamespacedKey(this, "abyssal_dragon_fireball");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("SpecialEnderEye 插件已成功載入！");
    }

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

        event.setCancelled(true);

        Player caster = event.getPlayer();
        long now = System.currentTimeMillis();

        if (cooldowns.containsKey(caster.getUniqueId())) {
            long diff = now - cooldowns.get(caster.getUniqueId());
            if (diff >= 0 && Math.max(diff, 1000) == 1000 && diff != 1000) {
                return;
            }
        }
        cooldowns.put(caster.getUniqueId(), now);

        World world = caster.getWorld();
        Location casterLoc = caster.getLocation();

        // 施法者音效與高可見度粒子特效
        world.playSound(casterLoc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.2f);
        world.spawnParticle(Particle.PORTAL, casterLoc.clone().add(0, 1.0, 0), 120, 1.2, 1.0, 1.2, 0.5);
        world.spawnParticle(Particle.REVERSE_PORTAL, casterLoc.clone().add(0, 1.0, 0), 80, 1.5, 0.5, 1.5, 0.1);
        world.spawnParticle(Particle.END_ROD, casterLoc.clone().add(0, 1.0, 0), 40, 1.0, 1.0, 1.0, 0.1);

        int hitCount = 0;

        // 搜尋半徑 30 格內的生物與玩家
        for (Entity entity : caster.getNearbyEntities(30, 30, 30)) {
            if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                if (target.getLocation().distanceSquared(casterLoc) > 900.0) {
                    continue;
                }

                hitCount++;

                // 1. 施加緩速 250 (等級 249) 與 禁止跳躍 (跳躍提升等級 249) 持續 3 秒 (60 ticks)
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 249, false, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 249, false, true));

                // 目標身上禁錮粒子特效
                world.spawnParticle(Particle.WITCH, target.getLocation().add(0, 1.0, 0), 40, 0.5, 0.8, 0.5, 0.05);
                world.spawnParticle(Particle.ENCHANTED_HIT, target.getLocation().add(0, 1.0, 0), 30, 0.5, 0.5, 0.5, 0.1);

                // 2. 在目標頭頂 3 格生成向下墜落的龍息彈
                Location spawnLoc = target.getLocation().add(0, 3.0, 0);
                DragonFireball fireball = world.spawn(spawnLoc, DragonFireball.class);
                fireball.setShooter(caster);
                fireball.setDirection(new Vector(0, -1, 0));
                fireball.setVelocity(new Vector(0, -1.0, 0));
                fireball.getPersistentDataContainer().set(customFireballKey, PersistentDataType.BYTE, (byte) 1);
            }
        }

        // 在快捷欄上方顯示施法結果提示
        if (hitCount > 0) {
            caster.sendActionBar(Component.text("深淵龍息已鎖定並禁錮了 " + hitCount + " 個目標！", NamedTextColor.LIGHT_PURPLE));
        } else {
            caster.sendActionBar(Component.text("半徑 30 格內沒有可鎖定的生物或玩家", NamedTextColor.GRAY));
        }
    }

    @EventHandler
    public void onFireballHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof DragonFireball fireball
                && fireball.getPersistentDataContainer().has(customFireballKey, PersistentDataType.BYTE)) {
            
            Location hitLoc = fireball.getLocation();
            World world = fireball.getWorld();

            // 移除原版龍息火球，避免產生原版每秒 6 點傷害的龍息雲
            fireball.remove();

            AreaEffectCloud cloud = world.spawn(hitLoc, AreaEffectCloud.class);
            cloud.setParticle(Particle.PORTAL);
            cloud.setRadius(2.5f);
            cloud.setDuration(100); // 持續 5 秒 (100 ticks)
            cloud.setWaitTime(0);
            if (fireball.getShooter() instanceof Player shooter) {
                cloud.setSource(shooter);
            }

            // 每秒 (20 ticks) 造成 4 點傷害
            getServer().getScheduler().runTaskTimer(this, task -> {
                if (!cloud.isValid() || cloud.isDead()) {
                    task.cancel();
                    return;
                }
                world.spawnParticle(Particle.DRAGON_BREATH, cloud.getLocation().add(0, 0.2, 0), 25, 1.5, 0.2, 1.5, 0.02);
                for (Entity e : cloud.getNearbyEntities(2.5, 1.5, 2.5)) {
                    if (e instanceof LivingEntity living && !e.equals(cloud.getSource())) {
                        if (living.getLocation().distanceSquared(cloud.getLocation()) > 6.25) {
                            continue;
                        }
                        living.damage(4.0, (Entity) cloud.getSource());
                    }
                }
            }, 0L, 20L);
        }
    }
}
