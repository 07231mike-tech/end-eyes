package com.example.specialeye;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;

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
}
