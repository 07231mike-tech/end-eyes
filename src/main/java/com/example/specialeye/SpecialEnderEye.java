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
    private NamespacedKey eyeKey, fireballKey, ownerKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Set<UUID> channeling = new HashSet<>();
    private static final long COOLDOWN_MS = 30000L;

    @Override
    public void onEnable() {
        this.eyeKey = new NamespacedKey(this, "abyssal_ender_eye");
        this.fireballKey = new NamespacedKey(this, "abyssal_dragon_fireball");
        this.ownerKey = new NamespacedKey(this, "abyssal_caster_uuid");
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
                Component.text("右鍵蓄力 5 秒後釋放深淵龍息", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("禁錮半徑 30 格敵人並造成每秒 8 點傷害", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("冷卻時間：30 秒（無目標不觸發）", NamedTextColor.DARK_AQUA).decoration(TextDecoration.ITALIC, false)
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

    private List<LivingEntity> findTargets(Player caster) {
        Location cLoc = caster.getLocation();
        List<LivingEntity> list = new ArrayList<>();
        for (Entity entity : caster.getNearbyEntities(30, 30, 30)) {
            if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                if (Double.compare(target.getLocation().distanceSquared(cLoc), 900.0) != 1) list.add(target);
            }
        }
        return list;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!isSpecialEye(event.getItem())) return;
        event.setCancelled(true);

        Player caster = event.getPlayer();
        UUID uid = caster.getUniqueId();
        if (channeling.contains(uid)) {
            caster.sendActionBar(Component.text("正在蓄力死亡凝視中...", NamedTextColor.DARK_PURPLE));
            return;
        }

        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(uid)) {
            long elapsed = now - cooldowns.get(uid);
            if (Long.compare(elapsed, COOLDOWN_MS) == -1) {
                caster.sendActionBar(Component.text(String.format("冷卻中，請等待 %.1f 秒", (COOLDOWN_MS - elapsed) / 1000.0), NamedTextColor.RED));
                caster.playSound(caster.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
                return;
            }
        }

        if (findTargets(caster).isEmpty()) {
            caster.sendActionBar(Component.text("半徑 30 格內沒有目標，未觸發技能", NamedTextColor.GRAY));
            caster.playSound(caster.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
            return;
        }

        cooldowns.put(uid, now);
        caster.setCooldown(Material.ENDER_EYE, 600);
        channeling.add(uid);

        final int[] ticks = {0};
        getServer().getScheduler().runTaskTimer(this, task -> {
            if (!caster.isOnline() || caster.isDead()) { channeling.remove(uid); task.cancel(); return; }
            if (ticks[0] == 100) { channeling.remove(uid); task.cancel(); executeSkill(caster); return; }

            Location loc = caster.getLocation();
            World w = caster.getWorld();
            SkillEffects.spawnCharge(w, loc, ticks[0]);
            if (ticks[0] % 20 == 0) {
                int secLeft = 5 - (ticks[0] / 20);
                float pitch = 0.7f + (ticks[0] / 100.0f) * 0.9f;
                w.playSound(loc, Sound.BLOCK_BEACON_AMBIENT, 1.0f, pitch);
                w.playSound(loc, Sound.ENTITY_WARDEN_HEARTBEAT, 1.0f, pitch);
                caster.sendActionBar(Component.text("深淵凝視蓄力中... " + secLeft + " 秒", NamedTextColor.LIGHT_PURPLE));
            }
            ticks[0] += 5;
        }, 0L, 5L);
    }

    private void executeSkill(Player caster) {
        World world = caster.getWorld();
        Location cLoc = caster.getLocation();
        world.playSound(cLoc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.2f, 1.1f);
        world.playSound(cLoc, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1.0f, 0.8f);
        SkillEffects.spawnRing(world, cLoc);

        List<LivingEntity> targets = findTargets(caster);
        String casterUuidStr = caster.getUniqueId().toString();
        for (LivingEntity target : targets) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 249, false, true));
            target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 249, false, true));
            world.playSound(target.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.8f, 1.5f);
            SkillEffects.spawnLock(world, target.getLocation());

            DragonFireball fb = world.spawn(target.getLocation().add(0, 3.5, 0), DragonFireball.class);
            fb.setShooter(caster);
            fb.setDirection(new Vector(0, -1, 0));
            fb.setVelocity(new Vector(0, -0.9, 0));
            fb.getPersistentDataContainer().set(fireballKey, PersistentDataType.BYTE, (byte) 1);
            fb.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, casterUuidStr);
        }
        caster.sendActionBar(Component.text("死亡凝視已降臨！鎖定了 " + targets.size() + " 個目標", NamedTextColor.DARK_PURPLE));
    }

    @EventHandler
    public void onHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof DragonFireball fb && fb.getPersistentDataContainer().has(fireballKey, PersistentDataType.BYTE)) {
            Location hit = fb.getLocation();
            World w = fb.getWorld();
            String uuidStr = fb.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
            UUID ownerUuid = uuidStr != null ? UUID.fromString(uuidStr) : null;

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

            getServer().getScheduler().runTaskTimer(this, task -> {
                if (!cloud.isValid() || cloud.isDead()) { task.cancel(); return; }
                w.spawnParticle(Particle.REVERSE_PORTAL, cloud.getLocation().add(0, 0.25, 0), 40, 1.6, 0.2, 1.6, 0.05);
                w.spawnParticle(Particle.WITCH, cloud.getLocation().add(0, 0.4, 0), 25, 1.4, 0.3, 1.4, 0.05);

                Player killer = ownerUuid != null ? Bukkit.getPlayer(ownerUuid) : null;
                for (Entity e : cloud.getNearbyEntities(2.5, 1.5, 2.5)) {
                    if (e instanceof LivingEntity living && (ownerUuid == null || !e.getUniqueId().equals(ownerUuid))) {
                        if (Double.compare(living.getLocation().distanceSquared(cloud.getLocation()), 6.25) == 1) continue;
                        if (killer != null) living.damage(8.0, killer);
                        else living.damage(8.0);
                        if (living instanceof Player victim && victim.isDead()) {
                            getServer().broadcast(Component.text(victim.getName() + "遭受到死亡凝視了"));
                        }
                    }
                }
            }, 0L, 20L);
        }
    }
}

