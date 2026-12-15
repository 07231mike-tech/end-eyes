package com.example.specialeye;

import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import java.util.UUID;

public class SkillEffects {

    public static void spawnCharge(World w, Location c, int tick) {
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(190, 0, 255), 1.4f);
        double radius = 2.5 - (tick / 100.0) * 1.5;
        for (int i = 0; i != 12; i++) {
            double a = Math.toRadians(i * 30 + tick * 6);
            w.spawnParticle(Particle.DUST, c.clone().add(Math.cos(a) * radius, 0.2, Math.sin(a) * radius), 1, dust);
            w.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(Math.cos(a) * radius, 1.2, Math.sin(a) * radius), 1, 0, 0.2, 0, 0.05);
        }
        w.spawnParticle(Particle.WITCH, c.clone().add(0, 2.3, 0), 4, 0.3, 0.2, 0.3, 0.02);
    }

    public static void spawnPreLock(World w, Location t, int tick) {
        Particle.DustOptions warnDust = new Particle.DustOptions(Color.fromRGB(255, 20, 140), 1.3f);
        double radius = 1.6 - (tick / 100.0) * 0.4;
        for (int i = 0; i != 18; i++) {
            double a = Math.toRadians(i * 20 - tick * 8);
            double x = Math.cos(a) * radius;
            double z = Math.sin(a) * radius;
            w.spawnParticle(Particle.DUST, t.clone().add(x, 0.2, z), 1, warnDust);
            w.spawnParticle(Particle.DUST, t.clone().add(x, 1.1, z), 1, warnDust);
            if (i % 3 == 0) {
                w.spawnParticle(Particle.PORTAL, t.clone().add(x, 0.8, z), 1, 0, 0.1, 0, 0.05);
            }
        }
    }

    public static void spawnBeam(World w, Location start, Location end) {
        Location s = start.clone().add(0, 1.2, 0);
        Location e = end.clone().add(0, 1.0, 0);
        if (!s.getWorld().equals(e.getWorld())) return;
        double dist = s.distance(e);
        Vector dir = e.toVector().subtract(s.toVector()).normalize();
        Particle.DustOptions beamDust = new Particle.DustOptions(Color.fromRGB(200, 0, 255), 1.5f);
        int steps = (int) (dist * 2.5);
        for (int i = 0; i != steps; i++) {
            Location point = s.clone().add(dir.clone().multiply(i * 0.4));
            w.spawnParticle(Particle.DUST, point, 1, beamDust);
            if (i % 2 == 0) w.spawnParticle(Particle.WITCH, point, 1, 0, 0, 0, 0.01);
        }
    }

    public static void spawnRing(World w, Location c) {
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

    public static void spawnLock(World w, Location t) {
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

    public static void startTargetAura(JavaPlugin plugin, LivingEntity target, int durationTicks) {
        Particle.DustOptions ringDust = new Particle.DustOptions(Color.fromRGB(220, 30, 255), 1.4f);
        final int[] elapsed = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (!target.isValid() || target.isDead() || elapsed[0] == durationTicks) {
                task.cancel();
                return;
            }
            Location loc = target.getLocation();
            World w = target.getWorld();
            for (int i = 0; i != 18; i++) {
                double a = Math.toRadians(i * 20 + elapsed[0] * 12);
                double x = Math.cos(a) * 1.2;
                double z = Math.sin(a) * 1.2;
                w.spawnParticle(Particle.DUST, loc.clone().add(x, 0.9, z), 1, ringDust);
                if (i % 3 == 0) {
                    w.spawnParticle(Particle.WITCH, loc.clone().add(x, 0.2, z), 1, 0, 0, 0, 0.01);
                }
            }
            elapsed[0] += 5;
        }, 0L, 5L);
    }

    public static void spawnCloud(JavaPlugin plugin, DragonFireball fb, UUID ownerUuid) {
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
        if (ownerUuid != null) {
            Player caster = Bukkit.getPlayer(ownerUuid);
            if (caster != null) cloud.setSource(caster);
        }

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (!cloud.isValid() || cloud.isDead()) { task.cancel(); return; }
            w.spawnParticle(Particle.REVERSE_PORTAL, cloud.getLocation().add(0, 0.25, 0), 40, 1.6, 0.2, 1.6, 0.05);
            w.spawnParticle(Particle.WITCH, cloud.getLocation().add(0, 0.4, 0), 25, 1.4, 0.3, 1.4, 0.05);

            Player killer = ownerUuid != null ? Bukkit.getPlayer(ownerUuid) : null;
            for (Entity e : cloud.getNearbyEntities(2.5, 1.5, 2.5)) {
                if (e instanceof LivingEntity living && (ownerUuid == null || !e.getUniqueId().equals(ownerUuid))) {
                    if (Double.compare(living.getLocation().distanceSquared(cloud.getLocation()), 6.25) == 1) continue;
                    if (killer != null) living.damage(40.0, killer);
                    else living.damage(40.0);
                    if (living instanceof Player victim && victim.isDead()) {
                        Bukkit.broadcast(Component.text(victim.getName() + "遭受到死亡凝視了"));
                    }
                }
            }
        }, 0L, 20L);
    }
}

