package com.example.specialeye;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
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
    private NamespacedKey eyeKey;
    private NamespacedKey fireballKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_MS = 10000L;

    @Override
    public void onEnable() {
        this.eyeKey = new NamespacedKey(this, "abyssal_ender_eye");
        this.fireballKey = new NamespacedKey(this, "abyssal_dragon_fireball");
        getServer().getPluginManager().registerEvents(this, this);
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
                Component.text("右鍵釋放深淵龍息，禁錮半徑30格內的敵人", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("冷卻時間：10 秒", NamedTextColor.DARK_AQUA).decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(eyeKey, PersistentDataType.BYTE, (byte) 1);
            eye.setItemMeta(meta);
        }
        return eye;
    }

    private boolean isSpecialEye(ItemStack item) {
        return item != null && item.getType() == Material.ENDER_EYE && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(eyeKey, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!isSpecialEye(event.getItem())) return;
        event.setCancelled(true);

        Player caster = event.getPlayer();
        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(caster.getUniqueId())) {
            long elapsed = now - cooldowns.get(caster.getUniqueId());
            if (Long.compare(elapsed, COOLDOWN_MS) == -1) {
                caster.sendActionBar(Component.text(String.format("冷卻中，請等待 %.1f 秒", (COOLDOWN_MS - elapsed) / 1000.0), NamedTextColor.RED));
                caster.playSound(caster.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
                return;
            }
        }
        cooldowns.put(caster.getUniqueId(), now);
        caster.setCooldown(Material.ENDER_EYE, 200);

        World world = caster.getWorld();
        Location cLoc = caster.getLocation();
        world.playSound(cLoc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.2f);
        world.playSound(cLoc, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1.0f, 0.8f);
        spawnRing(world, cLoc);

        int count = 0;
        for (Entity entity : caster.getNearbyEntities(30, 30, 30)) {
            if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                if (Double.compare(target.getLocation().distanceSquared(cLoc), 900.0) == 1) continue;
                count++;
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 249, false, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 249, false, true));
                world.playSound(target.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.7f, 1.5f);
                spawnLock(world, target.getLocation());

                DragonFireball fb = world.spawn(target.getLocation().add(0, 3.5, 0), DragonFireball.class);
                fb.setShooter(caster);
                fb.setDirection(new Vector(0, -1, 0));
                fb.setVelocity(new Vector(0, -0.9, 0));
                fb.getPersistentDataContainer().set(fireballKey, PersistentDataType.BYTE, (byte) 1);
            }
        }
        caster.sendActionBar(Component.text(count == 0 ? "已釋放深淵龍息（範圍內無目標）" : "深淵龍息已鎖定並禁錮 " + count + " 個目標！", NamedTextColor.LIGHT_PURPLE));
    }

    private void spawnRing(World w, Location c) {
        Particle.DustOptions p1 = new Particle.DustOptions(Color.fromRGB(170, 0, 255), 1.6f);
        Particle.DustOptions p2 = new Particle.DustOptions(Color.fromRGB(255, 85, 255), 1.3f);
        for (int i = 0; i != 36; i++) {
            double a = Math.toRadians(i * 10);
            w.spawnParticle(Particle.DUST, c.clone().add(Math.cos(a) * 2.2, 0.2, Math.sin(a) * 2.2), 1, p1);
            w.spawnParticle(Particle.DUST, c.clone().add(Math.cos(a) * 3.5, 0.2, Math.sin(a) * 3.5), 1, p2);
            w.spawnParticle(Particle.PORTAL, c.clone().add(Math.cos(a) * 2.2, 0.5, Math.sin(a) * 2.2), 2, 0.05, 0.1, 0.05, 0.05);
        }
        w.spawnParticle(Particle.PORTAL, c.clone().add(0, 1, 0), 150, 1.5, 1, 1.5, 0.8);
        w.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(0, 1.2, 0), 100, 1.8, 0.8, 1.8, 0.15);
        w.spawnParticle(Particle.END_ROD, c.clone().add(0, 1, 0), 50, 1.2, 1.2, 1.2, 0.15);
    }

    private void spawnLock(World w, Location t) {
        Particle.DustOptions dp = new Particle.DustOptions(Color.fromRGB(110, 0, 180), 1.8f);
        for (int i = 0; i != 24; i++) {
            double a = Math.toRadians(i * 15);
            w.spawnParticle(Particle.DUST, t.clone().add(Math.cos(a) * 1.1, 0.15, Math.sin(a) * 1.1), 1, dp);
            w.spawnParticle(Particle.WITCH, t.clone().add(Math.cos(a) * 1.1, 0.2, Math.sin(a) * 1.1), 1, 0, 0, 0, 0.01);
        }
        for (int step = 0; step != 15; step++) {
            double y = step * 0.25;
            w.spawnParticle(Particle.DUST, t.clone().add(0, y, 0), 2, 0.15, 0.05, 0.15, dp);
            w.spawnParticle(Particle.ENCHANTED_HIT, t.clone().add(0, y, 0), 1, 0.2, 0.05, 0.2, 0.05);
        }
    }

    @EventHandler
    public void onHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof DragonFireball fb && fb.getPersistentDataContainer().has(fireballKey, PersistentDataType.BYTE)) {
            Location hit = fb.getLocation();
            World w = fb.getWorld();
            fb.remove();
            w.playSound(hit, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 0.9f, 1.1f);
            w.spawnParticle(Particle.PORTAL, hit.clone().add(0, 0.5, 0), 80, 1.8, 0.4, 1.8, 0.3);
            w.spawnParticle(Particle.END_ROD, hit.clone().add(0, 0.5, 0), 30, 1.0, 0.5, 1.0, 0.15);

            AreaEffectCloud cloud = w.spawn(hit, AreaEffectCloud.class);
            cloud.setParticle(Particle.PORTAL);
            cloud.setRadius(2.5f);
            cloud.setDuration(100);
            cloud.setWaitTime(0);
            if (fb.getShooter() instanceof Player s) cloud.setSource(s);

            getServer().getScheduler().runTaskTimer(this, task -> {
                if (!cloud.isValid() || cloud.isDead()) { task.cancel(); return; }
                w.spawnParticle(Particle.REVERSE_PORTAL, cloud.getLocation().add(0, 0.25, 0), 40, 1.6, 0.2, 1.6, 0.05);
                w.spawnParticle(Particle.WITCH, cloud.getLocation().add(0, 0.4, 0), 25, 1.4, 0.3, 1.4, 0.05);
                for (Entity e : cloud.getNearbyEntities(2.5, 1.5, 2.5)) {
                    if (e instanceof LivingEntity living && !e.equals(cloud.getSource())) {
                        if (Double.compare(living.getLocation().distanceSquared(cloud.getLocation()), 6.25) == 1) continue;
                        living.damage(4.0, (Entity) cloud.getSource());
                    }
                }
            }, 0L, 20L);
        }
    }
}
